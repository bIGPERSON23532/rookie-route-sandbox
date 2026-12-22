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
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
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
import javafx.stage.Stage;
import rookieroute.sim.Compiler;
import rookieroute.sim.GoalState;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;

/** The whole window: Home with your projects, Code, where you write a program, and Drive, where you run it. */
final class SandboxWindow {
    enum Mode { HOME, CODE, DRIVE }

    final StackPane root = new StackPane();
    final FieldView field;
    final Driver driver = new Driver();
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
    private final StationWindow stationWindow = new StationWindow();
    private final Names names = new Names(driver, stationWindow);
    final MotorList motors = new MotorList(names, new ListWindow());
    /** With many motors the list is taller than a small window. */
    private final ScrollPane side = new ScrollPane(motors);
    /** What is left of the list when it is folded away. */
    private final VBox rail = new VBox();
    /** The list's own window, while it has one. */
    private Stage listStage;
    private final BorderPane work = new BorderPane();
    /** What the keys below the field were last drawn for. */
    private String barControls = "";
    private static final double NAMES_FIT = 1000;
    private final BorderPane frame = new BorderPane();
    private final HBox bar = new HBox(12), tabs = new HBox();
    private final VBox problems = new VBox(6);
    private final ExecutorService compiling = Executors.newSingleThreadExecutor(work -> { Thread t = new Thread(work, "compiler"); t.setDaemon(true); return t; });
    private Compiler compiler;
    private Look look;
    /** What the sounds were about last. */
    private Driver.State heard = Driver.State.STOPPED;
    private GoalState heardGoal;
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
        station = new StationPanel(driver, stationWindow, names);
        motors.setSetup(driver.setup());
        driver.onChange(() -> { hearState(); station.draw(); if (mode == Mode.DRIVE && !controls().equals(barControls)) drawBar(); });
        field.onCameraMoved(this::drawBar);
        side.getStyleClass().add("side-scroll");
        Button unfold = Ui.button(null, () -> placeList(Settings.Hardware.OPEN), "tool");
        unfold.setGraphic(Ui.icon(Ui.PANEL, "tool-icon", 0.75));
        unfold.setAccessibleText("Show the hardware list");
        unfold.setTooltip(new Tooltip("Show the hardware list"));
        rail.getChildren().add(unfold);
        rail.getStyleClass().add("rail");
        side.setFitToWidth(true);
        side.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.getStyleClass().add("window");
        bar.getStyleClass().add("bottom-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        problems.getStyleClass().add("problems");
        frame.setTop(header());
        work.setBottom(bar);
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
        check(result -> {}); // warms up the compiler while the student picks a project
    }

    void close() {
        leaveProject();
        if (timer != null) timer.stop();
        if (listStage != null) listStage.hide();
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
        hearGoal();
        field.model().point(pointed);
        field.show(driver.field(), ms / 1000);
        motors.update(driver);
        if (mode == Mode.DRIVE) { station.showPads(first, real == null ? null : real.name(), second, realSecond == null ? null : realSecond.name(), secondUsed); station.update(); }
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
        boolean out = mode != Mode.HOME && place == Settings.Hardware.WINDOW;
        frame.setLeft(null);
        if (!out && listStage != null) { Stage closing = listStage; listStage = null; ((Pane) closing.getScene().getRoot()).getChildren().clear(); closing.hide(); }
        motors.setPlace(place);
        if (mode == Mode.HOME) return;
        if (out) openListWindow(); else frame.setLeft(place == Settings.Hardware.CLOSED ? rail : side);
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
        use(next.setup());
        saved.setText("");
        field.setCamera(settings.camera());
        open(Mode.CODE);
        send(false);
    }

    private void use(RobotSetup setup) {
        driver.open(setup);
        motors.setSetup(setup);
        names.forget();
        station.reset();
        field.setLook(look, new RobotModel(look, setup));
        field.clearTrail();
    }

    /** For the speed test: another robot and its programs, without a project. */
    void openStarter(StarterCode.Start start) {
        use(RobotSetup.of(start.robot()));
        files.load(start.files(), start.first());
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

    /** Puts the program on the robot. */
    private void send(boolean openStation) {
        if (!files.toCompile().equals(checkedFiles)) driver.waitForProgram();
        check(result -> {
            Compiler.Problem wrong = !result.ok() ? result.problems().get(0) : result.opModes().isEmpty() ? new Compiler.Problem("", 0, 0, 0, "No OpMode found. Put @TeleOp above your class") : null;
            if (wrong == null) driver.load(result);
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
            boolean built = !setup.sensors().equals(driver.setup().sensors());
            driver.rename(setup);
            if (built) { pointed = null; field.setLook(look, new RobotModel(look, setup)); }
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
        driver.stop();
        pad.releaseAll();
        pointed = null;
        motors.setDriving(next == Mode.DRIVE);
        drawBrand();
        drawList();
        frame.setCenter(next == Mode.HOME ? home : work);
        Ui.show(tabs, next != Mode.HOME);
        if (next == Mode.HOME) { driver.open(driver.setup()); home.refresh(); return; }
        if (next == Mode.DRIVE) {
            work.setRight(station);
            work.setCenter(field);
            send(false);
        } else {
            VBox right = new VBox(field, problems);
            VBox.setVgrow(field, Priority.ALWAYS);
            right.getStyleClass().add("code-side");
            work.setCenter(files);
            work.setRight(right);
        }
        drawTabs();
        drawBar();
        drawProblems();
        if (next == Mode.DRIVE) Platform.runLater(field::requestFocus);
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
        Button open = Ui.button("Settings", this::openSettings, "glass", "settings-button");
        open.setGraphic(Ui.icon(Ui.SLIDERS, "line-icon", 0.8));
        HBox end = new HBox(open);
        end.setAlignment(Pos.CENTER_RIGHT);
        // Laid over each other, so the tabs stay in the middle whatever is beside them.
        StackPane header = new StackPane(brand, end, tabs);
        end.setPickOnBounds(false);
        brand.setPickOnBounds(false);
        header.getStyleClass().add("header");
        return header;
    }

    private void drawTabs() {
        tabs.getChildren().setAll(tab("Code", mode == Mode.CODE, () -> open(Mode.CODE)), tab("Drive", mode == Mode.DRIVE, () -> open(Mode.DRIVE)));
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
        if (mode == Mode.CODE) {
            bar.getChildren().setAll(Ui.button("Send to robot", () -> send(true), "primary"), Ui.label("Then press INIT on the Driver Station", "soft"));
            return;
        }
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
        HBox cameras = new HBox();
        cameras.getStyleClass().add("tabs");
        cameras.setMinWidth(HBox.USE_PREF_SIZE);
        cameras.setMaxHeight(HBox.USE_PREF_SIZE);
        for (FieldView.Camera camera : FieldView.Camera.values()) cameras.getChildren().add(tab(camera.label, camera == field.camera(), () -> { field.setCamera(camera); drawBar(); }));
        bar.getChildren().setAll(hints, Ui.button("Reset field", () -> { driver.resetField(); field.clearTrail(); }, "glass"), cameras);
    }

    private void drawProblems() {
        List<Node> rows = new ArrayList<>();
        rows.add(Ui.label("Problems", "heading"));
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
    }

    void setLook(Look next) {
        look = next;
        root.getStyleClass().remove("light");
        if (look == Look.LIGHT) root.getStyleClass().add("light");
        if (root.getScene() != null) root.getScene().setFill(look.ground);
        field.setLook(look, new RobotModel(look, driver.setup()));
        if (home != null) home.setLook(look);
        if (listStage != null) {
            Scene list = listStage.getScene();
            list.getRoot().getStyleClass().remove("light");
            if (look == Look.LIGHT) list.getRoot().getStyleClass().add("light");
            list.setFill(look.ground);
        }
    }

    Look look() { return look; }
    Mode mode() { return mode; }
}
