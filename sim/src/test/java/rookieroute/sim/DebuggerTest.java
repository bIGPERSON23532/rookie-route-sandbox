package rookieroute.sim;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

@Execution(ExecutionMode.SAME_THREAD)
class DebuggerTest {
    private static final String FILE = "team/Count.java", CODE = """
            package team;
            import com.acmerobotics.dashboard.config.Config;
            import com.qualcomm.robotcore.eventloop.opmode.*;
            @Config @Autonomous public class Count extends LinearOpMode {
                public static double POWER = 0.5;
                private int total = 0;
                int twice(int x) {
                    return x * 2;
                }
                @Override public void runOpMode() {
                    waitForStart();
                    long began = System.nanoTime();
                    for (int i = 0; i < 10; i++) {
                        total += twice(i);
                        sleep(20);
                    }
                    telemetry.addLine("total " + total + " " + POWER + " ms " + (System.nanoTime() - began) / 1000000);
                    telemetry.update();
                    String text = null;
                    text.length();
                }
            }
            """;
    private final BlockingQueue<Debugger.Stop> stops = new ArrayBlockingQueue<>(20);
    private final Debugger debugger = new Debugger(new Debugger.Listener() { @Override public void stopped(Debugger.Stop stop) { stops.add(stop); } @Override public void resumed() {} });
    private final CompletableFuture<StudentProcess.Ending> end = new CompletableFuture<>();
    private StudentProcess process;
    private Session session;
    private volatile boolean over;

    private void run(Map<Integer, String> lines) throws Exception {
        debugger.setBreakpoints(Map.of(FILE, lines));
        RobotSetup setup = RobotSetup.of(RobotSetup.Kind.TANK);
        session = new Session(new World(setup.kind()), setup);
        process = new StudentProcess(debugger);
        process.run("team.Count", new Compiler().compile(Map.of(FILE, CODE)).classes(), setup, session, end::complete);
        session.start();
        Thread clock = new Thread(() -> { while (!over) { session.tick(10); try { Thread.sleep(2); } catch (InterruptedException e) { return; } } });
        clock.setDaemon(true);
        clock.start();
    }
    @AfterEach void stop() { over = true; if (process != null) process.close(); }
    private Debugger.Stop next() throws Exception { Debugger.Stop stop = stops.poll(15, TimeUnit.SECONDS); assertNotNull(stop, "it didn't stop: " + end.getNow(null) + " " + session.telemetry()); return stop; }
    private static <T> T ask(Consumer<Consumer<T>> question) throws Exception { CompletableFuture<T> answer = new CompletableFuture<>(); question.accept(answer::complete); return answer.get(10, TimeUnit.SECONDS); }
    private String value(String expression) throws Exception { Debugger.Answer a = ask(then -> debugger.evaluate(stopFrame, expression, then)); return a.error().isEmpty() ? a.variable().text : a.error(); }
    private int stopFrame;

    @Test void itStopsShowsChangesAndSteps() throws Exception {
        run(Map.of(14, "i == 3"));
        Debugger.Stop stop = next();
        Debugger.Frame top = stop.frames().get(0);
        stopFrame = top.index();
        assertEquals(List.of(FILE, 14, "runOpMode"), List.of(top.file(), top.line(), top.method()));
        int time = session.time();
        Thread.sleep(300);
        assertEquals(time, session.time(), "the robot's clock stands still");
        List<Debugger.Variable> all = ask(then -> debugger.variables(stopFrame, then));
        Debugger.Variable i = all.stream().filter(v -> v.name.equals("i")).findFirst().orElseThrow();
        assertEquals("3", i.text);
        assertEquals("6", value("total"));
        assertEquals("true", value("total > 5 && !(i == 2)"));
        assertEquals("14", value("twice(i + 4)"));
        assertEquals("0.5", value("POWER"));
        assertEquals("2.0", value("Math.sqrt(i + 1)"));
        assertEquals("There is no nothing here", value("nothing"));
        assertEquals("", DebuggerTest.<String>ask(then -> debugger.change(i, stopFrame, "8", then)));
        debugger.stepInto();
        assertEquals("twice", next().frames().get(0).method());
        debugger.stepOut();
        assertEquals("runOpMode", next().frames().get(0).method());
        debugger.stepOver();
        assertEquals(15, next().frames().get(0).line());
        process.tune("team.Count.POWER", "0.75");
        debugger.resume();
        Debugger.Stop crash = next();
        assertTrue(crash.error().startsWith("NullPointerException"), crash.error());
        assertEquals(20, crash.frames().get(0).line());
        debugger.resume();
        StudentProcess.Ending ending = end.get(10, TimeUnit.SECONDS);
        assertEquals(List.of(FILE, 20), List.of(ending.file(), ending.line()));
        assertTrue(session.telemetry().contains("total 40 0.75"), session.telemetry()); // 0 to 2, then 8 and 9
        int ms = Integer.parseInt(session.telemetry().replaceAll("(?s).*ms (\\d+).*", "$1"));
        assertTrue(ms >= 100 && ms <= 130, "robot time, not the computer's: " + ms);
        assertEquals("team.Count.POWER", session.tunable().get(0).name());
    }
}
