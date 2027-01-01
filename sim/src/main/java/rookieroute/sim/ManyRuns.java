package rookieroute.sim;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/** Runs an autonomous many times, a little different each time, on most of the computer's cores. */
public final class ManyRuns {
    /** How one run went. */
    public record Run(long seed, int points, List<String> lines, int tips, double seconds, double x, double y, double heading, float[] path, String message, String file, int line) {
        public boolean crashed() { return !message.isEmpty(); }
        private static Run of(Trial.Result r) { return new Run(r.seed(), r.points(), r.lines(), r.tips(), r.seconds(), r.x(), r.y(), r.heading(), r.path(), r.message(), r.file(), r.line()); }
    }

    private final Trial.Job job;
    private final int count;
    private final Consumer<Run> each;
    private final Runnable done;
    private final AtomicLong next = new AtomicLong(1);
    private final AtomicInteger working;
    private final List<Process> processes = new ArrayList<>();
    private volatile boolean stopped;

    /** Calls back from other threads, in the order runs finish. Run number n is the same every time. */
    public static ManyRuns start(String opMode, Map<String, byte[]> classes, RobotSetup setup, Setting setting, Variation.Amount amount, Map<String, String> tuned, double seconds, int count, int workers, Consumer<Run> each, Runnable done) {
        ManyRuns runs = new ManyRuns(new Trial.Job(opMode, classes, setup, setting, amount, tuned, seconds), count, Math.max(1, Math.min(workers, count)), each, done);
        for (int i = 0; i < runs.working.get(); i++) { Thread thread = new Thread(runs::work, "many-runs-" + i); thread.setDaemon(true); thread.start(); }
        return runs;
    }

    /** One core is left for the window and the rest of the computer, and each process needs some memory. */
    public static int usualWorkers() {
        long memory = ((com.sun.management.OperatingSystemMXBean) java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getFreeMemorySize();
        return (int) Math.max(1, Math.min(Math.min(16, Runtime.getRuntime().availableProcessors() - 1), memory / (250L << 20)));
    }

    private ManyRuns(Trial.Job job, int count, int workers, Consumer<Run> each, Runnable done) {
        this.job = job;
        this.count = count;
        this.each = each;
        this.done = done;
        working = new AtomicInteger(workers);
    }

    private void finished() { if (working.decrementAndGet() == 0) done.run(); }

    private void work() { try { runAll(); } finally { finished(); } }

    private void runAll() {
        long seed = next.getAndIncrement();
        while (seed <= count && !stopped) {
            boolean answered = false;
            try (Worker worker = new Worker()) {
                while (seed <= count && !stopped) {
                    answered = false;
                    worker.out.writeLong(seed);
                    worker.out.flush();
                    Run run = Run.of(TrialWorker.read(worker.in));
                    answered = true;
                    if (stopped) break;
                    each.accept(run);
                    seed = next.getAndIncrement();
                    if (run.message().equals(TrialWorker.STUCK)) break; // that process is gone
                }
            } catch (IOException gone) {
                if (!stopped && !answered) { // the program closed the process
                    RobotState at = job.setting().start();
                    each.accept(new Run(seed, 0, List.of(), 0, 0, at.x(), at.y(), at.heading(), new float[0], "Your program closed itself before it finished", "", 0));
                    seed = next.getAndIncrement();
                }
            }
        }
    }

    private final class Worker implements AutoCloseable {
        final Process process;
        final DataInputStream in;
        final DataOutputStream out;
        Worker() throws IOException {
            process = new ProcessBuilder(new File(System.getProperty("java.home"), "bin/java").getPath(), "-Xmx256m", "-XX:+UseSerialGC", "-Xshare:auto", "-D" + rookieroute.vision.Eye.LIBRARY + "=" + StudentProcess.openCv(), "-cp", StudentProcess.classPath(TrialWorker.class), TrialWorker.class.getName()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            synchronized (processes) { processes.add(process); if (stopped) process.destroyForcibly(); }
            in = new DataInputStream(new BufferedInputStream(process.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(process.getOutputStream()));
            TrialWorker.writeJob(out, job);
        }
        @Override public void close() { process.destroyForcibly(); synchronized (processes) { processes.remove(process); } }
    }

    public void stop() {
        stopped = true;
        synchronized (processes) { processes.forEach(Process::destroyForcibly); }
    }
}
