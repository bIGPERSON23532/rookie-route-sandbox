package rookieroute.sim;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One run of an OpMode on the simulated robot, from INIT to stopped. The robot's clock stands still while student
 * code works and moves on while it waits, so the same code gives the same result on any computer.
 * The window calls tick() and the student program's reader thread calls pause(), so everything is synchronized.
 */
public final class Session {
    /** What waiting code is told when it wakes up. */
    public record Reply(boolean started, boolean stopRequested, int time, Sensors sensors) {}
    /** Encoder ticks and ticks a second of each motor in the robot's own order, degrees turned left since the program was loaded, degrees a second it turns now, and what each added sensor reads. */
    public record Sensors(int[] ticks, double[] speeds, double heading, double turnRate, double[][] readings) {}

    public interface Waiter { void wake(Reply reply); }

    static final int STEP_MS = 5;
    /** Loop time when code doesn't sleep, like a real robot's. */
    static final int LOOP_MS = 10;
    /** If drawing falls behind, the robot slows down instead of jumping ahead. */
    private static final double MAX_BEHIND_MS = 100;
    /** Code that goes this long without waiting (a loop that never waits, say) runs in real time. */
    static final int BUSY_GRACE_MS = 1500;

    /** A camera takes this many pictures a second. */
    private static final int PICTURES = 30;
    /** How many of them code can be behind. */
    private static final int KEPT = 4;

    private final World world;
    private final Compiler.Kind kind;
    private final RobotSetup setup;
    private FieldState before;
    private FieldState state;
    /** Encoder zeros and heading when the program was loaded. */
    private final Map<String, Integer> zeros = new HashMap<>();
    private final double facing;
    /** The newest picture of each camera. */
    private final Map<RobotSetup.Sensor, double[]> pictures = new HashMap<>();
    /** Where everything was in the last few pictures, by their time. */
    private final java.util.TreeMap<Integer, FieldState> taken = new java.util.TreeMap<>();
    /** What each camera that is on shows, by its name in the configuration. */
    private final Map<String, CameraView> views = new java.util.TreeMap<>();
    /** What code made of a picture that isn't shown yet. */
    private final Map<String, CameraView.Frame> frames = new HashMap<>();
    private String telemetry = "";
    /** What the program drew on the field: Pedro's path and position, and FTC Dashboard's drawings, one on each line. In inches. */
    public record Drawing(double[] path, double[] pose, String lines) {}
    private Drawing drawing = new Drawing(new double[0], new double[0], "");
    private String graphed = "";
    private List<Tuned.Value> tunable = List.of();
    private final int[][] rumbling = new int[2][];
    /** True while the debugger has stopped the program: then the clock and the MATCH stand still. */
    private boolean held;
    private int time;
    private int startedAt = -1;
    /** When to start and stop by itself, or -1. */
    private int startWhen = -1, stopAfter = -1;
    private double budget;
    private int endedAt = -1;
    private boolean codeRunning;
    private boolean stopRequested;
    private long busySince;
    private Waiter waiter;
    private int wakeAt;

    /** The world keeps its robot and blocks from one run to the next. */
    public Session(World world, RobotSetup setup) { this(world, setup, null); }
    /** On the BIOBUZZ field, the MATCH starts with the program, and the program stops when its part of the MATCH is over. */
    public Session(World world, RobotSetup setup, Compiler.Kind kind) {
        this.kind = kind;
        this.world = world;
        this.setup = setup;
        before = state = world.state();
        facing = world.heading();
        world.motorsOff();
        for (RobotSetup.Device d : setup.devices()) if (d.type() == RobotSetup.Type.MOTOR) zeros.put(d.id(), world.zero(d.id()));
        takePictures();
    }

    private void takePictures() {
        for (RobotSetup.Sensor s : setup.sensors()) if (s.device().type() == RobotSetup.Type.CAMERA) pictures.put(s, world.picture(s, time));
        if (pictures.isEmpty()) return;
        taken.put(time, state);
        if (taken.size() > KEPT) taken.pollFirstEntry();
    }
    private double[] read(RobotSetup.Sensor sensor) { double[] picture = pictures.get(sensor); return picture == null ? world.read(sensor) : picture; }

    /** Call when the student's process is loaded. The clock stands still until then. */
    public synchronized void codeStarted() { world.releaseBrakes(); codeRunning = true; busySince = System.nanoTime(); }

    /** Lets the robot's clock move on by up to this much. Call it every frame. */
    public synchronized void tick(double milliseconds) {
        if (held) return;
        budget = Math.min(budget + milliseconds, MAX_BEHIND_MS);
        advance();
    }

    /** For the debugger: nothing moves while the program is stopped at a line. */
    public synchronized void hold(boolean on) { held = on; busySince = System.nanoTime(); }
    public synchronized boolean isHeld() { return held; }
    public synchronized Drawing drawing() { return drawing; }
    /** What went to FTC Dashboard's telemetry, which is for graphs. */
    public synchronized String graphed() { return graphed; }
    public synchronized List<Tuned.Value> tunable() { return tunable; }
    /** New steps for a gamepad's motors, once: strong, weak (0 to 255) and milliseconds of each. Null if there are none. */
    public synchronized int[] rumble(int gamepad) { int[] steps = rumbling[gamepad - 1]; rumbling[gamepad - 1] = null; return steps; }
    synchronized void setRumble(int gamepad, int[] steps) { if (gamepad >= 1 && gamepad <= 2) rumbling[gamepad - 1] = steps; }
    synchronized void setGraphed(String text) { graphed = text; }
    synchronized void setTunable(List<Tuned.Value> values) { tunable = List.copyOf(values); }
    synchronized void draw(double[] path, double[] pose, String lines) { drawing = new Drawing(path == null ? drawing.path : path, pose == null ? drawing.pose : pose, lines == null ? drawing.lines : lines); }
    synchronized void writePinpoint(String name, int register, double value) { Pinpoint p = world.pinpoints.get(id(name)); if (p != null) p.write(register, value); }

    public synchronized void start() {
        if (startedAt >= 0 || stopRequested) return;
        startedAt = time;
        if (kind == Compiler.Kind.AUTONOMOUS) world.startMatch(); else if (kind == Compiler.Kind.TELEOP) world.startMatchWithTeleop();
    }
    /** Starts by itself at this robot time and stops this many seconds later, so a run goes the same way every time. */
    public synchronized void planned(int startMilliseconds, double stopAfterSeconds) { startWhen = startMilliseconds; stopAfter = (int) Math.round(stopAfterSeconds * 1000); }
    public synchronized int time() { return time; }
    /** True when a program of this kind has to stop now: an autonomous after AUTO, and a TeleOp after TELEOP. */
    private boolean isItsPartOver() {
        rookieroute.game.Match.Phase phase = world.phase();
        if (phase == null || startedAt < 0 || kind == null) return false;
        return kind == Compiler.Kind.AUTONOMOUS ? phase == rookieroute.game.Match.Phase.TRANSITION || phase == rookieroute.game.Match.Phase.TELEOP || phase == rookieroute.game.Match.Phase.OVER : phase == rookieroute.game.Match.Phase.OVER;
    }

    public synchronized void requestStop() {
        stopRequested = true;
        world.motorsOff();
        wakeCode();
    }

    /** Call when the student's code has returned, crashed or been stopped by force. */
    public synchronized void codeEnded() {
        if (endedAt >= 0) return;
        endedAt = time;
        codeRunning = false;
        waiter = null;
        views.clear();
        world.motorsOff();
    }

    public synchronized boolean isStarted() { return startedAt >= 0; }
    public synchronized boolean isCodeRunning() { return codeRunning; }
    public synchronized double secondsSinceStart() { return startedAt < 0 ? 0 : ((endedAt >= 0 ? endedAt : time) - startedAt) / 1000.0; }
    public synchronized String telemetry() { return telemetry; }
    /** From -1 to 1. Pushing the robot forward or the arm up is positive, whichever way round the motor is mounted. */
    public synchronized double power(RobotSetup.Device motor) { return world.power(motor.id()); }
    /** Sends every loose ball off another way. The speed test keeps them all moving with this. */
    public synchronized void kickBalls() { world.kick(); }
    /** Somebody moves the robot or a piece by hand, in practice. */
    public synchronized void placeRobot(double x, double y, double heading) { world.placeRobot(x, y, heading); before = state = world.state(); }
    public synchronized void placePiece(int i, double x, double y) { world.placePiece(i, x, y); before = state = world.state(); }
    /** A person enters a NECTAR. False if the rules don't allow it now. */
    public synchronized boolean enterNectar() { return world.enterNectar(); }
    /** Encoder ticks a second. */
    public synchronized double velocity(RobotSetup.Device motor) { return world.velocity(motor.id()); }
    /** From -1 to 1, for a servo that keeps turning. */
    public synchronized double servoPower(RobotSetup.Device servo) { return world.servoPower(servo.id()); }
    /** Where a servo was last told to go, or null. */
    public synchronized Double servo(RobotSetup.Device servo) { return world.servo(); }
    /** Degrees turned left since the program was loaded. */
    public synchronized double heading() { return Math.toDegrees(world.heading() - facing); }
    /** Metres for a distance sensor, 1 or 0 for a touch sensor, red, green, blue and metres for a color sensor, and a camera's newest picture. */
    public synchronized double[] reading(RobotSetup.Sensor sensor) { return read(sensor); }
    public synchronized RobotState state() { return state.robot(); }
    public synchronized FieldState field() { return state; }
    /** The state between the last two steps that matches the time on screen, so motion looks even. */
    public synchronized FieldState shown() { return before.toward(state, Math.min(1, budget / STEP_MS)); }
    /** True once code has gone a long time without waiting: a loop that never calls opModeIsActive() or sleep(). */
    public synchronized boolean isStuck() { return codeRunning && !held && waiter == null && isBusyTooLong(); }

    /* What the program tells the robot, by the names in the configuration. */
    synchronized void setPower(String motor, double power) { if (listening()) world.setPower(id(motor), power); }
    synchronized void runTo(String motor, int target, double power) { if (listening()) world.runTo(id(motor), target + zeros.get(id(motor)), power); }
    synchronized void setBrake(String motor, boolean brake) { if (listening()) world.setBrake(id(motor), brake); }
    synchronized void setServo(String servo, double position) { if (listening()) world.setServo(position); }
    synchronized void setServoPower(String servo, double power) { if (listening()) world.setServoPower(id(servo), power); }
    synchronized void holdVelocity(String motor, double ticksPerSecond, Motor.Tuning tuning) { if (listening()) world.holdVelocity(id(motor), ticksPerSecond, tuning); }
    synchronized void resetEncoder(String motor) { if (listening()) world.resetEncoder(id(motor)); }
    private boolean listening() { return !stopRequested && codeRunning; }
    private String id(String name) { return setup.find(name).id(); }

    synchronized Sensors sensors() {
        java.util.List<String> ids = setup.devices().stream().filter(d -> d.type() == RobotSetup.Type.MOTOR).map(RobotSetup.Device::id).toList();
        return new Sensors(ids.stream().mapToInt(id -> world.ticks(id) - zeros.get(id)).toArray(), ids.stream().mapToDouble(world::velocity).toArray(), heading(), Math.toDegrees(world.turnRate()),
                setup.sensors().stream().map(this::read).toArray(double[][]::new));
    }

    synchronized java.util.Map<String, Object> blackboard() { return new java.util.LinkedHashMap<>(world.blackboard); }
    synchronized void setBlackboard(java.util.Map<String, Object> values) { world.blackboard.clear(); world.blackboard.putAll(values); }

    /** Comes before showPicture for the same picture. */
    synchronized void showFrame(String camera, int time, int width, byte[] pixels) { if (width > 0 && pixels.length % (3 * width) == 0) frames.put(camera, new CameraView.Frame(width, pixels)); }

    /** A time below 0 means this camera takes no more pictures. */
    synchronized void showPicture(String camera, int time, String marks) {
        RobotSetup.Sensor sensor = setup.sensor(setup.find(camera));
        if (time < 0) views.remove(camera);
        else if (codeRunning && taken.containsKey(time)) views.put(camera, new CameraView(sensor, camera, taken.get(time), CameraView.read(marks), frames.remove(camera)));
    }

    /** What a camera shows while code has one on, or null. With two on, it is the first by name. */
    public synchronized CameraView view() { return views.isEmpty() ? null : views.values().iterator().next(); }

    synchronized void setTelemetry(String text) { telemetry = text; }

    /** Student code is waiting. It is woken once this much robot time has passed, or on a stop. */
    synchronized void pause(int milliseconds, Waiter code) {
        waiter = code;
        wakeAt = time + Math.max(milliseconds, LOOP_MS);
        if (stopRequested) wakeCode(); else advance();
    }

    private boolean isBusyTooLong() { return System.nanoTime() - busySince > BUSY_GRACE_MS * 1_000_000L; }

    private void advance() {
        if (held) return;
        while (budget >= STEP_MS) {
            if (!codeRunning && endedAt < 0) return; // not loaded yet
            if (codeRunning) {
                if (startWhen >= 0 && time >= startWhen) start();
                if (stopAfter >= 0 && startedAt >= 0 && !stopRequested && time - startedAt >= stopAfter) requestStop();
                if (waiter != null && time >= wakeAt) wakeCode();
                if (waiter == null && !isBusyTooLong()) return;
            }
            budget -= STEP_MS;
            time += STEP_MS;
            before = state;
            world.step(STEP_MS / 1000.0);
            state = world.state();
            if (codeRunning && !stopRequested && isItsPartOver()) requestStop();
            if (time * PICTURES / 1000 != (time - STEP_MS) * PICTURES / 1000) takePictures();
        }
    }

    private void wakeCode() {
        Waiter code = waiter;
        waiter = null;
        busySince = System.nanoTime();
        if (code != null) code.wake(new Reply(startedAt >= 0, stopRequested, time, sensors()));
    }
}
