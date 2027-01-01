package rookieroute.sim;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * The app's end of a process that runs student code. Create one ahead of time, so INIT doesn't have to wait for
 * Java to start, and use it for one run.
 */
public final class StudentProcess {
    /** How a run ended. No message means normally. Line 0 and no file mean unknown. */
    public record Ending(String message, String file, int line) {}

    /** Time a program gets to finish after STOP before it is ended by force. */
    static final int STOP_GRACE_MS = 1000;

    private final Process process;
    private final DataInputStream in;
    private final DataOutputStream out;
    private volatile double[] gamepad = new double[7], gamepad2 = new double[7];
    private volatile boolean forced;
    /** Whether cameras show what this computer's own one sees. Set it before run(), and only if the person asked for it. */
    public boolean laptopCamera;
    private volatile Session session;
    /** What each added sensor read when we last said so. */
    private double[][] sent;

    /** Tuned values the program doesn't have yet. */
    private final Map<String, String> tuning = new java.util.LinkedHashMap<>();
    private final Debugger debugger;
    /** Changes an @Config value of the running program. */
    public void tune(String name, String text) { synchronized (tuning) { tuning.put(name, text); } }

    public StudentProcess() throws IOException { this(null); }
    /** With a debugger, the program can be stopped at a line. */
    public StudentProcess(Debugger debugger) throws IOException {
        this.debugger = debugger;
        String javaExe = new File(System.getProperty("java.home"), "bin/java").getPath();
        String classPath = classPath(StudentMain.class);
        java.util.List<String> command = new java.util.ArrayList<>(java.util.List.of(javaExe, "-Xmx192m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xshare:auto", "-D" + rookieroute.vision.Eye.LIBRARY + "=" + openCv(), "-cp", classPath, StudentMain.class.getName()));
        if (debugger != null) command.add(1, debugger.listen());
        process = new ProcessBuilder(command).start();
        in = new DataInputStream(new BufferedInputStream(process.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(process.getOutputStream()));
        // What the program prints is read and dropped. Left unread, it would fill up and block the program.
        daemon("student-output", () -> { try (InputStream err = process.getErrorStream()) { err.transferTo(OutputStream.nullOutputStream()); } catch (IOException ended) { /* process gone */ } });
    }

    /** Where OpenCV's library is: beside the app's own jars, or where Gradle put it. */
    static String openCv() {
        String told = System.getProperty(rookieroute.vision.Eye.LIBRARY);
        return told != null ? told : new File(Compiler.placeOf(StudentProcess.class).getParentFile(), "opencv_java490.dll").getPath();
    }

    /** What a process that runs student code needs, and nothing of the window. */
    static String classPath(Class<?> main) {
        return java.util.stream.Stream.of(main, rookieroute.vision.Eye.class, org.opencv.core.Mat.class, LinearOpMode.class, rookieroute.game.Match.class, rookieroute.libs.Clock.class, org.ode4j.ode.OdeHelper.class, org.slf4j.LoggerFactory.class).map(c -> Compiler.placeOf(c).getPath()).distinct().collect(java.util.stream.Collectors.joining(File.pathSeparator));
    }

    public interface Listener { void ended(Ending ending); }

    /** Loads the program and runs it. The listener is called from another thread. */
    public void run(String opMode, Map<String, byte[]> classes, RobotSetup setup, Session session, Listener listener) {
        this.session = session;
        daemon("student-messages", () -> {
            Ending ending;
            try {
                if (debugger != null) debugger.attach(classes.keySet(), session); // first, because Java starts only once the debugger has answered
                if (in.readByte() != Wire.READY) throw new IOException("unexpected start");
                synchronized (out) {
                    Wire.writeText(out, opMode);
                    out.writeBoolean(laptopCamera);
                    out.writeInt(classes.size());
                    for (Map.Entry<String, byte[]> c : classes.entrySet()) {
                        Wire.writeText(out, c.getKey());
                        out.writeInt(c.getValue().length);
                        out.write(c.getValue());
                    }
                    out.writeInt(setup.devices().size());
                    for (RobotSetup.Device device : setup.devices()) { Wire.writeText(out, device.type().name()); Wire.writeText(out, setup.name(device)); }
                    Wire.writeValues(out, session.blackboard());
                    writeTuning();
                    write(session.sensors());
                    out.flush();
                }
                session.codeStarted();
                ending = listen();
            } catch (IOException e) {
                ending = new Ending(forced ? "Your code kept running after STOP, so it was ended. Loops should check opModeIsActive()" : "Your program closed itself before it finished", "", 0);
            }
            if (debugger != null) debugger.close();
            session.codeEnded();
            process.destroyForcibly();
            listener.ended(ending);
        });
    }

    private Ending listen() throws IOException {
        while (true) {
            byte kind = in.readByte();
            switch (kind) {
                case Wire.POWER -> session.setPower(Wire.readText(in), in.readDouble());
                case Wire.TARGET -> session.runTo(Wire.readText(in), in.readInt(), in.readDouble());
                case Wire.BRAKE -> session.setBrake(Wire.readText(in), in.readBoolean());
                case Wire.SERVO -> session.setServo(Wire.readText(in), in.readDouble());
                case Wire.SPIN -> session.setServoPower(Wire.readText(in), in.readDouble());
                case Wire.VELOCITY -> session.holdVelocity(Wire.readText(in), in.readDouble(), new Motor.Tuning(in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble()));
                case Wire.RESET -> session.resetEncoder(Wire.readText(in));
                case Wire.TELEMETRY -> session.setTelemetry(Wire.readText(in));
                case Wire.PICTURE -> session.showPicture(Wire.readText(in), in.readInt(), Wire.readText(in));
                case Wire.FRAME -> session.showFrame(Wire.readText(in), in.readInt(), in.readInt(), Wire.readBytes(in));
                case Wire.PINPOINT -> session.writePinpoint(Wire.readText(in), in.readInt(), in.readDouble());
                case Wire.RUMBLE -> { int pad = in.readInt(); int[] steps = new int[in.readInt()]; for (int i = 0; i < steps.length; i++) steps[i] = in.readInt(); session.setRumble(pad, steps); }
                case Wire.GRAPH -> session.setGraphed(Wire.readText(in));
                case Wire.DRAW -> session.draw(null, null, Wire.readText(in));
                case Wire.PATH -> { boolean path = in.readBoolean(); double[] numbers = new double[in.readInt()]; for (int i = 0; i < numbers.length; i++) numbers[i] = in.readDouble(); session.draw(path ? numbers : null, path ? null : numbers, null); }
                case Wire.TUNABLE -> {
                    java.util.List<Tuned.Value> values = new java.util.ArrayList<>();
                    for (int left = in.readInt(); left > 0; left--) { String name = Wire.readText(in), type = Wire.readText(in), value = Wire.readText(in), options = Wire.readText(in); values.add(new Tuned.Value(name, type, value, options.isEmpty() ? java.util.List.of() : java.util.List.of(options.split(",")))); }
                    session.setTunable(values);
                }
                case Wire.PAUSE -> session.pause(in.readInt(), this::reply);
                case Wire.END -> { session.setBlackboard(Wire.readValues(in)); return new Ending(Wire.readText(in), Wire.readText(in), in.readInt()); }
                default -> throw new IOException("unknown message " + kind);
            }
        }
    }

    private void write(Session.Sensors sensors) throws IOException {
        for (int ticks : sensors.ticks()) out.writeInt(ticks);
        for (double speed : sensors.speeds()) out.writeDouble(speed);
        out.writeDouble(sensors.heading());
        out.writeDouble(sensors.turnRate());
        for (int i = 0; i < sensors.readings().length; i++) {
            double[] reading = sensors.readings()[i];
            boolean same = sent != null && sent[i] == reading; // a camera's picture is long, and stays the same for a while
            out.writeInt(same ? 0 : reading.length);
            if (!same) for (double number : reading) out.writeDouble(number);
        }
        sent = sensors.readings();
    }

    private void writeTuning() throws IOException {
        synchronized (tuning) {
            out.writeInt(tuning.size());
            for (Map.Entry<String, String> each : tuning.entrySet()) { Wire.writeText(out, each.getKey()); Wire.writeText(out, each.getValue()); }
            tuning.clear();
        }
    }

    private void reply(Session.Reply reply) {
        double[] pad = gamepad, pad2 = gamepad2;
        synchronized (out) {
            try {
                out.writeBoolean(reply.started());
                out.writeBoolean(reply.stopRequested());
                out.writeInt(reply.time());
                write(reply.sensors());
                for (double value : pad) out.writeDouble(value);
                for (double value : pad2) out.writeDouble(value);
                writeTuning();
                out.flush();
            } catch (IOException ended) { /* listen() notices */ }
        }
    }

    /** The newest gamepad1 and gamepad2 values, laid out as RobotBridge.readGamepad1 describes. */
    public void setGamepads(double[] first, double[] second) { gamepad = first; gamepad2 = second; }

    /** Asks the program to stop, and ends it by force if it doesn't. */
    public void stop() {
        if (debugger != null) debugger.close();
        if (session != null) session.requestStop();
        daemon("student-stop", () -> {
            try {
                if (!process.waitFor(STOP_GRACE_MS, TimeUnit.MILLISECONDS)) { forced = true; process.destroyForcibly(); }
            } catch (InterruptedException e) { process.destroyForcibly(); }
        });
    }

    public void close() { if (debugger != null) debugger.close(); process.destroyForcibly(); }
    Process process() { return process; }

    private static void daemon(String name, Runnable work) {
        Thread thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
    }
}
