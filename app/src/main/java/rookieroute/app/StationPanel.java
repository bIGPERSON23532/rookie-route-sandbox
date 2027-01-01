package rookieroute.app;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import rookieroute.sim.Compiler;
import rookieroute.sim.Compiler.Kind;
import rookieroute.sim.HardwareNames;
import rookieroute.sim.RobotSetup.Device;
import rookieroute.sim.RobotSetup.Type;

/** The Driver Station: pick an OpMode, then INIT, START and STOP, as on a real robot. Also the robot's configuration. */
final class StationPanel extends ScrollPane {
    /** What the panel asks the window to do. */
    interface Window extends Names.Window {
        void openLine(String file, int line);
        /** Shows a part on the robot. Null for none. */
        void point(String device);
        String code(String file);
        void addSensor();
        /** Runs this, unless the code may first need a yes from the student. */
        void beforeRunning(Runnable init);
    }

    private final Driver driver;
    private final Window window;
    private final Names names;
    /** While a name is changed here, so the boxes stay as they are. */
    private boolean renaming;
    private final VBox content = new VBox();
    private final Label clock = Ui.label("0:00", "clock"), telemetry = Ui.label("", "telemetry"), status = Ui.label("", "status");
    private final Button main = Ui.button("", this::pressMain, "main-button");
    private final PadView[] pads = {new PadView(1), new PadView(2)};
    /** Which list is open, if any. */
    private Kind open;
    /** Whether the configuration should show, and whether it already does. */
    private boolean configuring, configurationShown;
    private Compiler.Problem problem;
    /** What was on the screen at the moment the timeline looks at, or null for now. */
    private String lookedAt;
    void lookAt(String telemetry) { lookedAt = telemetry; }

    StationPanel(Driver driver, Window window, Names names) {
        this.driver = driver;
        this.window = window;
        this.names = names;
        getStyleClass().add("panel");
        content.getStyleClass().add("panel-content");
        setContent(content);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        draw();
    }

    /** Code that doesn't compile can't go on the robot. Null clears it. */
    void setProblem(Compiler.Problem next) { problem = next; draw(); }

    /** Another project is open. */
    void reset() { open = null; configuring = configurationShown = false; problem = null; draw(); }

    private void pressMain() {
        switch (driver.state()) {
            case STOPPED -> window.beforeRunning(driver::init);
            case READY -> driver.start();
            case RUNNING -> driver.stop();
            case STOPPING -> { }
        }
    }

    /** Rebuilds the panel. Call when the driver's state changes; update() handles what moves. */
    void draw() {
        boolean busy = driver.isBusy();
        if (busy) { open = null; configuring = false; }
        if (configuring) { if (!configurationShown) drawConfiguration(); return; } // drawn again, the box being typed in would lose its place
        configurationShown = false;
        content.getChildren().setAll(new HBox(8, picker("Autonomous", Kind.AUTONOMOUS, busy), picker("TeleOp", Kind.TELEOP, busy)));
        if (open != null) { drawList(); return; }

        Compiler.OpModeInfo opMode = driver.selected();
        boolean autonomous = opMode != null && opMode.kind() == Kind.AUTONOMOUS;
        VBox name = new VBox(Ui.label(opMode == null ? "No OpMode" : opMode.name(), "title"), Ui.label(opMode == null ? "Send a program first" : autonomous ? "Autonomous" : "TeleOp", "dim"));
        name.setAlignment(Pos.CENTER);
        name.getStyleClass().add("opmode");
        content.getChildren().addAll(name, controls(opMode));

        var error = driver.error();
        if (problem != null) content.getChildren().add(errorBox(problem.message(), problem.file(), problem.line()));
        else if (error != null) content.getChildren().add(errorBox(error.message(), error.file(), error.line()));
        else content.getChildren().add(status);
        if (autonomous && !busy && driver.field().match() == null) {
            CheckBox limit = new CheckBox("Stop after 30 seconds");
            limit.setSelected(driver.isLimited());
            limit.setOnAction(e -> driver.setLimited(limit.isSelected()));
            HBox line = new HBox(limit);
            line.setAlignment(Pos.CENTER);
            content.getChildren().add(line);
        }
        Button configure = Ui.button(null, () -> configure(true), "config-button");
        HBox face = new HBox(8, Ui.label("Configuration"), Ui.gap(), Ui.label(driver.setup().devices().size() + " devices", "dim", "small"));
        for (Node part : face.getChildren()) if (part instanceof Label text) text.setWrapText(false); // wrapped, they would make the button very tall
        face.setAlignment(Pos.BASELINE_LEFT);
        face.prefWidthProperty().bind(configure.widthProperty().subtract(30));
        configure.setGraphic(face);
        configure.setAccessibleText("Configuration");
        configure.setMaxWidth(Double.MAX_VALUE);
        configure.setDisable(busy);
        content.getChildren().addAll(Ui.label("Telemetry", "heading"), telemetry, configure, pads[0], pads[1]);
        update();
    }

    private Node controls(Compiler.OpModeInfo opMode) {
        main.getStyleClass().removeAll("start", "stop");
        boolean usable = opMode != null && driver.isLoaded() && problem == null && driver.state() != Driver.State.STOPPING;
        main.setDisable(!usable);
        switch (driver.state()) {
            case STOPPED -> { main.setText("INIT"); main.setGraphic(null); main.setAccessibleText("Init"); }
            case READY -> { main.setText(null); // as on a Driver Station
                main.setGraphic(Ui.icon(Ui.PLAY, "main-icon", 2.4)); main.setAccessibleText("Start"); main.getStyleClass().add("start"); }
            case RUNNING, STOPPING -> { main.setText(null); main.setGraphic(Ui.icon(Ui.SQUARE, "main-icon", 2.1)); main.setAccessibleText("Stop"); main.getStyleClass().add("stop"); }
        }
        GridPane row = new GridPane();
        row.getStyleClass().add("controls");
        for (double share : new double[] {30, 40, 30}) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(share); row.getColumnConstraints().add(c); }
        clock.setMinWidth(USE_PREF_SIZE);
        row.add(clock, 0, 0);
        row.add(new StackPane(main), 1, 0);
        if (driver.state() == Driver.State.READY) {
            Button stop = Ui.button(null, driver::stop, "small-stop");
            stop.setGraphic(Ui.icon(Ui.SQUARE, "main-icon", 1.1));
            stop.setAccessibleText("Stop");
            row.add(new StackPane(stop), 2, 0);
        }
        return row;
    }

    private Button picker(String text, Kind kind, boolean busy) {
        Button button = Ui.button(text, () -> { open = open == kind ? null : kind; draw(); }, "picker");
        button.setGraphic(Ui.icon(Ui.DOWN, "line-icon", 1));
        button.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        button.setGraphicTextGap(7);
        button.setDisable(busy);
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        if (open == kind) button.getStyleClass().add("chosen");
        return button;
    }

    private void drawList() {
        boolean any = false;
        for (Compiler.OpModeInfo opMode : driver.opModes()) {
            if (opMode.kind() != open) continue;
            any = true;
            Button choice = Ui.button(null, () -> { open = null; driver.select(opMode); }, "choice");
            Label name = Ui.label(opMode.name(), "card-name"), file = Ui.label(opMode.file(), "dim", "small");
            name.setWrapText(false); // wrapped, they would make the button very tall
            file.setWrapText(false);
            VBox face = new VBox(1, name, file);
            face.maxWidthProperty().bind(choice.widthProperty().subtract(24));
            choice.setGraphic(face);
            choice.setMinWidth(0);
            choice.setAccessibleText(opMode.name());
            if (opMode.equals(driver.selected())) choice.getStyleClass().add("chosen");
            choice.setMaxWidth(Double.MAX_VALUE);
            content.getChildren().add(choice);
        }
        if (!any) content.getChildren().add(Ui.label(open == Kind.AUTONOMOUS ? "Put @Autonomous above a class to see it here." : "Put @TeleOp above a class to see it here.", "soft"));
    }

    private Node errorBox(String message, String file, int line) {
        VBox box = new VBox(8, Ui.label(message));
        if (line > 0) box.getChildren().add(Ui.button(file + ", line " + line, () -> window.openLine(file, line), "link"));
        String missing = HardwareNames.missing(message);
        if (missing != null) {
            String closest = HardwareNames.closest(message, driver.setup(), window.code(file));
            if (closest != null && window.codeUses(missing)) box.getChildren().add(Ui.button("Change it to \"" + closest + "\"", () -> window.changeInCode(missing, closest), "link"));
            box.getChildren().add(Ui.button("Open configuration", () -> configure(true), "link"));
        }
        box.getStyleClass().add("error-box");
        return box;
    }

    /* ---- Configuration ---- */

    private void configure(boolean on) {
        configuring = on;
        if (!on) window.point(null);
        draw();
        setVvalue(0);
    }

    /** Every device by hub and port, each with a name to edit. */
    private void drawConfiguration() {
        configurationShown = true;
        List<Node> rows = new ArrayList<>();
        rows.add(Ui.button("Back to Driver Station", () -> configure(false), "link"));
        rows.add(Ui.label("Configuration", "title"));
        rows.add(Ui.label("hardwareMap finds each device by the name you give it here.", "soft", "small"));
        List<Device> devices = driver.setup().devices();
        int hubs = devices.stream().mapToInt(Device::hub).max().orElse(0) + 1;
        for (int hub = 0; hub < hubs; hub++) {
            rows.add(Ui.label(hub == 0 ? "Control Hub" : "Expansion Hub", "card-name", "hub"));
            for (Type type : Type.values()) {
                int at = hub;
                List<Device> here = devices.stream().filter(d -> d.hub() == at && d.type() == type).toList();
                if (here.isEmpty()) continue;
                rows.add(Ui.label(type.heading, "heading"));
                for (Device device : here) rows.add(nameRow(device));
            }
        }
        if (SensorPicker.hasRoom(driver.setup())) rows.add(Ui.button("Add a sensor", window::addSensor, "link"));
        content.getChildren().setAll(rows);
    }

    private Node nameRow(Device device) {
        String name = driver.setup().name(device);
        TextField field = new TextField(name);
        field.setAccessibleText(device.type().className + " on port " + device.port());
        HBox.setHgrow(field, Priority.ALWAYS);
        Label port = Ui.label(String.valueOf(device.port()), "dim", "port"), wrong = Ui.label("", "problem-text", "small");
        HBox line = new HBox(10, port, field);
        line.setAlignment(Pos.CENTER_LEFT);
        VBox row = new VBox(5, line);
        field.textProperty().addListener((o, was, is) -> {
            String text = names.problemWith(device, is);
            wrong.setText(text == null ? "" : text);
            if (text == null) row.getChildren().remove(wrong); else if (!row.getChildren().contains(wrong)) row.getChildren().add(1, wrong);
        });
        Runnable keep = () -> {
            renaming = true;
            boolean renamed = names.rename(device, field.getText());
            renaming = false;
            if (renamed) offerChange(row, device);
        };
        field.setOnAction(e -> keep.run());
        field.focusedProperty().addListener((o, was, is) -> {
            window.point(is ? device.id() : null);
            if (is) return;
            keep.run();
            field.setText(driver.setup().name(device)); // a name that can't be used goes back
        });
        offerChange(row, device);
        return row;
    }

    private void offerChange(VBox row, Device device) {
        row.getChildren().removeIf(n -> n.getStyleClass().contains("offer"));
        Node offer = names.offer(device);
        if (offer != null) row.getChildren().add(offer);
    }

    /** A name or the code was changed, maybe from the hardware list. A box that is being typed in stays. */
    void namesChanged() {
        if (renaming || !configurationShown || content.lookupAll(".text-field").stream().anyMatch(Node::isFocused)) return;
        configurationShown = false;
        draw();
    }

    /* ---- What moves ---- */

    /** Refreshes the clock, telemetry and status. Call every frame. */
    void update() {
        Compiler.OpModeInfo opMode = driver.selected();
        boolean autonomous = opMode != null && opMode.kind() == Kind.AUTONOMOUS, countdown = autonomous && (driver.isLimited() || driver.field().match() != null && driver.field().match().phase() != rookieroute.game.Match.Phase.PRACTICE);
        int seconds = countdown ? (int) Math.ceil(Driver.AUTONOMOUS_SECONDS - driver.seconds()) : (int) driver.seconds();
        set(clock, seconds / 60 + ":" + String.format("%02d", Math.max(0, seconds % 60)));
        String sent = lookedAt != null ? lookedAt : driver.telemetry();
        set(telemetry, sent.isEmpty() ? "Nothing sent yet" : sent);
        set(status, driver.stopped() != null ? "Stopped in your code." : driver.isPaused() ? "Paused." : driver.isStuck() ? "Your code is in a loop that never waits. STOP will end it." : switch (driver.state()) {
            case STOPPED -> driver.isLoaded() ? "Press INIT to get the robot ready." : "Compiling your program.";
            case READY -> "Ready. Press START to run it.";
            case RUNNING -> autonomous ? "Running on its own." : pads[0].name == null ? "Running. Drive with your keyboard." : "Running. Drive with your gamepad.";
            case STOPPING -> "Stopping.";
        });
    }

    /** Shows what the gamepads are doing. A name is null if there is no real gamepad. */
    void showPads(double[] first, String firstName, double[] second, String secondName, boolean secondUsed) {
        pads[0].show(first, firstName);
        pads[1].show(second, secondName);
        boolean shown = secondName != null || secondUsed;
        if (pads[1].isVisible() != shown) Ui.show(pads[1], shown);
    }

    private static final class PadView extends VBox {
        final Circle[] sticks = {new Circle(9), new Circle(9)};
        final Label about = Ui.label("", "dim", "small");
        final int number;
        String name;

        PadView(int number) {
            super(9);
            this.number = number;
            HBox row = new HBox(14);
            row.setAlignment(Pos.CENTER_LEFT);
            for (int i = 0; i < 2; i++) {
                Circle base = new Circle(24);
                base.getStyleClass().add("stick-base");
                sticks[i].getStyleClass().add("stick");
                VBox one = new VBox(4, new StackPane(base, sticks[i]), Ui.label(i == 0 ? "Left" : "Right", "dim", "small"));
                one.setAlignment(Pos.CENTER);
                row.getChildren().add(one);
            }
            HBox.setHgrow(about, Priority.ALWAYS);
            row.getChildren().add(about);
            getChildren().addAll(Ui.label("Gamepad " + number, "heading"), row);
            if (number == 2) Ui.show(this, false);
        }

        void show(double[] state, String name) {
            this.name = name;
            set(about, name != null ? name : number == 1 ? "Your keyboard, until you plug one in" : "Plug in a second gamepad to use it");
            for (int i = 0; i < 2; i++) {
                double x = state[i * 2], y = state[i * 2 + 1], far = Math.max(1, Math.hypot(x, y));
                sticks[i].setTranslateX(x / far * 14);
                sticks[i].setTranslateY(y / far * 14);
                sticks[i].pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("moved"), x != 0 || y != 0);
            }
        }
    }

    private static void set(Label label, String text) { if (!label.getText().equals(text)) label.setText(text); }
}
