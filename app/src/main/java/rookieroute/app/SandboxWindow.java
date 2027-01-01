package rookieroute.app;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import rookieroute.game.Alliance;
import rookieroute.game.Match;
import rookieroute.game.Staging;
import rookieroute.sim.Compiler;
import rookieroute.sim.Debugger;
import rookieroute.sim.Field;
import rookieroute.sim.FieldState;
import rookieroute.sim.GoalState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;

/** The whole window: Home with your projects, and a workspace for each kind of work. */
final class SandboxWindow {
    enum Mode {
        HOME(""), CODE("Code"), ROBOT("Robot"), DRIVE("Drive"), RUNS("Runs"), LOGS("Logs");
        final String label;
        Mode(String label) { this.label = label; }
    }

    final StackPane root = new StackPane();
    final FieldView field;
    final Driver driver = new Driver(new Debugger.Listener() {
        @Override public void stopped(Debugger.Stop stop) { programStopped(); }
        @Override public void resumed() { files.setStoppedAt(null, 0); debug.draw(); }
    });
    final Pad pad = new Pad();
    final CodeFiles files = new CodeFiles(root, this::codeChanged, driver::setup);
    final StationPanel station;
    private final Controllers controllers = new Controllers();

    /** Null while the speed test runs, which saves nothing. */
    private final Projects projects;
    private final Settings settings;
    private final Sounds sounds = new Sounds();
    private final HomeView home;
    private Projects.Project project;
    private final Label saved = Ui.label("", "dim", "small");
    private final HBox brand = new HBox(10);
    private Stage stage;

    /** The part to draw a red line around, or null. */
    private String pointed;
    /** On the field while driving, if the robot has a camera. */
    final CameraPanel camera;
    private final StackPane drive = new StackPane();
    private final StationWindow stationWindow = new StationWindow();
    private final Names names = new Names(driver, stationWindow);
    final MotorList motors = new MotorList(names, new ListWindow());
    /** With many motors the list is taller than a small window. */
    private final ScrollPane side = new ScrollPane(motors);
    /** The list's own window, while it has one. */
    private Stage listStage;
    private final BorderPane work = new BorderPane();
    /** What the keys below the field were last drawn for. */
    private String barControls = "";
    private static final double NAMES_FIT = 1000;

    /* The code workspace */
    final CodeTools tools = new CodeTools(files, root, new CodeTools.Window() {
        @Override public <T> void ask(java.util.function.Function<Compiler, T> work, Consumer<T> then) { withCompiler(work, then); }
        @Override public void showUsages(String title, List<CodeTools.Found> places) { usages.show(title, places); codeTools.show("Find"); }
        @Override public void say(String text) { SandboxWindow.this.say(text); }
    });
    final FileTree tree = new FileTree(files, tools);
    private final UsagesPanel usages = new UsagesPanel(tools);
    final DebugPanel debug;
    final ToolTabs codeTools = new ToolTabs(this::layOut), driveTools = new ToolTabs(this::layOut);
    private final VBox strip = new VBox(2);
    private boolean treeOpen = true;

    /* Driving */
    final MatchBar match = new MatchBar(this::enterNectar);
    final Timeline timeline;
    final TuningPanel tuning;
    final GraphPanel graph = new GraphPanel();
    private final ScorePanel score = new ScorePanel();
    private final HBox fieldBar = new HBox(8);
    /** The field's own window, for a second screen. */
    private Stage fieldStage;

    final RobotView robot = new RobotView(next -> names.change(next), id -> pointed = id);
    final RunsView runs;
    final LogsView logs;

    private final HBox status = new HBox(16);
    private final Label said = Ui.label("", "small"), about = Ui.label("", "small", "dim");
    private final Button problemCount = Ui.button("", () -> { open(Mode.CODE); codeTools.show("Problems"); }, "status-button");
    private final HBox runBar = new HBox(2);
    private final Button send = Ui.button("Send to robot", () -> send(true), "run-button");
    /** Panels beside each other, with where their borders were put. */
    private final Map<String, double[]> borders = new java.util.HashMap<>();
    private final Map<String, SplitPane> splits = new java.util.HashMap<>();
    private final BorderPane frame = new BorderPane();
    private final HBox bar = new HBox(12), tabs = new HBox();
    private final VBox problems = new VBox(6);
    private final ExecutorService compiling = Executors.newSingleThreadExecutor(work -> { Thread t = new Thread(work, "compiler"); t.setDaemon(true); return t; });
    private Compiler compiler;
    private Look look;
    /** What the sounds were about last. */
    private Driver.State heard = Driver.State.STOPPED;
    private GoalState heardGoal;
    private Match.Phase heardPhase;
    private int heardTips;
    private Mode mode;
    /** The newest result and the files it belongs to. */
    private Map<String, String> checkedFiles;
    private Compiler.Result checked;
    /** The files being compiled now, and what to do with the result. */
    private volatile Map<String, String> checkingFiles;
    private final List<Consumer<Compiler.Result>> waiting = new ArrayList<>();
    private final Pace pace = new Pace();
    private long last;
    private AnimationTimer timer;
    /** Set by the speed test: called with each frame's length in milliseconds, and may replace the gamepad. */
    java.util.function.DoubleConsumer eachFrame = ms -> {};
    java.util.function.Supplier<double[]> gamepad = () -> {
        Controllers.Held real = controllers.player(1);
        return real == null ? pad.state() : Controllers.join(pad.state(), real.state());
    };
    /** Whether the code reads gamepad2, so the station shows it even when it isn't plugged in. */
    private boolean secondUsed;

    SandboxWindow(Projects projects) {
        this.projects = projects;
        settings = projects == null ? new Settings(null) : projects.settings();
        look = settings.look();
        if (look == Look.LIGHT) root.getStyleClass().add("light");
        home = projects == null ? null : new HomeView(projects, root, look, this::openProject);
        field = new FieldView(look, new RobotModel(look, driver.setup()));
        files.load(StarterCode.ARM.files(), StarterCode.ARM.first());
        camera = new CameraPanel(settings, driver.setup());
        StackPane.setAlignment(camera, Pos.BOTTOM_LEFT);
        StackPane.setMargin(camera, new Insets(16));
        drive.setMinSize(0, 0);
        station = new StationPanel(driver, stationWindow, names);
        debug = new DebugPanel(driver, root, frame -> files.setStoppedAt(frame.file(), frame.line()), on -> sendBreakpoints());
        timeline = new Timeline(driver, this::saveLog);
        tuning = new TuningPanel(driver, files);
        runs = new RunsView(new RunsWindow());
        logs = new LogsView(root, driver, () -> stage);
        files.setTools(tools);
        files.onFiles(tree::draw);
        files.onBreakpoints(this::sendBreakpoints);
        codeTools.add("Problems", problems);
        codeTools.add("Find", usages);
        codeTools.add("Debugger", new StackPane());
        codeTools.show("Problems");
        driveTools.add("Score", score);
        driveTools.add("Tuning", tuning);
        driveTools.add("Graph", graph);
        driveTools.add("Debugger", new StackPane());
        graph.onPick(timeline::lookAt);
        field.setHands(new FieldView.Hands() {
            @Override public boolean may() { return mode == Mode.DRIVE && driver.mayMove() && timeline.looking() == null; }
            @Override public void robot(double x, double y, double heading) { driver.placeRobot(x, y, heading); keepPlace(); }
            @Override public void piece(int i, double x, double y) { driver.placePiece(i, x, y); }
        });
        motors.setSetup(driver.setup());
        driver.onChange(() -> {
            hearState();
            station.draw();
            debug.draw();
            drawRunBar();
            if (driver.stopped() == null) files.setStoppedAt(null, 0);
            if (mode == Mode.DRIVE) { drawFieldBar(); if (!controls().equals(barControls)) drawBar(); }
        });
        field.onCameraMoved(this::drawFieldBar);
        side.getStyleClass().add("side-scroll");
        strip.getStyleClass().add("strip");
        side.setFitToWidth(true);
        side.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.getStyleClass().add("window");
        bar.getStyleClass().add("bottom-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        problems.getStyleClass().add("problems");
        fieldBar.getStyleClass().add("field-bar");
        fieldBar.setAlignment(Pos.CENTER_LEFT);
        status.getStyleClass().add("status-bar");
        status.setAlignment(Pos.CENTER_LEFT);
        said.setWrapText(false);
        about.setWrapText(false);
        status.getChildren().addAll(problemCount, said, Ui.gap(), about);
        runBar.setAlignment(Pos.CENTER);
        frame.setTop(header());
        root.getChildren().add(frame);
        applySettings();
        open(projects == null ? Mode.CODE : Mode.HOME);
    }

    void show(Stage stage) {
        this.stage = stage;
        Scene scene = new Scene(root, 1366, 740);
        scene.getStylesheets().add(getClass().getResource("app.css").toExternalForm());
        scene.setFill(look.ground);
        listenForKeys(scene);
        stage.focusedProperty().addListener((o, was, is) -> { if (!is) pad.releaseAll(); });
        stage.setTitle("Rookie Route Sandbox");
        stage.setOnCloseRequest(e -> { if (!saveCode()) { e.consume(); saveThen(stage::close); } });
        stage.setMinWidth(1040);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
        timer = new AnimationTimer() {
            @Override public void handle(long ignored) {
                long now = System.nanoTime();
                double ms = last == 0 ? 0 : (now - last) / 1e6;
                last = now;
                eachFrame.accept(ms);
                tick(pace.step(ms));
            }
        };
        timer.start();
        controllers.start();
        drawLooks();
        check(result -> {}); // warms up the compiler while the student picks a project
    }

    void close() {
        leaveProject();
        if (timer != null) timer.stop();
        if (listStage != null) listStage.hide();
        if (fieldStage != null) fieldStage.hide();
        runs.stop();
        controllers.close();
        sounds.close();
        driver.close();
        compiling.shutdownNow();
    }

    private void tick(double ms) {
        if (mode == Mode.HOME) return;
        Controllers.Held real = controllers.player(1), realSecond = controllers.player(2);
        double[] first = gamepad.get(), second = realSecond == null ? new double[7] : realSecond.state();
        driver.tick(ms, first, second);
        for (int i = 1; i < 3; i++) { int[] steps = driver.rumble(i); if (steps != null) controllers.rumble(i, steps); }
        hearGoal();
        field.model().point(pointed);
        if (mode == Mode.LOGS) { logs.tick(field, ms / 1000); return; }
        if (mode == Mode.RUNS) return;
        Past.Moment looking = mode == Mode.DRIVE ? timeline.looking() : null;
        FieldState now = looking == null ? driver.field() : looking.field();
        field.show(now, ms / 1000);
        field.draw(looking == null ? driver.drawing() : null);
        field.showGhost(null);
        motors.update(driver);
        if (mode == Mode.ROBOT) { robot.show(driver.setup(), driver.isBusy()); return; }
        if (codeTools.shown() != null && codeTools.shown().equals("Debugger") || mode == Mode.DRIVE) tuning.update();
        if (mode != Mode.DRIVE) return;
        match.show(now.match());
        timeline.update();
        if (driveTools.shown() != null) switch (driveTools.shown()) {
            case "Score" -> score.show(now.match());
            case "Graph" -> graph.show(GraphPanel.of(driver.past()), looking == null && driver.isBusy() && !driver.isPaused(), looking == null ? -1 : looking.seconds());
            default -> { }
        }
        station.lookAt(looking == null ? null : looking.telemetry());
        station.showPads(first, real == null ? null : real.name(), second, realSecond == null ? null : realSecond.name(), secondUsed);
        station.update();
        camera.show(driver.view(), ms, field.getWidth());
    }

    /* ---- Sounds ---- */

    private void hearState() {
        Driver.State now = driver.state();
        if (now == heard) return;
        if (now == Driver.State.READY) sounds.play(Sounds.Sound.INIT);
        else if (now == Driver.State.RUNNING) sounds.play(Sounds.Sound.START);
        else if (now == Driver.State.STOPPED && driver.error() != null) sounds.play(Sounds.Sound.MISTAKE);
        else if (now == Driver.State.STOPPED) sounds.play(Sounds.Sound.STOP);
        heard = now;
    }

    private void hearGoal() {
        GoalState now = driver.field().goal(), before = heardGoal;
        heardGoal = now;
        var match = driver.field().match();
        int tips = match == null ? 0 : match.redTips() + match.blueTips();
        if (match != null && heardPhase != null && match.phase() != heardPhase) sounds.play(match.phase() == Match.Phase.OVER || match.phase() == Match.Phase.TRANSITION ? Sounds.Sound.STOP : Sounds.Sound.START);
        else if (tips > heardTips) sounds.play(Sounds.Sound.TIP);
        heardPhase = match == null ? null : match.phase();
        heardTips = tips;
        if (now == null || before == null) return;
        if (now.tips() > before.tips()) sounds.play(Sounds.Sound.TIP);
        else if (now.inside() > before.inside()) sounds.play(Sounds.Sound.SCORE);
    }

    /* ---- Settings ---- */

    /** Makes everything follow the settings. */
    private void applySettings() {
        if (settings.look() != look) setLook(settings.look());
        sounds.setOn(settings.sound());
        sounds.setVolume(settings.volume() / 100.0);
        files.setOptions(new Editor.Options(settings.codeSize(), settings.suggests(), settings.closesBrackets(), settings.wraps()));
        field.setGlides(settings.glides());
        field.setTrailShown(settings.showsTrail());
        controllers.setDeadZone(settings.deadZone() / 100.0);
        pad.setKeys(settings.keys());
        driver.setLaptopCamera(settings.laptopCamera());
        if (mode == Mode.DRIVE) drawBar();
    }

    private void openSettings() {
        if (root.getChildren().size() > 1) return; // another card is open
        pad.releaseAll();
        SettingsPanel.show(root, settings, this::applySettings, () -> sounds.play(Sounds.Sound.START));
    }

    private void sizeCode(int size) { settings.setCodeSize(size); applySettings(); }

    /** Driving, and the keys for the settings. The hardware list's own window listens too, so you can drive with it in front. */
    private void listenForKeys(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            boolean alone = root.getChildren().size() == 1;
            if (alone && mode != Mode.HOME && debug.pressed(e)) { e.consume(); return; }
            if (alone && mode == Mode.CODE && e.isShortcutDown() && e.isShiftDown() && e.getCode() == KeyCode.F) { codeTools.show("Find"); usages.ask(files.editor().selected()); e.consume(); return; }
            if (alone && mode == Mode.CODE && tools.pressed(e)) { e.consume(); return; }
            if (e.isShortcutDown() && !e.isAltDown()) {
                switch (e.getCode()) {
                    case COMMA -> openSettings();
                    case F, R, H -> { if (mode != Mode.CODE || e.isShiftDown() || root.getChildren().size() > 1) return; files.find(e.getCode() != KeyCode.F); }
                    case PLUS, EQUALS, ADD -> { if (mode != Mode.CODE) return; sizeCode(settings.codeSize() + 1); }
                    case MINUS, SUBTRACT -> { if (mode != Mode.CODE) return; sizeCode(settings.codeSize() - 1); }
                    case DIGIT0, NUMPAD0 -> { if (mode != Mode.CODE) return; sizeCode(Settings.USUAL_SIZE); }
                    default -> { return; }
                }
                e.consume();
                return;
            }
            if (mode == Mode.CODE && e.getCode() == KeyCode.F3 && root.getChildren().size() == 1) { files.findNext(e.isShiftDown() ? -1 : 1); e.consume(); return; }
            if (mode == Mode.DRIVE && alone && !e.isAltDown() && !pad.uses(e.getCode()) && !(scene.getFocusOwner() instanceof TextInputControl)) {
                if (e.getCode() == KeyCode.N) { enterNectar(); e.consume(); return; }
                if (e.getCode() == KeyCode.P) { timeline.togglePause(); e.consume(); return; }
            }
            if (mode != Mode.DRIVE || !pad.uses(e.getCode()) || root.getChildren().size() > 1 || scene.getFocusOwner() instanceof TextInputControl) return;
            pad.press(e.getCode());
            e.consume();
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> pad.release(e.getCode()));
    }

    /* ---- The hardware list: beside the code, folded away, or in its own window ---- */

    void placeList(Settings.Hardware next) {
        settings.setHardware(next);
        drawList();
    }

    private void drawList() {
        // Without a window to belong to yet, as in the speed test, it stays beside the code.
        Settings.Hardware place = settings.hardware() == Settings.Hardware.WINDOW && stage == null ? Settings.Hardware.OPEN : settings.hardware();
        boolean out = hasList() && place == Settings.Hardware.WINDOW;
        if (!out && listStage != null) { Stage closing = listStage; listStage = null; ((Pane) closing.getScene().getRoot()).getChildren().clear(); closing.hide(); }
        motors.setPlace(place);
        if (mode != Mode.HOME) layOut();
        if (out) openListWindow();
    }
    private boolean hasList() { return mode == Mode.CODE || mode == Mode.DRIVE || mode == Mode.ROBOT; }
    private boolean isListHere() { return hasList() && listStage == null && (settings.hardware() == Settings.Hardware.OPEN || settings.hardware() == Settings.Hardware.WINDOW && stage == null || mode == Mode.ROBOT && settings.hardware() != Settings.Hardware.WINDOW); }

    /* ---- Where everything is ---- */

    /** Panels with borders that can be dragged. Each keeps where its borders were put. */
    private SplitPane split(String name, Orientation way, double[] usual, Node... parts) {
        SplitPane pane = new SplitPane(parts);
        pane.setOrientation(way);
        pane.setMinSize(0, 0);
        double[] at = borders.getOrDefault(name, usual);
        pane.setDividerPositions(at);
        for (int i = 0; i < parts.length; i++) if (i != 1 || parts.length == 2 && usual[0] > 0.5) SplitPane.setResizableWithParent(parts[i], i == 0 && usual[0] > 0.5);
        splits.put(name, pane);
        return pane;
    }

    /** Puts the panels of this workspace in the window. */
    private void layOut() {
        if (mode == null || mode == Mode.HOME) return;
        splits.forEach((name, pane) -> { if (pane.getWidth() > 0) borders.put(name, pane.getDividerPositions()); pane.getItems().clear(); });
        splits.clear();
        work.setLeft(null);
        work.setRight(null);
        work.setBottom(null);
        work.setTop(null);
        work.setCenter(null);
        drawStrip();
        switch (mode) {
            case CODE -> {
                work.setLeft(strip);
                Node middle = codeTools.isOpen() ? split("code-tools", Orientation.VERTICAL, new double[] {0.74}, files, codeTools) : under(files, codeTools);
                VBox right = new VBox(field);
                VBox.setVgrow(field, Priority.ALWAYS);
                right.setMinWidth(160);
                Node left = treeOpen && isListHere() ? split("code-left", Orientation.VERTICAL, new double[] {0.38}, tree, side) : treeOpen ? tree : isListHere() ? side : null;
                work.setCenter(left == null ? split("code-2", Orientation.HORIZONTAL, new double[] {0.74}, middle, right) : split("code", Orientation.HORIZONTAL, new double[] {0.18, 0.76}, left, middle, right));
            }
            case ROBOT -> { work.setLeft(strip); work.setCenter(isListHere() ? split("robot", Orientation.HORIZONTAL, new double[] {0.19, 0.74}, side, field, robot) : split("robot-2", Orientation.HORIZONTAL, new double[] {0.72}, field, robot)); }
            case DRIVE -> {
                work.setLeft(strip);
                StackPane.setAlignment(match, Pos.TOP_CENTER);
                StackPane.setMargin(match, new Insets(10, 0, 0, 0));
                if (fieldStage == null) drive.getChildren().setAll(field, camera, match); else drive.getChildren().setAll(Ui.label("The field is in its own window.", "dim"));
                VBox.setVgrow(drive, Priority.ALWAYS);
                VBox top = new VBox(fieldBar, drive, timeline);
                top.setMinHeight(0);
                Node middle = driveTools.isOpen() ? split("drive-tools", Orientation.VERTICAL, new double[] {0.68}, top, driveTools) : under(top, driveTools);
                work.setCenter(isListHere() ? split("drive", Orientation.HORIZONTAL, new double[] {0.19}, side, middle) : middle);
                work.setRight(station);
                work.setBottom(bar);
            }
            case RUNS -> work.setCenter(runs);
            case LOGS -> work.setCenter(logs.with(field));
            default -> { }
        }
        // One debugger, for whichever workspace is open
        ToolTabs its = mode == Mode.DRIVE ? driveTools : codeTools;
        its.add("Debugger", debug);
    }
    private static Node under(Node main, Node below) { BorderPane all = new BorderPane(main); all.setBottom(below); all.setMinSize(0, 0); return all; }

    private void drawStrip() {
        strip.getChildren().clear();
        if (mode == Mode.CODE) {
            Button files = Ui.tool(Ui.FILES, "Files", null, () -> showTree(false)), structure = Ui.tool(Ui.STRUCTURE, "Structure", null, () -> showTree(true));
            Ui.choose(files, treeOpen && !tree.isStructure());
            Ui.choose(structure, treeOpen && tree.isStructure());
            strip.getChildren().addAll(files, structure);
        }
        boolean here = settings.hardware() != Settings.Hardware.CLOSED;
        Button list = Ui.tool(Ui.CHIP, here ? "Hide the hardware list" : "Show the hardware list", null, () -> placeList(here ? Settings.Hardware.CLOSED : Settings.Hardware.OPEN));
        Ui.choose(list, here);
        strip.getChildren().add(list);
        if (mode != Mode.CODE) return;
        strip.getChildren().addAll(Ui.gap(), Ui.tool(Ui.SEARCH, "Find in all files", "Ctrl + Shift + F", () -> { codeTools.show("Find"); usages.ask(""); }), Ui.tool(Ui.BUG, "Debugger", null, () -> codeTools.show("Debugger")));
    }
    private void showTree(boolean structure) {
        if (treeOpen && tree.isStructure() == structure) treeOpen = false; else { treeOpen = true; tree.setStructure(structure); }
        layOut();
    }

    /* ---- The field: which one, whose side, and its own window ---- */

    private void setPlace(Place next) {
        driver.setPlace(next);
        field.setLook(look, new RobotModel(look, driver.setup()), next.field());
        field.clearTrail();
        keepPlace();
        drawFieldBar();
        drawStatus();
    }
    private void keepPlace() { try { if (project != null && !project.place().equals(driver.place())) projects.setPlace(project, driver.place()); } catch (IOException e) { /* the field is as it was next time */ } }

    private void drawFieldBar() {
        if (mode != Mode.DRIVE) return;
        Place place = driver.place();
        fieldBar.getChildren().setAll(Ui.combo("Field", List.of(Field.values()), place.field(), f -> f.label, f -> { if (f != place.field()) setPlace(driver.place().on(f)); }));
        if (place.field() == Field.BIOBUZZ) fieldBar.getChildren().addAll(
                Ui.segments(List.of(Alliance.values()), a -> a == Alliance.RED ? "Red" : "Blue", place.alliance(), a -> setPlace(driver.place().side(a))),
                Ui.combo("Where the robot starts", List.of(Staging.Start.values()), place.start(), s -> s.label, s -> { if (s != place.start()) setPlace(driver.place().from(s)); }),
                Ui.segments(List.of(true, false), on -> on ? "MATCH" : "Practice", place.match(), on -> setPlace(driver.place().match(on))));
        for (Node n : List.copyOf(fieldBar.getChildren())) { if (n instanceof javafx.scene.control.ComboBox<?> box) box.setMinWidth(box.getValue() == Field.BIOBUZZ ? 104 : box.getValue() instanceof Field ? 92 : 80); n.setDisable(driver.isBusy()); n.setFocusTraversable(false); }
        Button out = Ui.tool(fieldStage == null ? Ui.SCREEN : Ui.PANEL, fieldStage == null ? "Show the field in its own window" : "Put the field back", null, this::moveField);
        fieldBar.getChildren().addAll(Ui.button("Reset field", this::resetField, "small-button"), Ui.gap(), Ui.segments(List.of(FieldView.Camera.values()), c -> c.label, field.camera(), c -> { field.setCamera(c); drawFieldBar(); }), out);
    }
    private void resetField() {
        Place now = driver.place();
        if (now.at() != null) driver.setPlace(now.at(null)); else driver.resetField();
        keepPlace();
        field.clearTrail();
    }
    private void enterNectar() { if (driver.field().match() != null && !driver.enterNectar()) say("No NECTAR may be entered now."); }

    /** The field on a second screen, and back. Driving works from there too. */
    private void moveField() {
        if (fieldStage != null) { Stage closing = fieldStage; fieldStage = null; ((Pane) closing.getScene().getRoot()).getChildren().clear(); closing.hide(); layOut(); drawFieldBar(); return; }
        StackPane all = new StackPane();
        all.getStyleClass().add("window");
        if (look == Look.LIGHT) all.getStyleClass().add("light");
        Scene scene = new Scene(all, 1100, 760);
        scene.getStylesheets().setAll(stage.getScene().getStylesheets());
        scene.setFill(look.ground);
        listenForKeys(scene);
        fieldStage = new Stage();
        fieldStage.setTitle("Field - Rookie Route Sandbox");
        fieldStage.getIcons().setAll(stage.getIcons());
        fieldStage.setScene(scene);
        fieldStage.setFullScreenExitHint("");
        scene.addEventHandler(KeyEvent.KEY_PRESSED, e -> { if (e.getCode() == KeyCode.F11 && fieldStage != null) fieldStage.setFullScreen(!fieldStage.isFullScreen()); });
        var screens = javafx.stage.Screen.getScreens();
        if (screens.size() > 1) for (var screen : screens) if (!screen.getBounds().contains(stage.getX() + stage.getWidth() / 2, stage.getY() + stage.getHeight() / 2)) { fieldStage.setX(screen.getVisualBounds().getMinX() + 40); fieldStage.setY(screen.getVisualBounds().getMinY() + 40); fieldStage.setMaximized(true); break; }
        fieldStage.setOnCloseRequest(e -> { e.consume(); moveField(); });
        fieldStage.focusedProperty().addListener((o, was, is) -> { if (!is) pad.releaseAll(); });
        layOut();
        all.getChildren().setAll(field, match);
        fieldStage.show();
        drawFieldBar();
    }

    /* ---- Debugging and looking back ---- */

    private void sendBreakpoints() { driver.setBreakpoints(files.breakpoints(), debug.stopsOnCrash()); debug.draw(); }
    private void programStopped() {
        pad.releaseAll();
        if (mode != Mode.CODE) open(Mode.CODE);
        codeTools.show("Debugger");
        debug.draw();
    }
    private void saveLog() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save this run");
        chooser.setInitialFileName((driver.selected() == null ? "run" : driver.selected().name().replaceAll("[^\\w -]", "")) + ".wpilog");
        chooser.getExtensionFilters().setAll(new FileChooser.ExtensionFilter("WPILib log, for AdvantageScope", "*.wpilog"), new FileChooser.ExtensionFilter("Table", "*.csv"));
        java.io.File to = chooser.showSaveDialog(stage);
        if (to == null) return;
        try { driver.past().save(to.toPath()); say("Saved as " + to.getName()); } catch (IOException e) { say("The run could not be saved. " + e.getMessage()); }
    }

    /** A short message in the status bar, for a few seconds. */
    void say(String text) {
        said.setText(text);
        javafx.animation.PauseTransition wait = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(8));
        wait.setOnFinished(e -> { if (said.getText().equals(text)) said.setText(""); });
        wait.play();
    }
    private void drawStatus() {
        int wrong = checked == null || checked.ok() ? 0 : checked.problems().size();
        problemCount.setText(checked == null ? "Checking" : wrong == 0 ? "No problems" : wrong + (wrong == 1 ? " problem" : " problems"));
        problemCount.getStyleClass().remove("wrong");
        if (wrong > 0) problemCount.getStyleClass().add("wrong");
        about.setText(driver.setup().kind().label + "   " + driver.place().field().label);
    }

    private final class RunsWindow implements RunsView.Window {
        @Override public StackPane root() { return root; }
        @Override public Driver driver() { return driver; }
        @Override public CodeFiles files() { return files; }
        @Override public Look look() { return look; }
        @Override public String note(String key) { return project == null ? "" : project.note(key); }
        @Override public void setNote(String key, String text) { try { if (project != null) projects.setNote(project, key, text); } catch (IOException e) { say("Can't save. Is the project's folder still there?"); } }
        @Override public void beforeRunning(Runnable run) { stationWindow.beforeRunning(run); }
        @Override public void whenReady(Consumer<Compiler.Result> then) { check(then); }
        @Override public void openLine(String file, int line) { stationWindow.openLine(file, line); }
        @Override public void watch(Compiler.OpModeInfo opMode, long seed, double seconds, Map<String, String> values) { open(Mode.DRIVE); field.clearTrail(); driver.select(opMode); driver.replay(seed, rookieroute.sim.Variation.Amount.USUAL, seconds, values); }
    }

    private void openListWindow() {
        if (listStage != null) return;
        StackPane all = new StackPane(side);
        all.getStyleClass().addAll("window", "list-window");
        if (look == Look.LIGHT) all.getStyleClass().add("light");
        Scene scene = new Scene(all, 320, 600);
        scene.getStylesheets().setAll(stage.getScene().getStylesheets());
        scene.setFill(look.ground);
        listenForKeys(scene);
        listStage = new Stage();
        listStage.initOwner(stage); // stays in front, and closes with the app
        listStage.setTitle("Hardware - Rookie Route Sandbox");
        listStage.getIcons().setAll(stage.getIcons());
        listStage.setMinWidth(280);
        listStage.setMinHeight(240);
        listStage.setScene(scene);
        listStage.setX(stage.getX() + 24);
        listStage.setY(stage.getY() + 90);
        listStage.setOnCloseRequest(e -> { e.consume(); placeList(Settings.Hardware.OPEN); }); // closing it puts the list back
        listStage.focusedProperty().addListener((o, was, is) -> { if (!is) pad.releaseAll(); });
        listStage.show();
    }

    private final class ListWindow implements MotorList.Window {
        @Override public void point(String device) { pointed = device; }
        @Override public boolean codeUses(String hardwareName) { return files.usesName(hardwareName); }
        @Override public void findInCode(String hardwareName) { open(Mode.CODE); files.goToName(hardwareName); stage.toFront(); }
        @Override public void copy(String text) { ClipboardContent content = new ClipboardContent(); content.putString(text); Clipboard.getSystemClipboard().setContent(content); }
        @Override public void place(Settings.Hardware next) { placeList(next); }
        @Override public void addSensor() { SandboxWindow.this.addSensor(); }
    }

    private void addSensor() {
        if (driver.isBusy()) return;
        if (listStage != null) stage.toFront();
        SensorPicker.show(root, driver.setup(), (type, place) -> names.change(driver.setup().add(type, place)));
    }

    /* ---- Projects ---- */

    void openProject(Projects.Project next) {
        try { files.open(projects, next); projects.markOpened(next); }
        catch (IOException e) { home.refresh(); return; }
        project = next;
        use(next.setup(), next.place());
        sendBreakpoints();
        tuning.forget();
        runs.reset();
        tree.draw();
        saved.setText("");
        field.setCamera(settings.camera());
        open(Mode.CODE);
        send(false);
    }

    private void use(RobotSetup setup, Place place) {
        driver.open(setup, place);
        motors.setSetup(setup);
        names.forget();
        station.reset();
        field.setLook(look, new RobotModel(look, setup), place.field());
        camera.setSetup(setup);
        field.clearTrail();
    }

    /** For the speed test: another robot and its programs, without a project. */
    void openStarter(StarterCode.Start start) { openProgram(start.setup(), start.files(), start.first()); }
    void openProgram(RobotSetup setup, Map<String, String> code, String first) {
        use(setup, Place.of(setup.kind()));
        files.load(code, first);
        send(false);
    }

    /** Saves everything about the open project. */
    private void leaveProject() {
        if (project == null) return;
        waiting.clear();
        try { if (driver.hasRun()) projects.remember(project, driver.field(), field.trail()); } catch (IOException e) { /* only the picture is lost */ }
        files.keep(History.Why.LEFT);
        project = null;
        files.close();
        pointed = null;
    }

    private void codeChanged() {
        if (saveCode()) files.keepNowAndThen();
        check(result -> { if (result.ok()) files.matchNames(); });
        if (tree.isStructure()) tree.draw();
    }

    /** False if the code could not be saved. */
    private boolean saveCode() {
        if (project == null) return true;
        boolean ok = files.save();
        saved.setText(ok ? "Saved" : "Can't save. Is the project's folder still there?");
        saved.getStyleClass().remove("problem-text");
        if (!ok) saved.getStyleClass().add("problem-text");
        return ok;
    }

    /** Saves, then does this. If saving fails, asks first, so work is never lost without a word. */
    private void saveThen(Runnable leave) {
        if (saveCode()) { leave.run(); return; }
        Popup popup = new Popup(root);
        Button copy = Ui.button("Copy my code", () -> { ClipboardContent text = new ClipboardContent(); text.putString(files.unsaved()); Clipboard.getSystemClipboard().setContent(text); }, "primary");
        HBox buttons = new HBox(12, copy, Ui.button("Leave without saving", () -> { popup.close(); files.close(); leave.run(); }, "glass"), Ui.button("Stay", popup::close, "glass"));
        popup.show(copy, Ui.label("Your code could not be saved", "title"), Ui.label("The project's folder may have been moved or deleted, or the disk is full.", "soft"), buttons);
    }

    /* ---- Compiling ---- */

    /** Compiles the project, unless that was just done, and shows its mistakes. */
    private void check(Consumer<Compiler.Result> then) {
        Map<String, String> now = files.toCompile();
        if (now.equals(checkedFiles)) { then.accept(checked); return; }
        waiting.add(then);
        if (now.equals(checkingFiles)) return;
        checkingFiles = now;
        compiling.execute(() -> {
            if (!now.equals(checkingFiles)) return; // it has changed again
            if (compiler == null) compiler = new Compiler();
            Compiler.Result result = compiler.compile(now);
            Platform.runLater(() -> {
                if (!now.equals(checkingFiles)) return;
                checkingFiles = null;
                checkedFiles = now;
                checked = result;
                if (now.equals(files.toCompile())) files.showProblems(result.problems());
                drawProblems();
                List<Consumer<Compiler.Result>> next = List.copyOf(waiting);
                waiting.clear();
                next.forEach(then1 -> then1.accept(result));
            });
        });
    }

    /** Does this with the compiler, on its own thread, and then the rest on the window's. */
    private <T> void withCompiler(java.util.function.Function<Compiler, T> work, Consumer<T> then) {
        compiling.execute(() -> {
            if (compiler == null) compiler = new Compiler();
            T made;
            try { made = work.apply(compiler); } catch (RuntimeException broken) { return; } // half-written code can be anything
            Platform.runLater(() -> then.accept(made));
        });
    }

    /** Puts the program on the robot. */
    private void send(boolean openStation) {
        if (!files.toCompile().equals(checkedFiles)) driver.waitForProgram();
        check(result -> {
            Compiler.Problem wrong = !result.ok() ? result.problems().get(0) : result.opModes().isEmpty() ? new Compiler.Problem("", 0, 0, 0, "No OpMode found. Put @TeleOp above your class") : null;
            if (wrong == null && (openStation || driver.program() != result)) { driver.load(result); tuning.forget(); }
            if (openStation && wrong == null) { files.matchNames(); files.keep(History.Why.SENT); }
            station.setProblem(wrong);
            if (openStation && wrong == null) open(Mode.DRIVE);
            else if (openStation) {
                sounds.play(Sounds.Sound.MISTAKE);
                if (!result.ok()) files.goTo(wrong.file(), wrong.line());
            }
            drawProblems();
        });
    }

    /** What the Driver Station asks for. */
    private final class StationWindow implements StationPanel.Window {
        @Override public void openLine(String file, int line) { open(Mode.CODE); files.goTo(file, line); }
        @Override public boolean codeUses(String hardwareName) { return files.usesName(hardwareName); }
        @Override public void changeInCode(String hardwareName, String next) { files.replaceName(hardwareName, next); motors.namesChanged(); station.namesChanged(); send(false); }
        @Override public void addSensor() { SandboxWindow.this.addSensor(); }
        @Override public void renamed(RobotSetup setup) {
            boolean built = !setup.sensors().equals(driver.setup().sensors()) || !setup.build().equals(driver.setup().build());
            driver.rename(setup);
            if (built) { pointed = null; field.setLook(look, new RobotModel(look, setup)); camera.setSetup(setup); runs.reset(); }
            motors.setSetup(setup);
            station.namesChanged();
            try { if (project != null) projects.setSetup(project, setup); } catch (IOException e) { saved.setText("Can't save. Is the project's folder still there?"); }
        }
        @Override public void point(String device) { pointed = device; }
        @Override public String code(String file) { return files.text(file); }
        @Override public void beforeRunning(Runnable init) {
            if (project == null || projects.isTrusted(project)) init.run();
            else askToRun(init);
        }
    }

    /** Code from someone else is a program like any other, so nothing of it runs before the student says yes. */
    private void askToRun(Runnable init) {
        Projects.Project asked = project;
        Popup popup = new Popup(root);
        Button no = Ui.button("Don't run it", popup::close, "glass");
        Label about = Ui.label("This project wasn't made in this app on this computer. Its code can open, change and delete your files, like any program you download. Run it only if you trust the person who gave it to you.", "soft");
        about.setMaxWidth(500);
        HBox buttons = new HBox(12, Ui.button("Run it", () -> { popup.close(); projects.trust(asked); init.run(); }, "primary"), no);
        popup.show(no, Ui.label("Do you trust this code?", "title"), about, Ui.label("You can read it first on the Code tab. If you run it, you won't be asked again.", "soft"), buttons);
    }

    /* ---- Drawing the window ---- */

    void open(Mode next) {
        if (mode == next) return;
        if (next == Mode.HOME && project != null) { saveThen(() -> { leaveProject(); open(Mode.HOME); }); return; }
        mode = next;
        if (next != Mode.CODE && next != Mode.DRIVE) driver.stop(); // a running program can be read and debugged
        pad.releaseAll();
        pointed = null;
        if (next != Mode.DRIVE && fieldStage != null) moveField();
        motors.setDriving(next == Mode.DRIVE);
        root.getStyleClass().removeIf(c -> c.startsWith("in-"));
        root.getStyleClass().add("in-" + next.name().toLowerCase(java.util.Locale.ROOT));
        drawBrand();
        drawList();
        frame.setCenter(next == Mode.HOME ? home : work);
        frame.setBottom(next == Mode.HOME ? legal() : status);
        Ui.show(tabs, next != Mode.HOME);
        Ui.show(send, next != Mode.HOME);
        drawRunBar();
        if (next == Mode.HOME) { driver.open(driver.setup(), driver.place()); home.refresh(); return; }
        if (next == Mode.DRIVE) send(false);
        if (next == Mode.ROBOT) field.closeUp(); else field.stepBack();
        if (next == Mode.RUNS) runs.open();
        drawTabs();
        drawBar();
        drawFieldBar();
        drawProblems();
        if (next == Mode.DRIVE) Platform.runLater(field::requestFocus);
    }
    private static Node legal() {
        Label text = Ui.label("FIRST\u00ae, FIRST\u00ae Robotics Competition, and FIRST\u00ae Tech Challenge, are registered trademarks of FIRST\u00ae (www.firstinspires.org) which is not overseeing, involved with, or responsible for this activity, product, or service.", "dim", "legal");
        text.setMaxWidth(Double.MAX_VALUE);
        return text;
    }
    /** While a program runs and the code is open: pause and stop, so nobody has to change workspaces for it. */
    private void drawRunBar() {
        runBar.getChildren().clear();
        if (mode != Mode.CODE || !driver.isBusy()) return;
        runBar.getChildren().addAll(Ui.tool(driver.isPaused() ? Ui.RUN : Ui.PAUSE, driver.isPaused() ? "Go on" : "Pause", null, () -> timeline.togglePause()), Ui.tool(Ui.SQUARE_LINE, "Stop", null, driver::stop, "stop-tool"));
    }

    private static Pane logo() {
        Pane logo = new Pane();
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) {
            boolean lit = (x == 0 && y > 0) || (x == 1 && y < 2), next = x == 2 && y == 0;
            Circle dot = new Circle(4 + x * 7.5, 4 + y * 7.5, lit || next ? 2.5 : 1.6);
            dot.getStyleClass().add(lit ? "logo-lit" : next ? "logo-next" : "logo-dot");
            logo.getChildren().add(dot);
        }
        logo.setMinSize(24, 24);
        logo.setMaxSize(24, 24);
        return logo;
    }

    /** The app's name on the home screen. In a project, the way back and the project's name. */
    private void drawBrand() {
        if (mode == Mode.HOME || project == null) brand.getChildren().setAll(logo(), Ui.label("Rookie Route", "brand"), Ui.label("Sandbox", "brand", "dim"));
        else {
            Button back = Ui.button("Projects", () -> open(Mode.HOME), "back");
            back.setGraphic(logo());
            back.setGraphicTextGap(10);
            Label name = Ui.label(project.name(), "brand");
            name.setWrapText(false);
            brand.getChildren().setAll(back, Ui.label("/", "brand", "slash"), name, saved);
        }
        if (stage != null) stage.setTitle((project == null ? "" : project.name() + " - ") + "Rookie Route Sandbox");
    }

    private Node header() {
        brand.setAlignment(Pos.CENTER_LEFT);
        tabs.getStyleClass().add("tabs");
        tabs.setMaxSize(HBox.USE_PREF_SIZE, HBox.USE_PREF_SIZE);
        HBox end = new HBox(8, runBar, send, Ui.tool(Ui.SLIDERS, "Settings", "Ctrl + ,", this::openSettings));
        end.setAlignment(Pos.CENTER_RIGHT);
        // Laid over each other, so the tabs stay in the middle whatever is beside them.
        StackPane header = new StackPane(brand, end, tabs);
        end.setPickOnBounds(false);
        brand.setPickOnBounds(false);
        header.getStyleClass().add("header");
        return header;
    }

    private void drawTabs() {
        tabs.getChildren().clear();
        for (Mode each : Mode.values()) if (each != Mode.HOME) tabs.getChildren().add(tab(each.label, mode == each, () -> open(each)));
    }

    private static Button tab(String text, boolean on, Runnable action) {
        Button tab = Ui.button(text, action, "tab");
        if (on) tab.getStyleClass().add("chosen");
        return tab;
    }

    /** The file whose comments say what the keys do: the chosen TeleOp, or the one that comes after the chosen Autonomous. */
    private String controls() {
        Compiler.OpModeInfo opMode = driver.selected();
        if (opMode != null && opMode.kind() == Compiler.Kind.AUTONOMOUS) opMode = driver.opModes().stream().filter(m -> m.name().equals(driver.selected().next())).findFirst().orElse(null);
        return opMode == null ? "" : files.text(opMode.file());
    }

    private void drawBar() {
        if (mode != Mode.DRIVE) return;
        FlowPane hints = new FlowPane(18, 5);
        hints.setAlignment(Pos.CENTER_LEFT);
        String code = files.all();
        barControls = controls();
        secondUsed = code.contains("gamepad2");
        for (Pad.Hint hint : Pad.HINTS) {
            if (!Pad.isUsed(hint, code)) continue;
            HBox one = new HBox(3);
            one.setAlignment(Pos.CENTER_LEFT);
            for (String key : pad.keys(hint, code)) one.getChildren().add(Ui.label(key, "key"));
            String action = Pad.action(hint, barControls);
            Label name = Ui.label(hint.text(), action == null ? "soft" : "dim", "key-text");
            name.setMinWidth(Label.USE_PREF_SIZE);
            if (action != null) {
                Label text = Ui.label(action, "key-text", "key-action");
                text.setMinWidth(Label.USE_PREF_SIZE);
                one.getChildren().add(text);
                name.visibleProperty().bind(bar.widthProperty().greaterThan(NAMES_FIT)); // what a key does matters more than what it is called
                name.managedProperty().bind(name.visibleProperty());
            }
            one.getChildren().add(name);
            hints.getChildren().add(one);
        }
        HBox.setHgrow(hints, Priority.ALWAYS);
        bar.getChildren().setAll(hints);
    }

    private void drawProblems() {
        List<Node> rows = new ArrayList<>();
        if (checked == null) rows.add(Ui.label("Checking your code for the first time.", "soft"));
        else if (checked.ok() && checked.opModes().isEmpty()) rows.add(Ui.label("No OpMode found. Put @TeleOp above your class.", "soft"));
        else if (checked.ok()) rows.add(Ui.label("None. Your code is ready to run.", "soft"));
        else for (Compiler.Problem p : checked.problems()) {
            Button row = Ui.button((checkedFiles.size() > 1 ? p.file() + ", line " : "Line ") + p.line() + ": " + p.message().lines().findFirst().orElse(""), () -> files.goTo(p.file(), p.line()), "problem");
            row.setMinSize(0, Button.USE_PREF_SIZE); // so a long message goes on to the next line
            rows.add(row);
        }
        VBox list = new VBox(4);
        list.getChildren().setAll(rows);
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        problems.getChildren().setAll(scroll);
        int wrong = checked == null || checked.ok() ? 0 : checked.problems().size();
        codeTools.note("Problems", wrong == 0 ? "" : String.valueOf(wrong));
        drawStatus();
    }

    void setLook(Look next) {
        look = next;
        root.getStyleClass().remove("light");
        if (look == Look.LIGHT) root.getStyleClass().add("light");
        if (root.getScene() != null) root.getScene().setFill(look.ground);
        field.setLook(look, new RobotModel(look, driver.setup()));
        drawLooks();
        if (fieldStage != null) { fieldStage.getScene().getRoot().getStyleClass().remove("light"); if (look == Look.LIGHT) fieldStage.getScene().getRoot().getStyleClass().add("light"); fieldStage.getScene().setFill(look.ground); }
        if (home != null) home.setLook(look);
        if (listStage != null) {
            Scene list = listStage.getScene();
            list.getRoot().getStyleClass().remove("light");
            if (look == Look.LIGHT) list.getRoot().getStyleClass().add("light");
            list.setFill(look.ground);
        }
    }

    private void drawLooks() { graph.setLook(look); timeline.setLook(look); runs.setLook(look); logs.setLook(look); }

    Look look() { return look; }
    Mode mode() { return mode; }
}
