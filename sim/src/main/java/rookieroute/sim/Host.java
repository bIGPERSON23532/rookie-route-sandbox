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
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The robot as a student's program sees it, wherever that program runs. What sensors read only changes while the program
 * waits. How its words reach the simulator is up to StudentMain (a process of its own) and Trial (many runs in one).
 */
abstract class Host implements RobotBridge {
    /** Longer than from one picture to the next, and a whole number of the robot's steps. */
    private static final int PICTURE_MS = 35;

    volatile boolean started, stopRequested;
    volatile int time;
    final double[] gamepad = new double[GAMEPAD_STATE_LENGTH], gamepad2 = new double[GAMEPAD_STATE_LENGTH];
    /** The motors in the order their ticks arrive. */
    final List<String> motors = new ArrayList<>();
    final Map<String, Integer> ticks = new ConcurrentHashMap<>();
    final Map<String, Double> speeds = new ConcurrentHashMap<>();
    volatile double heading, turnRate;
    /** What each added sensor reads, in the order the numbers arrive. */
    final Map<String, double[]> readings = new LinkedHashMap<>();

    boolean laptopCamera;

    record Failure(String message, String file, int line) {}

    void plugIn(HardwareMap map, RobotSetup.Type type, String name) {
        if (type == RobotSetup.Type.MOTOR) motors.add(name);
        if (type.isAdded()) readings.put(name, new double[0]);
        map.put(name, switch (type) {
            case MOTOR -> new SimDcMotor(name, this);
            case SERVO -> new SimServo(name, this);
            case SPINNING_SERVO -> new SimCrServo(name, this);
            case IMU -> new SimImu(this);
            case DISTANCE -> new SimDistanceSensor(name, this);
            case COLOR -> new SimColorSensor(name, this);
            case TOUCH -> new SimTouchSensor(name, this);
            case CAMERA -> new SimWebcam(name, this);
            case PINPOINT -> new ftcsim.SimPinpoint(name, this);
        });
    }

    /** Loads the program fresh, so its static fields start over, and runs it to its end. Tuned values are "package.Class.field" and text. */
    Failure run(String name, Map<String, byte[]> classes, HardwareMap map, Map<String, String> tuned) {
        ClassLoader loader = new ClassLoader(Host.class.getClassLoader()) {
            @Override protected Class<?> findClass(String wanted) throws ClassNotFoundException {
                byte[] bytes = classes.get(wanted);
                if (bytes == null) throw new ClassNotFoundException(wanted);
                return defineClass(wanted, bytes, 0, bytes.length);
            }
        };
        try {
            CameraWork.clear();
            if (readings.values().stream().anyMatch(r -> r.length > CAMERA_SHAPES)) rookieroute.vision.Eye.open(laptopCamera); // OpenCV is big, so only with a camera
            rookieroute.libs.Clock.use(this);
            SimClock.use(this); // before the OpMode exists, for timers made in its fields
            for (Map.Entry<String, String> each : tuned.entrySet()) Tuned.set(loader, each.getKey(), each.getValue());
            loaded(loader, classes.keySet());
            Class<?> type = loader.loadClass(name);
            if (!OpMode.class.isAssignableFrom(type)) return new Failure("This class needs to say \"extends LinearOpMode\" to be an OpMode", "", 0);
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

    /** The program is there, and nothing of it has run yet. */
    void loaded(ClassLoader loader, java.util.Collection<String> classes) {}

    static Failure describe(Throwable error, Map<String, byte[]> classes) {
        String message = error.getMessage();
        boolean clear = message != null && (error instanceof IllegalArgumentException || error instanceof NotInSimulatorException || error instanceof TargetPositionNotSetException);
        String text = clear ? message : error.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        for (StackTraceElement frame : error.getStackTrace()) {
            if (classes.containsKey(frame.getClassName())) return new Failure(text, pathOf(frame.getClassName(), frame.getFileName()), frame.getLineNumber());
        }
        return new Failure(text, "", 0);
    }

    /** Where a class is in its project: org/firstinspires/ftc/teamcode/Drive.java. */
    static String pathOf(String className, String file) { return file == null ? "" : className.substring(0, className.lastIndexOf('.') + 1).replace('.', '/') + file; }

    @Override public synchronized void readPinpoint(String name, double[] state) { System.arraycopy(readings.get(name), 0, state, 0, state.length); }
    @Override public int getMotorPosition(String name) { return ticks.get(name); }
    @Override public double getMotorVelocity(String name) { return speeds.get(name); }
    @Override public double getHeading() { return heading; }
    @Override public double getTurnRate() { return turnRate; }
    @Override public synchronized double getDistance(String name) { return readings.get(name)[0]; }
    @Override public synchronized boolean isTouched(String name) { return readings.get(name)[0] == 1; }
    @Override public synchronized void readColor(String name, double[] state) { System.arraycopy(readings.get(name), 0, state, 0, state.length); }
    @Override public synchronized double[] readCamera(String name) { return readings.get(name); }
    @Override public boolean isStarted() { return started; }
    @Override public boolean isStopRequested() { return stopRequested; }
    @Override public int getTimeMillis() { return time; }
    @Override public synchronized void readGamepad1(double[] state) { System.arraycopy(gamepad, 0, state, 0, state.length); }
    @Override public synchronized void readGamepad2(double[] state) { System.arraycopy(gamepad2, 0, state, 0, state.length); }

    /** While a camera is on, a long wait is cut up, so that the camera can work on each picture. The whole wait stays as long. */
    @Override public void pause(int milliseconds) {
        int left = milliseconds;
        rookieroute.libs.Clock.waited();
        for (; left > 2 * PICTURE_MS && !stopRequested && !CameraWork.isEmpty(); left -= PICTURE_MS) { exchange(PICTURE_MS); CameraWork.run(); }
        exchange(left);
        CameraWork.run();
    }

    /** Waits this long in robot time, and then knows what the sensors read. */
    abstract void exchange(int milliseconds);
}
