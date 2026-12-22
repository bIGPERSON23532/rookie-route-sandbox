package rookieroute.sim;

import java.util.HashMap;
import java.util.Map;

/**
 * One run of an OpMode on the simulated robot, from INIT to stopped. The robot's clock stands still while student
 * code works and moves on while it waits, so the same code gives the same result on any computer.
 * The window calls tick() and the student program's reader thread calls pause(), so everything is synchronized.
 */
public final class Session {
    /** What waiting code is told when it wakes up. */
    public record Reply(boolean started, boolean stopRequested, int time, Sensors sensors) {}
    /** Encoder ticks and ticks a second of each motor in the robot's own order, and degrees turned left since the program was loaded, and what each added sensor reads. */
    public record Sensors(int[] ticks, double[] speeds, double heading, double[][] readings) {}

    public interface Waiter { void wake(Reply reply); }

    static final int STEP_MS = 5;
    /** Loop time when code doesn't sleep, like a real robot's. */
    static final int LOOP_MS = 10;
    /** If drawing falls behind, the robot slows down instead of jumping ahead. */
    private static final double MAX_BEHIND_MS = 100;
    /** Code that goes this long without waiting (a loop that never waits, say) runs in real time. */
    static final int BUSY_GRACE_MS = 1500;

    private final World world;
    private final RobotSetup setup;
    private FieldState before;
    private FieldState state;
    /** Encoder zeros and heading when the program was loaded. */
    private final Map<String, Integer> zeros = new HashMap<>();
    private final double facing;
    private String telemetry = "";
    private int time;
    private int startedAt = -1;
    private double budget;
    private int endedAt = -1;
    private boolean codeRunning;
    private boolean stopRequested;
    private long busySince;
    private Waiter waiter;
    private int wakeAt;

    /** The world keeps its robot and blocks from one run to the next. */
    public Session(World world, RobotSetup setup) {
        this.world = world;
        this.setup = setup;
        before = state = world.state();
        facing = world.heading();
        world.motorsOff();
        for (RobotSetup.Device d : setup.devices()) if (d.type() == RobotSetup.Type.MOTOR) zeros.put(d.id(), world.zero(d.id()));
    }

    /** Call when the student's process is loaded. The clock stands still until then. */
    public synchronized void codeStarted() { codeRunning = true; busySince = System.nanoTime(); }

    /** Lets the robot's clock move on by up to this much. Call it every frame. */
    public synchronized void tick(double milliseconds) {
        budget = Math.min(budget + milliseconds, MAX_BEHIND_MS);
        advance();
    }

    public synchronized void start() { if (startedAt < 0 && !stopRequested) startedAt = time; }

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
    /** Encoder ticks a second. */
    public synchronized double velocity(RobotSetup.Device motor) { return world.velocity(motor.id()); }
    /** From -1 to 1, for a servo that keeps turning. */
    public synchronized double servoPower(RobotSetup.Device servo) { return world.servoPower(servo.id()); }
    /** Where a servo was last told to go, or null. */
    public synchronized Double servo(RobotSetup.Device servo) { return world.servo(); }
    /** Degrees turned left since the program was loaded. */
    public synchronized double heading() { return Math.toDegrees(world.heading() - facing); }
    /** Metres for a distance sensor, 1 or 0 for a touch sensor, and red, green, blue and metres for a color sensor. */
    public synchronized double[] reading(RobotSetup.Sensor sensor) { return world.read(sensor); }
    public synchronized RobotState state() { return state.robot(); }
    public synchronized FieldState field() { return state; }
    /** The state between the last two steps that matches the time on screen, so motion looks even. */
    public synchronized FieldState shown() { return before.toward(state, Math.min(1, budget / STEP_MS)); }
    /** True once code has gone a long time without waiting: a loop that never calls opModeIsActive() or sleep(). */
    public synchronized boolean isStuck() { return codeRunning && waiter == null && isBusyTooLong(); }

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
        return new Sensors(ids.stream().mapToInt(id -> world.ticks(id) - zeros.get(id)).toArray(), ids.stream().mapToDouble(world::velocity).toArray(), heading(),
                setup.sensors().stream().map(world::read).toArray(double[][]::new));
    }

    synchronized void setTelemetry(String text) { telemetry = text; }

    /** Student code is waiting. It is woken once this much robot time has passed, or on a stop. */
    synchronized void pause(int milliseconds, Waiter code) {
        waiter = code;
        wakeAt = time + Math.max(milliseconds, LOOP_MS);
        if (stopRequested) wakeCode(); else advance();
    }

    private boolean isBusyTooLong() { return System.nanoTime() - busySince > BUSY_GRACE_MS * 1_000_000L; }

    private void advance() {
        while (budget >= STEP_MS) {
            if (!codeRunning && endedAt < 0) return; // not loaded yet
            if (codeRunning) {
                if (waiter != null && time >= wakeAt) wakeCode();
                if (waiter == null && !isBusyTooLong()) return;
            }
            budget -= STEP_MS;
            time += STEP_MS;
            before = state;
            world.step(STEP_MS / 1000.0);
            state = world.state();
        }
    }

    private void wakeCode() {
        Waiter code = waiter;
        waiter = null;
        busySince = System.nanoTime();
        if (code != null) code.wake(new Reply(startedAt >= 0, stopRequested, time, sensors()));
    }
}
