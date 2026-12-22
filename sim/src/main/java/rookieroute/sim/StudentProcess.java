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
    private volatile Session session;

    public StudentProcess() throws IOException {
        String javaExe = new File(System.getProperty("java.home"), "bin/java").getPath();
        String classPath = Compiler.placeOf(StudentMain.class) + File.pathSeparator + Compiler.placeOf(LinearOpMode.class);
        process = new ProcessBuilder(javaExe, "-Xmx192m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xshare:auto", "-cp", classPath, StudentMain.class.getName()).start();
        in = new DataInputStream(new BufferedInputStream(process.getInputStream()));
        out = new DataOutputStream(new BufferedOutputStream(process.getOutputStream()));
        // What the program prints is read and dropped. Left unread, it would fill up and block the program.
        daemon("student-output", () -> { try (InputStream err = process.getErrorStream()) { err.transferTo(OutputStream.nullOutputStream()); } catch (IOException ended) { /* process gone */ } });
    }

    public interface Listener { void ended(Ending ending); }

    /** Loads the program and runs it. The listener is called from another thread. */
    public void run(String opMode, Map<String, byte[]> classes, RobotSetup setup, Session session, Listener listener) {
        this.session = session;
        daemon("student-messages", () -> {
            Ending ending;
            try {
                if (in.readByte() != Wire.READY) throw new IOException("unexpected start");
                synchronized (out) {
                    Wire.writeText(out, opMode);
                    out.writeInt(classes.size());
                    for (Map.Entry<String, byte[]> c : classes.entrySet()) {
                        Wire.writeText(out, c.getKey());
                        out.writeInt(c.getValue().length);
                        out.write(c.getValue());
                    }
                    out.writeInt(setup.devices().size());
                    for (RobotSetup.Device device : setup.devices()) { Wire.writeText(out, device.type().name()); Wire.writeText(out, setup.name(device)); }
                    write(session.sensors());
                    out.flush();
                }
                session.codeStarted();
                ending = listen();
            } catch (IOException e) {
                ending = new Ending(forced ? "Your code kept running after STOP, so it was ended. Loops should check opModeIsActive()" : "Your program closed itself before it finished", "", 0);
            }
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
                case Wire.PAUSE -> session.pause(in.readInt(), this::reply);
                case Wire.END -> { return new Ending(Wire.readText(in), Wire.readText(in), in.readInt()); }
                default -> throw new IOException("unknown message " + kind);
            }
        }
    }

    private void write(Session.Sensors sensors) throws IOException {
        for (int ticks : sensors.ticks()) out.writeInt(ticks);
        for (double speed : sensors.speeds()) out.writeDouble(speed);
        out.writeDouble(sensors.heading());
        for (double[] reading : sensors.readings()) for (double number : reading) out.writeDouble(number);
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
                out.flush();
            } catch (IOException ended) { /* listen() notices */ }
        }
    }

    /** The newest gamepad1 and gamepad2 values, laid out as RobotBridge.readGamepad1 describes. */
    public void setGamepads(double[] first, double[] second) { gamepad = first; gamepad2 = second; }

    /** Asks the program to stop, and ends it by force if it doesn't. */
    public void stop() {
        if (session != null) session.requestStop();
        daemon("student-stop", () -> {
            try {
                if (!process.waitFor(STOP_GRACE_MS, TimeUnit.MILLISECONDS)) { forced = true; process.destroyForcibly(); }
            } catch (InterruptedException e) { process.destroyForcibly(); }
        });
    }

    public void close() { process.destroyForcibly(); }
    Process process() { return process; }

    private static void daemon(String name, Runnable work) {
        Thread thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
    }
}
