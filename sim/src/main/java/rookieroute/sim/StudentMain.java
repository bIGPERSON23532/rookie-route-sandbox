package rookieroute.sim;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRunner;
import com.qualcomm.robotcore.exception.TargetPositionNotSetException;
import com.qualcomm.robotcore.hardware.HardwareMap;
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
public final class StudentMain implements RobotBridge {
    private final DataInputStream in;
    private final DataOutputStream out;
    private volatile boolean started;
    private volatile boolean stopRequested;
    private volatile int time;
    private final double[] gamepad = new double[GAMEPAD_STATE_LENGTH], gamepad2 = new double[GAMEPAD_STATE_LENGTH];
    /** The motors in the order their ticks arrive. */
    private final List<String> motors = new ArrayList<>();
    private final Map<String, Integer> ticks = new ConcurrentHashMap<>();
    private final Map<String, Double> speeds = new ConcurrentHashMap<>();
    private volatile double heading;
    /** What each added sensor reads, in the order the numbers arrive. */
    private final Map<String, double[]> readings = new LinkedHashMap<>();

    private StudentMain(DataInputStream in, DataOutputStream out) { this.in = in; this.out = out; }

    public static void main(String[] args) throws IOException {
        StudentMain host = new StudentMain(new DataInputStream(new BufferedInputStream(System.in)), new DataOutputStream(new BufferedOutputStream(System.out)));
        // Student code must not read or write our messages.
        System.setIn(InputStream.nullInputStream());
        System.setOut(System.err);
        host.out.writeByte(Wire.READY);
        host.out.flush();

        Map<String, byte[]> classes = new HashMap<>();
        String opMode;
        HardwareMap map = new HardwareMap();
        try {
            opMode = Wire.readText(host.in);
            for (int left = host.in.readInt(); left > 0; left--) classes.put(Wire.readText(host.in), Wire.readBytes(host.in));
            for (int left = host.in.readInt(); left > 0; left--) {
                RobotSetup.Type type = RobotSetup.Type.valueOf(Wire.readText(host.in));
                String name = Wire.readText(host.in);
                if (type == RobotSetup.Type.MOTOR) host.motors.add(name);
                if (type.isAdded()) host.readings.put(name, new double[type.readings()]);
                map.put(name, switch (type) {
                    case MOTOR -> new SimDcMotor(name, host);
                    case SERVO -> new SimServo(name, host);
                    case SPINNING_SERVO -> new SimCrServo(name, host);
                    case IMU -> new SimImu(host);
                    case DISTANCE -> new SimDistanceSensor(name, host);
                    case COLOR -> new SimColorSensor(name, host);
                    case TOUCH -> new SimTouchSensor(name, host);
                });
            }
            host.readSensors();
        } catch (IOException appClosed) {
            return;
        }
        Failure failure = host.run(opMode, classes, map);
        synchronized (host) {
            host.out.writeByte(Wire.END);
            Wire.writeText(host.out, failure.message);
            Wire.writeText(host.out, failure.file);
            host.out.writeInt(failure.line);
            host.out.flush();
        }
        Runtime.getRuntime().halt(0); // threads the program started don't keep it alive
    }

    private record Failure(String message, String file, int line) {}

    private Failure run(String name, Map<String, byte[]> classes, HardwareMap map) {
        ClassLoader loader = new ClassLoader(StudentMain.class.getClassLoader()) {
            @Override protected Class<?> findClass(String wanted) throws ClassNotFoundException {
                byte[] bytes = classes.get(wanted);
                if (bytes == null) throw new ClassNotFoundException(wanted);
                return defineClass(wanted, bytes, 0, bytes.length);
            }
        };
        try {
            Class<?> type = loader.loadClass(name);
            if (!OpMode.class.isAssignableFrom(type)) return new Failure("This class needs to say \"extends LinearOpMode\" to be an OpMode", "", 0);
            SimClock.use(this); // before the OpMode exists, for timers made in its fields
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            OpModeRunner.run((OpMode) constructor.newInstance(), map, this);
            return new Failure("", "", 0);
        } catch (InvocationTargetException e) {
            return describe(e.getCause(), classes);
        } catch (Throwable e) {
            return describe(e, classes);
        }
    }

    private static Failure describe(Throwable error, Map<String, byte[]> classes) {
        String message = error.getMessage();
        boolean clear = message != null && (error instanceof IllegalArgumentException || error instanceof NotInSimulatorException || error instanceof TargetPositionNotSetException);
        String text = clear ? message : error.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        for (StackTraceElement frame : error.getStackTrace()) {
            if (classes.containsKey(frame.getClassName())) return new Failure(text, frame.getFileName() == null ? "" : frame.getFileName(), frame.getLineNumber());
        }
        return new Failure(text, "", 0);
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
    @Override public int getMotorPosition(String name) { return ticks.get(name); }
    @Override public double getMotorVelocity(String name) { return speeds.get(name); }
    @Override public double getHeading() { return heading; }
    @Override public synchronized double getDistance(String name) { return readings.get(name)[0]; }
    @Override public synchronized boolean isTouched(String name) { return readings.get(name)[0] == 1; }
    @Override public synchronized void readColor(String name, double[] state) { System.arraycopy(readings.get(name), 0, state, 0, state.length); }
    @Override public synchronized void setTelemetry(String text) {
        send(() -> { out.writeByte(Wire.TELEMETRY); Wire.writeText(out, text); });
    }
    @Override public boolean isStarted() { return started; }
    @Override public boolean isStopRequested() { return stopRequested; }
    @Override public int getTimeMillis() { return time; }
    @Override public synchronized void readGamepad1(double[] state) { System.arraycopy(gamepad, 0, state, 0, state.length); }

    @Override public synchronized void readGamepad2(double[] state) { System.arraycopy(gamepad2, 0, state, 0, state.length); }

    private void readSensors() throws IOException {
        for (String motor : motors) ticks.put(motor, in.readInt());
        for (String motor : motors) speeds.put(motor, in.readDouble());
        heading = in.readDouble();
        for (double[] reading : readings.values()) for (int i = 0; i < reading.length; i++) reading[i] = in.readDouble();
    }

    @Override public synchronized void pause(int milliseconds) {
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
