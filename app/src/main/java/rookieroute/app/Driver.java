package rookieroute.app;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javafx.application.Platform;
import rookieroute.sim.Compiler;
import rookieroute.sim.FieldState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.Session;
import rookieroute.sim.StudentProcess;
import rookieroute.sim.World;

/** INIT, START and STOP: holds the program that is on the robot, and runs it. Use it from the window's thread. */
final class Driver {
    enum State { STOPPED, READY, RUNNING, STOPPING }
    static final int AUTONOMOUS_SECONDS = 30;

    private State state = State.STOPPED;
    private RobotSetup setup = RobotSetup.of(RobotSetup.Kind.ARM);
    private World world = new World(setup.kind());
    private FieldState start = World.start(setup.kind()), field = start;
    private Compiler.Result program;
    private Compiler.OpModeInfo selected;
    private boolean limited = true;
    /** Kept after the program ends, so the robot can roll out and blocks can land. */
    private Session session;
    /** False once another OpMode is chosen: the clock belongs to the one that ran before. */
    private boolean clockCounts, telemetryCounts;
    private StudentProcess process;
    private CompletableFuture<StudentProcess> spare = prepare();
    private StudentProcess.Ending error;
    private Runnable changed = () -> {};

    /** Starts the next process early, so INIT feels instant. */
    private static CompletableFuture<StudentProcess> prepare() {
        return CompletableFuture.supplyAsync(() -> {
            try { return new StudentProcess(); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        });
    }

    void onChange(Runnable action) { changed = action; }

    /** Puts a compiled program on the robot, keeping the same OpMode selected if it is still there. */
    void load(Compiler.Result next) {
        stop();
        program = next;
        error = null;
        selected = selected == null ? null : named(selected.name());
        if (selected == null && !next.opModes().isEmpty()) selected = next.opModes().stream().filter(m -> m.kind() == Compiler.Kind.TELEOP).findFirst().orElse(next.opModes().get(0));
        changed.run();
    }

    /** Takes the old program off the robot while a new one compiles, so INIT can't run old code. */
    void waitForProgram() { stop(); program = null; error = null; changed.run(); }

    private Compiler.OpModeInfo named(String name) { return opModes().stream().filter(m -> m.name().equals(name)).findFirst().orElse(null); }

    /** Takes the program off the robot, and puts this robot on a fresh field. */
    void open(RobotSetup next) { program = null; selected = null; error = null; setup = next; resetField(); }

    /** New names or sensors for the same robot. Only while nothing runs. */
    void rename(RobotSetup next) { if (isBusy()) throw new IllegalStateException("running"); setup = next; error = null; changed.run(); }

    void select(Compiler.OpModeInfo opMode) { selected = opMode; error = null; clockCounts = telemetryCounts = false; changed.run(); }

    void init() {
        if (state != State.STOPPED || selected == null || program == null) return;
        error = null;
        state = State.READY;
        clockCounts = telemetryCounts = true;
        Session run = session = new Session(world, setup);
        Compiler.OpModeInfo opMode = selected;
        Compiler.Result running = program;
        CompletableFuture<StudentProcess> starting = spare;
        spare = null;
        starting.whenComplete((started, failure) -> Platform.runLater(() -> {
            if (failure != null) { finish(run, running, new StudentProcess.Ending("Java could not be started: " + failure.getCause(), "", 0)); return; }
            if (run != session || state == State.STOPPED) { started.close(); return; }
            process = started;
            process.run(opMode.className(), running.classes(), setup, run, ending -> Platform.runLater(() -> finish(run, running, ending)));
            if (state == State.STOPPING) process.stop();
            spare = prepare();
        }));
        changed.run();
    }

    void start() {
        if (state != State.READY) return;
        state = State.RUNNING;
        session.start();
        changed.run();
    }

    void stop() {
        if (state != State.READY && state != State.RUNNING) return;
        state = State.STOPPING;
        if (process != null) process.stop(); else session.requestStop();
        changed.run();
    }

    private void finish(Session run, Compiler.Result ran, StudentProcess.Ending ending) {
        if (run != session) return;
        state = State.STOPPED;
        process = null;
        if (spare == null) spare = prepare();
        error = ending.message().isEmpty() || ran != program ? null : ending; // a mistake in replaced code is no news
        // As on a real Driver Station, an Autonomous lines up the TeleOp it names.
        Compiler.OpModeInfo next = error == null && run.isStarted() && !selected.next().isEmpty() ? named(selected.next()) : null;
        if (next != null) { selected = next; clockCounts = false; }
        changed.run();
    }

    /** Call every frame, with what the two gamepads are doing. */
    void tick(double milliseconds, double[] gamepad1, double[] gamepad2) {
        if (session == null) return;
        if (process != null) process.setGamepads(gamepad1, gamepad2);
        session.tick(milliseconds);
        field = session.shown();
        if (state == State.RUNNING && limited && selected.kind() == Compiler.Kind.AUTONOMOUS && session.secondsSinceStart() >= AUTONOMOUS_SECONDS) stop();
    }

    void resetField() {
        stop();
        session = null;
        state = State.STOPPED;
        if (process != null) { process.close(); process = null; }
        if (spare == null) spare = prepare();
        world = new World(setup.kind());
        field = start = World.start(setup.kind());
        changed.run();
    }

    void close() {
        if (process != null) process.close();
        if (spare == null) return;
        // One that is just being made must not be left behind when the app ends.
        try { spare.get(2, TimeUnit.SECONDS).close(); } catch (ExecutionException | TimeoutException e) { /* there is none */ } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    State state() { return state; }
    boolean isBusy() { return state != State.STOPPED; }
    boolean isStuck() { return state != State.STOPPED && session != null && session.isStuck(); }
    boolean isLoaded() { return program != null; }
    List<Compiler.OpModeInfo> opModes() { return program == null ? List.of() : program.opModes(); }
    Compiler.OpModeInfo selected() { return selected; }
    RobotSetup setup() { return setup; }
    StudentProcess.Ending error() { return error; }
    boolean isLimited() { return limited; }
    void setLimited(boolean on) { limited = on; changed.run(); }
    /** True if an OpMode has moved the robot since the field was last reset. */
    boolean hasRun() { return field != start; }
    FieldState field() { return field; }
    double seconds() { return session == null || !clockCounts ? 0 : session.secondsSinceStart(); }
    String telemetry() { return session == null || !telemetryCounts ? "" : session.telemetry(); }
    double power(RobotSetup.Device motor) { return session == null ? 0 : session.power(motor); }
    /** For the speed test. */
    void kickBalls() { if (session != null) session.kickBalls(); }
    double velocity(RobotSetup.Device motor) { return session == null ? 0 : session.velocity(motor); }
    double servoPower(RobotSetup.Device servo) { return session == null ? 0 : session.servoPower(servo); }
    /** Where a servo was told to go, or null if no code has moved it yet. */
    Double servo(RobotSetup.Device servo) { return session == null ? null : session.servo(servo); }
    /** What an added sensor reads, also before anything has run. */
    double[] reading(RobotSetup.Sensor sensor) { return session == null ? world.read(sensor) : session.reading(sensor); }
    double heading() { return session == null ? 0 : session.heading(); }
}
