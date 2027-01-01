package rookieroute.sim;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRunner;
import com.qualcomm.robotcore.exception.TargetPositionNotSetException;
import com.qualcomm.robotcore.hardware.HardwareMap;
import ftcsim.CameraWork;
import ftcsim.NotInSimulatorException;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import ftcsim.SimColorSensor;
import ftcsim.SimCrServo;
import ftcsim.SimDcMotor;
import ftcsim.SimDistanceSensor;
import ftcsim.SimImu;
import ftcsim.SimServo;
import ftcsim.SimTouchSensor;
import ftcsim.SimWebcam;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Runs one student program in a process of its own, so nothing it does can freeze or crash the app. */
public final class StudentMain extends Host {
    private final DataInputStream in;
    private final DataOutputStream out;
    private StudentMain(DataInputStream in, DataOutputStream out) { this.in = in; this.out = out; }

    public static void main(String[] args) throws IOException {
        StudentMain host = new StudentMain(new DataInputStream(new BufferedInputStream(System.in)), new DataOutputStream(new BufferedOutputStream(System.out)));
        // Student code must not read or write our messages.
        System.setIn(InputStream.nullInputStream());
        System.setOut(System.err);
        host.out.writeByte(Wire.READY);
        host.out.flush();

        Map<String, byte[]> classes = new HashMap<>();
        Map<String, String> tuned = new LinkedHashMap<>();
        String opMode;
        HardwareMap map = new HardwareMap();
        try {
            opMode = Wire.readText(host.in);
            host.laptopCamera = host.in.readBoolean();
            for (int left = host.in.readInt(); left > 0; left--) classes.put(Wire.readText(host.in), Wire.readBytes(host.in));
            for (int left = host.in.readInt(); left > 0; left--) {
                RobotSetup.Type type = RobotSetup.Type.valueOf(Wire.readText(host.in));
                String name = Wire.readText(host.in);
                host.plugIn(map, type, name);
            }
            OpMode.blackboard.putAll(Wire.readValues(host.in));
            host.readTuning(tuned);
            host.readSensors();
        } catch (IOException appClosed) {
            return;
        }
        Failure failure = host.run(opMode, classes, map, tuned);
        synchronized (host) {
            host.out.writeByte(Wire.END);
            Wire.writeValues(host.out, OpMode.blackboard);
            Wire.writeText(host.out, failure.message());
            Wire.writeText(host.out, failure.file());
            host.out.writeInt(failure.line());
            host.out.flush();
        }
        Runtime.getRuntime().halt(0); // threads the program started don't keep it alive
    }

    @Override public synchronized void setMotorPower(String name, double power) {
        send(() -> { out.writeByte(Wire.POWER); Wire.writeText(out, name); out.writeDouble(power); });
    }
    @Override public synchronized void runMotorToPosition(String name, int target, double power) {
        send(() -> { out.writeByte(Wire.TARGET); Wire.writeText(out, name); out.writeInt(target); out.writeDouble(power); });
    }
    @Override public synchronized void setMotorBrake(String name, boolean brake) {
        send(() -> { out.writeByte(Wire.BRAKE); Wire.writeText(out, name); out.writeBoolean(brake); });
    }
    @Override public synchronized void setServoPosition(String name, double position) {
        send(() -> { out.writeByte(Wire.SERVO); Wire.writeText(out, name); out.writeDouble(position); });
    }
    @Override public synchronized void setServoPower(String name, double power) {
        send(() -> { out.writeByte(Wire.SPIN); Wire.writeText(out, name); out.writeDouble(power); });
    }
    @Override public synchronized void runMotorAtVelocity(String name, double ticksPerSecond, double p, double i, double d, double f) {
        send(() -> { out.writeByte(Wire.VELOCITY); Wire.writeText(out, name); for (double number : new double[] {ticksPerSecond, p, i, d, f}) out.writeDouble(number); });
    }
    @Override public synchronized void motorEncoderReset(String name) {
        send(() -> { out.writeByte(Wire.RESET); Wire.writeText(out, name); });
    }
    @Override public synchronized void showPicture(String name, int time, String marks) {
        send(() -> { out.writeByte(Wire.PICTURE); Wire.writeText(out, name); out.writeInt(time); Wire.writeText(out, marks); });
    }
    @Override public synchronized void showFrame(String camera, int time, int width, byte[] pixels) {
        send(() -> { out.writeByte(Wire.FRAME); Wire.writeText(out, camera); out.writeInt(time); out.writeInt(width); out.writeInt(pixels.length); out.write(pixels); });
    }
    @Override public synchronized void setTelemetry(String text) {
        send(() -> { out.writeByte(Wire.TELEMETRY); Wire.writeText(out, text); });
    }
    private ClassLoader loader;
    private void readTuning(Map<String, String> tuned) throws IOException { for (int left = in.readInt(); left > 0; left--) tuned.put(Wire.readText(in), Wire.readText(in)); }

    /** Tells the window which values can be tuned, and connects what draws on the field. */
    @Override void loaded(ClassLoader loader, java.util.Collection<String> classes) {
        this.loader = loader;
        List<Tuned.Value> values = Tuned.find(loader, classes);
        synchronized (this) { send(() -> { out.writeByte(Wire.TUNABLE); out.writeInt(values.size()); for (Tuned.Value v : values) for (String text : new String[] {v.name(), v.type(), v.text(), String.join(",", v.options())}) Wire.writeText(out, text); }); }
        com.pedropathing.SimView.connect((kind, numbers) -> { synchronized (this) { send(() -> { out.writeByte(Wire.PATH); out.writeBoolean(kind.equals("path")); out.writeInt(numbers.length); for (double number : numbers) out.writeDouble(number); }); } });
        com.acmerobotics.dashboard.SimDashboard.connect(new com.acmerobotics.dashboard.SimDashboard() {
            @Override protected void lines(String text) { synchronized (StudentMain.this) { send(() -> { out.writeByte(Wire.GRAPH); Wire.writeText(out, text); }); } }
            @Override protected void drawing(String operations) { synchronized (StudentMain.this) { send(() -> { out.writeByte(Wire.DRAW); Wire.writeText(out, operations); }); } }
        });
    }
    @Override public synchronized void writePinpoint(String name, int register, double value) { send(() -> { out.writeByte(Wire.PINPOINT); Wire.writeText(out, name); out.writeInt(register); out.writeDouble(value); }); }
    @Override public synchronized void rumble(int gamepad, int[] steps) { send(() -> { out.writeByte(Wire.RUMBLE); out.writeInt(gamepad); out.writeInt(steps.length); for (int step : steps) out.writeInt(step); }); }

    private void readSensors() throws IOException {
        for (String motor : motors) ticks.put(motor, in.readInt());
        for (String motor : motors) speeds.put(motor, in.readDouble());
        heading = in.readDouble();
        turnRate = in.readDouble();
        for (Map.Entry<String, double[]> each : readings.entrySet()) {
            int length = in.readInt();
            if (length == 0) continue; // it reads the same as before
            double[] reading = new double[length];
            for (int i = 0; i < length; i++) reading[i] = in.readDouble();
            each.setValue(reading);
        }
    }

    @Override synchronized void exchange(int milliseconds) {
        send(() -> {
            out.writeByte(Wire.PAUSE);
            out.writeInt(milliseconds);
            out.flush();
            started = in.readBoolean();
            stopRequested = in.readBoolean();
            time = in.readInt();
            readSensors();
            for (int i = 0; i < gamepad.length; i++) gamepad[i] = in.readDouble();
            for (int i = 0; i < gamepad2.length; i++) gamepad2[i] = in.readDouble();
            Map<String, String> tuned = new LinkedHashMap<>();
            readTuning(tuned);
            for (Map.Entry<String, String> each : tuned.entrySet()) try { Tuned.set(loader, each.getKey(), each.getValue()); } catch (ReflectiveOperationException | IllegalArgumentException stays) { /* as it was */ }
        });
    }

    private interface Exchange { void run() throws IOException; }

    private static void send(Exchange exchange) {
        try {
            exchange.run();
        } catch (IOException appClosed) {
            Runtime.getRuntime().halt(0);
        }
    }
}
