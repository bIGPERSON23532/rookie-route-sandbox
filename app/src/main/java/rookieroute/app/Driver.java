package rookieroute.app;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javafx.application.Platform;
import rookieroute.game.Match;
import rookieroute.sim.CameraView;
import rookieroute.sim.Compiler;
import rookieroute.sim.Debugger;
import rookieroute.sim.FieldState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.Session;
import rookieroute.sim.StudentProcess;
import rookieroute.sim.Tuned;
import rookieroute.sim.Variation;
import rookieroute.sim.World;

/** INIT, START and STOP: holds the program that is on the robot, and runs it. Use it from the window's thread. */
final class Driver {
    enum State { STOPPED, READY, RUNNING, STOPPING }
    static final int AUTONOMOUS_SECONDS = 30;

    private State state = State.STOPPED;
    private RobotSetup setup = RobotSetup.of(RobotSetup.Kind.ARM);
    private Place place = Place.of(setup.kind());
    private World world = new World(setup, place.setting(), Variation.NONE);
    private FieldState start = world.state(), field = start;
    /** What is different in this run, for watching one of many again. */
    private Variation variation = Variation.NONE;
    private Compiler.Result program;
    private Compiler.OpModeInfo selected;
    private boolean limited = true;
    /** Kept after the program ends, so the robot can roll out and blocks can land. */
    private Session session;
    /** False once another OpMode is chosen: the clock belongs to the one that ran before. */
    private boolean clockCounts, telemetryCounts;
    private StudentProcess process;
    private CompletableFuture<StudentProcess> spare;
    private StudentProcess.Ending error;
    private Runnable changed = () -> {};
    /** What the debugger tells the window. Null while nothing is debugged. */
    private final Debugger.Listener debugging;
    private Debugger debugger, spareDebugger;
    private boolean debugs;
    private Map<String, Map<Integer, String>> breakpoints = Map.of();
    private boolean stopsOnCrash;
    private Debugger.Stop stop;
    /** Values changed while tuning, kept until the code changes. */
    private final Map<String, String> tuned = new LinkedHashMap<>();
    /** What the last run sent, kept after it ends. */
    private List<Tuned.Value> tunable = List.of();
    private Past past = new Past();
    private boolean pausedByHand, laptopCamera;
    private double speed = 1;
    private int endRecordingAt = -1;
    private final int[][] rumbling = new int[2][];

    Driver() { this(new Debugger.Listener() { @Override public void stopped(Debugger.Stop stop) {} @Override public void resumed() {} }); }
    Driver(Debugger.Listener listener) {
        debugging = new Debugger.Listener() {
            @Override public void stopped(Debugger.Stop at) { Platform.runLater(() -> { if (session == null || state == State.STOPPED) return; stop = at; session.hold(true); changed.run(); listener.stopped(at); }); }
            @Override public void resumed() { Platform.runLater(() -> { stop = null; if (session != null) session.hold(pausedByHand); changed.run(); listener.resumed(); }); }
        };
        spare = prepare();
    }

    /** Starts the next process early, so INIT feels instant. */
    private CompletableFuture<StudentProcess> prepare() {
        Debugger with = spareDebugger = debugs ? new Debugger(debugging) : null;
        return CompletableFuture.supplyAsync(() -> {
            try { return with == null ? new StudentProcess() : new StudentProcess(with); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        });
    }

    void onChange(Runnable action) { changed = action; }

    /** Puts a compiled program on the robot, keeping the same OpMode selected if it is still there. */
    void load(Compiler.Result next) {
        stop();
        if (program == null || !sameClasses(program.classes(), next.classes())) tuned.clear();
        program = next;
        error = null;
        selected = selected == null ? null : named(selected.name());
        if (selected == null && !next.opModes().isEmpty()) selected = next.opModes().stream().filter(m -> m.kind() == Compiler.Kind.TELEOP).findFirst().orElse(next.opModes().get(0));
        changed.run();
    }

    /** Takes the old program off the robot while a new one compiles, so INIT can't run old code. */
    private static boolean sameClasses(Map<String, byte[]> a, Map<String, byte[]> b) { return a.keySet().equals(b.keySet()) && a.entrySet().stream().allMatch(e -> java.util.Arrays.equals(e.getValue(), b.get(e.getKey()))); }
    void waitForProgram() { stop(); program = null; error = null; changed.run(); }

    private Compiler.OpModeInfo named(String name) { return opModes().stream().filter(m -> m.name().equals(name)).findFirst().orElse(null); }

    /** Takes the program off the robot, and puts this robot on a fresh field. */
    void open(RobotSetup next, Place at) { program = null; selected = null; error = null; tuned.clear(); tunable = List.of(); past = new Past(); breakpoints = Map.of(); setup = next; place = at; resetField(); }
    void open(RobotSetup next) { open(next, Place.of(next.kind())); }
    /** Another field, alliance or starting place. */
    void setPlace(Place next) { place = next; resetField(); }
    Place place() { return place; }

    /** New names or sensors for the same robot. Only while nothing runs. */
    void rename(RobotSetup next) { if (isBusy()) throw new IllegalStateException("running"); boolean built = !next.build().equals(setup.build()) || !next.sensors().equals(setup.sensors()); setup = next; error = null; if (built) { resetField(); return; } changed.run(); }

    void select(Compiler.OpModeInfo opMode) { selected = opMode; error = null; clockCounts = telemetryCounts = false; changed.run(); }

    void init() {
        if (state != State.STOPPED || selected == null || program == null) return;
        Match.Phase phase = field.match() == null ? null : field.match().phase();
        // A MATCH that is over, or has begun without this AUTO, starts again.
        if (phase == Match.Phase.OVER || phase != null && phase != Match.Phase.READY && phase != Match.Phase.PRACTICE && selected.kind() == Compiler.Kind.AUTONOMOUS) resetField();
        error = null;
        state = State.READY;
        clockCounts = telemetryCounts = true;
        Session run = session = new Session(world, setup, selected.kind());
        pausedByHand = false;
        stop = null;
        endRecordingAt = -1;
        past = new Past();
        tunable = List.of();
        if (spare == null) spare = prepare();
        Debugger with = debugger = spareDebugger;
        spareDebugger = null;
        if (with != null) { with.setBreakpoints(breakpoints); with.setStopsOnCrash(stopsOnCrash); }
        if (plannedSeconds > 0) { run.planned(500, plannedSeconds); plannedSeconds = 0; }
        Compiler.OpModeInfo opMode = selected;
        Compiler.Result running = program;
        CompletableFuture<StudentProcess> starting = spare;
        spare = null;
        starting.whenComplete((started, failure) -> Platform.runLater(() -> {
            if (failure != null) { finish(run, running, new StudentProcess.Ending("Java could not be started: " + failure.getCause(), "", 0)); return; }
            if (run != session || state == State.STOPPED) { started.close(); return; }
            process = started;
            process.laptopCamera = laptopCamera;
            tuned.forEach(process::tune);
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
        pausedByHand = false;
        if (stop != null && debugger != null) { debugger.setBreakpoints(Map.of()); debugger.setStopsOnCrash(false); debugger.resume(); }
        session.hold(false);
        if (process != null) process.stop(); else session.requestStop();
        changed.run();
    }

    private void finish(Session run, Compiler.Result ran, StudentProcess.Ending ending) {
        if (run != session) return;
        state = State.STOPPED;
        process = null;
        debugger = null;
        stop = null;
        endRecordingAt = run.time() + 2000;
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
        session.tick(milliseconds * speed);
        if (state == State.READY && session.isStarted()) { state = State.RUNNING; changed.run(); } // one that starts by itself
        field = session.shown();
        for (int i = 0; i < 2; i++) { int[] next = session.rumble(i + 1); if (next != null) rumbling[i] = next; }
        if (!session.tunable().isEmpty()) tunable = session.tunable();
        record();
        if (state == State.RUNNING && place.field() != rookieroute.sim.Field.BIOBUZZ && limited && selected.kind() == Compiler.Kind.AUTONOMOUS && session.secondsSinceStart() >= AUTONOMOUS_SECONDS) stop();
    }

    /** Keeps this moment, from INIT until things have come to rest. */
    private void record() {
        double now = session.time() / 1000.0;
        if (endRecordingAt >= 0 && session.time() > endRecordingAt && !(field.match() != null && !field.match().settled()) || !past.wants(now)) return;
        if (state == State.STOPPED && endRecordingAt < 0) return;
        if (past.started() < 0 && session.isStarted()) past.start(now - session.secondsSinceStart());
        Map<String, Double> powers = new LinkedHashMap<>();
        for (RobotSetup.Device d : setup.devices()) if (d.type() == RobotSetup.Type.MOTOR) { powers.put(setup.name(d) + " power", session.power(d)); if (d.id().equals(World.LAUNCHER)) powers.put(setup.name(d) + " velocity", session.velocity(d)); }
        past.add(now, session.field(), session.telemetry(), session.graphed(), powers);
    }

    /** Runs the selected program once more as run number seed of many: the same start, battery and grip. 0 is the exact one. */
    void replay(long seed, Variation.Amount amount, double seconds, Map<String, String> values) {
        resetField();
        variation = seed <= 0 ? Variation.NONE : Variation.number(seed, amount);
        world = new World(setup, place.setting(), variation);
        field = world.state();
        variation = Variation.NONE;
        tuned.clear();
        tuned.putAll(values);
        plannedSeconds = seconds;
        init();
    }
    private double plannedSeconds;

    void resetField() {
        stop();
        stop = null;
        debugger = null;
        endRecordingAt = -1;
        pausedByHand = false;
        session = null;
        state = State.STOPPED;
        if (process != null) { process.close(); process = null; }
        if (spare == null) spare = prepare();
        world = new World(setup, place.setting(), Variation.NONE);
        field = start = world.state();
        changed.run();
    }

    void close() {
        if (process != null) process.close();
        if (spare == null) return;
        // One that is just being made must not be left behind when the app ends.
        try { spare.get(2, TimeUnit.SECONDS).close(); } catch (ExecutionException | TimeoutException e) { /* there is none */ } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    /* ---- Debugging ---- */

    /** Lines to stop at, by file, with a condition or an empty text. A program runs under the debugger only if there is something to stop for. */
    void setBreakpoints(Map<String, Map<Integer, String>> next, boolean onCrash) {
        breakpoints = next;
        stopsOnCrash = onCrash;
        if (debugger != null) { debugger.setBreakpoints(next); debugger.setStopsOnCrash(onCrash); }
        boolean wanted = onCrash || next.values().stream().anyMatch(m -> !m.isEmpty());
        if (wanted == debugs) return;
        debugs = wanted;
        CompletableFuture<StudentProcess> old = spare;
        if (old == null) return; // the next one is made when this run ends
        old.thenAccept(StudentProcess::close);
        spare = prepare();
    }
    /** Null if this run isn't debugged. */
    Debugger debugger() { return debugger; }
    /** Where the program stands now, or null while it runs. */
    Debugger.Stop stopped() { return stop; }

    /* ---- Time ---- */

    boolean isPaused() { return session != null && isBusy() && session.isHeld(); }
    /** The clock, the robot and the MATCH stand still. At a breakpoint this goes on instead. */
    void pause(boolean on) {
        if (session == null || !isBusy()) return;
        pausedByHand = on;
        if (!on && stop != null) debugger.resume(); else session.hold(on);
        changed.run();
    }
    double speed() { return speed; }
    void setSpeed(double next) { speed = next; }
    Past past() { return past; }

    /* ---- Tuning and drawing ---- */

    /** What can be tuned in the program that ran last, with the values it has now. */
    List<Tuned.Value> tunable() { return tunable; }
    void tune(String name, String text) { tuned.put(name, text); if (process != null) process.tune(name, text); }
    Map<String, String> tuned() { return tuned; }
    Session.Drawing drawing() { return session == null ? null : session.drawing(); }
    int[] rumble(int gamepad) { int[] steps = rumbling[gamepad - 1]; rumbling[gamepad - 1] = null; return steps; }
    void setLaptopCamera(boolean on) { laptopCamera = on; }
    boolean laptopCamera() { return laptopCamera; }
    Compiler.Result program() { return program; }

    /* ---- Hands on the field ---- */

    boolean enterNectar() { if (session != null) return session.enterNectar(); boolean entered = world.enterNectar(); field = world.state(); return entered; }
    /** Moves the robot or a piece, if the rules are off and nothing runs by itself. */
    boolean mayMove() { return field.match() == null || field.match().phase() == Match.Phase.PRACTICE; }
    void placeRobot(double x, double y, double heading) { hands().placeRobot(x, y, heading); field = session.field(); if (past.isEmpty()) place = place.at(field.robot()); }
    void placePiece(int i, double x, double y) { hands().placePiece(i, x, y); field = session.field(); }
    /** Before anything ran there is no clock, so one that stands still. */
    private Session hands() { if (session == null) { session = new Session(world, setup); session.codeEnded(); clockCounts = telemetryCounts = false; } return session; }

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
    /** True while the clock shown belongs to the chosen OpMode. */
    boolean clockCounts() { return clockCounts; }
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
    /** What the robot's camera shows while code has it on, or null. */
    CameraView view() { return session == null ? null : session.view(); }
    double heading() { return session == null ? 0 : session.heading(); }
}
