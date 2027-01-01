package rookieroute.sim;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import rookieroute.game.Alliance;

/** A process that runs trials one after the other. The physics library can only have one field at a time, so there is one for each core. */
public final class TrialWorker {
    /** A program that doesn't wait for this long never will. */
    private static final long STUCK_NANOS = 4_000_000_000L;
    static final String STUCK = "Your code kept running without waiting. Loops should check opModeIsActive()";
    private TrialWorker() {}

    public static void main(String[] args) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(System.in));
        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(System.out));
        System.setIn(InputStream.nullInputStream());
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        System.setErr(System.out);
        Trial.Job job = readJob(in);
        long[] running = {Long.MIN_VALUE};
        Trial.lastWait = System.nanoTime();
        Thread watchdog = new Thread(() -> {
            try {
                while (true) {
                    Thread.sleep(200);
                    synchronized (running) {
                        if (running[0] == Long.MIN_VALUE || System.nanoTime() - Trial.lastWait < STUCK_NANOS) continue;
                        write(out, new Trial.Result(running[0], 0, List.of(), 0, 0, job.setting().start().x(), job.setting().start().y(), 0, new float[0], STUCK, "", 0));
                        Runtime.getRuntime().halt(1);
                    }
                }
            } catch (InterruptedException | IOException appClosed) { Runtime.getRuntime().halt(1); }
        }, "watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        try {
            while (true) {
                long seed = in.readLong();
                synchronized (running) { running[0] = seed; Trial.lastWait = System.nanoTime(); }
                Trial.Result result = Trial.run(job, seed);
                synchronized (running) { running[0] = Long.MIN_VALUE; write(out, result); }
            }
        } catch (IOException appClosed) { Runtime.getRuntime().halt(0); }
    }

    static void writeJob(DataOutputStream out, Trial.Job job) throws IOException {
        Wire.writeText(out, job.opMode());
        out.writeInt(job.classes().size());
        for (Map.Entry<String, byte[]> c : job.classes().entrySet()) { Wire.writeText(out, c.getKey()); out.writeInt(c.getValue().length); out.write(c.getValue()); }
        Wire.writeText(out, job.setup().kind().name());
        writeMap(out, job.setup().names());
        writeMap(out, job.setup().saved());
        Wire.writeText(out, job.setup().build().saved());
        Setting s = job.setting();
        Wire.writeText(out, s.field().name());
        Wire.writeText(out, s.alliance().name());
        for (double number : new double[] {s.start().x(), s.start().y(), s.start().heading()}) out.writeDouble(number);
        out.writeBoolean(s.match());
        Variation.Amount a = job.amount();
        for (double number : new double[] {a.place(), a.degrees(), a.battery(), a.grip(), a.balls(), a.pull(), job.seconds()}) out.writeDouble(number);
        writeMap(out, job.tuned());
        out.flush();
    }

    private static Trial.Job readJob(DataInputStream in) throws IOException {
        String opMode = Wire.readText(in);
        Map<String, byte[]> classes = new LinkedHashMap<>();
        for (int left = in.readInt(); left > 0; left--) classes.put(Wire.readText(in), Wire.readBytes(in));
        RobotSetup.Kind kind = RobotSetup.Kind.valueOf(Wire.readText(in));
        RobotSetup setup = new RobotSetup(kind, readMap(in), List.of()).withSaved(readMap(in)).with(Build.read(Wire.readText(in), kind));
        Setting setting = new Setting(Field.valueOf(Wire.readText(in)), Alliance.valueOf(Wire.readText(in)), RobotState.at(in.readDouble(), in.readDouble(), in.readDouble()), in.readBoolean());
        Variation.Amount amount = new Variation.Amount(in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble());
        double seconds = in.readDouble();
        return new Trial.Job(opMode, classes, setup, setting, amount, readMap(in), seconds);
    }

    private static void writeMap(DataOutputStream out, Map<String, String> map) throws IOException {
        out.writeInt(map.size());
        for (Map.Entry<String, String> each : map.entrySet()) { Wire.writeText(out, each.getKey()); Wire.writeText(out, each.getValue()); }
    }
    private static Map<String, String> readMap(DataInputStream in) throws IOException {
        Map<String, String> map = new LinkedHashMap<>();
        for (int left = in.readInt(); left > 0; left--) map.put(Wire.readText(in), Wire.readText(in));
        return map;
    }

    private static void write(DataOutputStream out, Trial.Result r) throws IOException {
        out.writeLong(r.seed());
        out.writeInt(r.points());
        out.writeInt(r.tips());
        out.writeInt(r.lines().size());
        for (String line : r.lines()) Wire.writeText(out, line);
        for (double number : new double[] {r.seconds(), r.x(), r.y(), r.heading()}) out.writeDouble(number);
        out.writeInt(r.path().length);
        for (float number : r.path()) out.writeFloat(number);
        Wire.writeText(out, r.message());
        Wire.writeText(out, r.file());
        out.writeInt(r.line());
        out.flush();
    }

    static Trial.Result read(DataInputStream in) throws IOException {
        long seed = in.readLong();
        int points = in.readInt(), tips = in.readInt();
        List<String> lines = new ArrayList<>();
        for (int left = in.readInt(); left > 0; left--) lines.add(Wire.readText(in));
        double seconds = in.readDouble(), x = in.readDouble(), y = in.readDouble(), heading = in.readDouble();
        float[] path = new float[in.readInt()];
        for (int i = 0; i < path.length; i++) path[i] = in.readFloat();
        return new Trial.Result(seed, points, lines, tips, seconds, x, y, heading, path, Wire.readText(in), Wire.readText(in), in.readInt());
    }
}
