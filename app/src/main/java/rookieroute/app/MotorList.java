package rookieroute.app;

import ftcsim.RobotBridge;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javax.lang.model.SourceVersion;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotSetup.Device;
import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Sensor;
import rookieroute.sim.RobotSetup.Type;
import rookieroute.sim.SensorShape;
import rookieroute.sim.World;

/**
 * The left side: every motor, servo and sensor. A motor's bar fills from the middle, right for forward and left for
 * backward. A servo's bar fills from the left. The launcher shows its speed, because that decides how far it throws. Pointing at a row shows its part on the robot. Each one can be renamed here.
 */
final class MotorList extends VBox {
    private static final class Row {
        final Device device;
        final Label value = Ui.label("", "dim", "value");
        /** A second line: where an added sensor is, or what it reads. */
        final Label more = Ui.label("", "dim", "small");
        final Region fill = new Region(), middle = new Region();
        final Pane bar = new Pane(fill, middle) {
            @Override protected void layoutChildren() {
                double from = fillsFromLeft() ? 0 : getWidth() / 2, length = Math.abs(amount) * (getWidth() - from);
                fill.resizeRelocate(amount < 0 ? from - length : from, 0, length, getHeight());
                middle.resizeRelocate(from - 1, 0, 2, getHeight());
            }
        };
        double amount;

        Row(Device device) {
            this.device = device;
            bar.getStyleClass().add("bar-track");
            fill.getStyleClass().add("bar-fill");
            middle.getStyleClass().add("bar-middle");
            middle.setVisible(!fillsFromLeft());
        }

        private boolean fillsFromLeft() { return device.type() == Type.SERVO; }

        void tell(String text) { if (!more.getText().equals(text)) more.setText(text); }

        void show(String text, double next) {
            if (!value.getText().equals(text)) value.setText(text);
            if (amount != next) { amount = next; bar.requestLayout(); }
        }
    }

    /** What the list asks the window to do. */
    interface Window {
        /** Shows a part on the robot. Null for none. */
        void point(String device);
        boolean codeUses(String hardwareName);
        void findInCode(String hardwareName);
        void copy(String text);
        void place(Settings.Hardware next);
        void addSensor();
    }

    private final Window window;
    private final Names names;
    private final List<Row> rows = new ArrayList<>();
    private final BooleanProperty busy = new SimpleBooleanProperty();
    private RobotSetup setup;
    private boolean driving;
    private Settings.Hardware place = Settings.Hardware.OPEN;
    /** The device whose name is being typed, or null. */
    private Device editing;

    MotorList(Names names, Window window) {
        this.names = names;
        this.window = window;
        getStyleClass().add("side");
    }

    void setSetup(RobotSetup next) { if (!next.equals(setup)) { setup = next; draw(); } }
    void setDriving(boolean on) { driving = on; if (setup != null) draw(); }
    void setPlace(Settings.Hardware next) { place = next; if (setup != null) draw(); }
    /** The code has changed, so an offer to change it may be out of date. */
    void namesChanged() { if (setup != null && editing == null) draw(); }

    private Button tool(String icon, String name, Settings.Hardware next) {
        Button button = Ui.button(null, () -> window.place(next), "tool");
        button.setGraphic(Ui.icon(icon, "tool-icon", 0.75));
        button.setAccessibleText(name);
        button.setTooltip(new Tooltip(name));
        return button;
    }

    private void draw() {
        editing = null;
        rows.clear();
        getChildren().clear();
        HBox top = new HBox(2, Ui.label("Hardware", "card-name"), Ui.gap());
        top.setAlignment(Pos.CENTER_LEFT);
        if (place == Settings.Hardware.WINDOW) top.getChildren().add(tool(Ui.PANEL, "Put the hardware list back", Settings.Hardware.OPEN));
        else top.getChildren().addAll(tool(Ui.POP_OUT, "Open the hardware list in its own window", Settings.Hardware.WINDOW), tool(Ui.PANEL, "Hide the hardware list", Settings.Hardware.CLOSED));
        getChildren().add(top);
        String last = null;
        for (Type type : Type.values()) {
            List<Device> devices = setup.devices().stream().filter(d -> d.type() == type).toList();
            if (devices.isEmpty()) continue;
            Label heading = Ui.label(type.heading, "heading");
            if (!rows.isEmpty()) heading.getStyleClass().add("next-heading");
            HBox line = new HBox(heading, Ui.gap());
            line.setAlignment(Pos.BASELINE_LEFT);
            if (!driving) line.getChildren().add(Ui.label(type.className, "dim", "small")); // the class code asks for
            if (!driving || !type.heading.equals(last)) getChildren().add(line); // without the classes, one heading does for all sensors
            last = type.heading;
            for (Device device : devices) getChildren().add(box(device));
        }
        if (driving || !SensorPicker.hasRoom(setup)) return;
        Button add = Ui.button("Add a sensor", window::addSensor, "link");
        add.disableProperty().bind(busy);
        VBox.setMargin(add, new Insets(10, 0, 0, 0));
        getChildren().add(add);
    }

    private VBox box(Device device) {
        Row row = new Row(device);
        rows.add(row);
        Label name = Ui.label(setup.name(device), "mono");
        name.setWrapText(false);
        name.setMinWidth(0);
        row.value.setMinWidth(USE_PREF_SIZE);
        Button more = Ui.button(null, null, "more", "row-more");
        more.setGraphic(Ui.icon(Ui.MORE, "more-icon", 0.8));
        more.setAccessibleText("More for " + setup.name(device));
        HBox line = new HBox(6, name, Ui.gap(), row.value, more);
        line.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(line);
        more.setOnAction(e -> menu(device, box).show(more, Side.BOTTOM, 0, 4));
        line.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && e.getButton() == MouseButton.PRIMARY) edit(device, box); });
        box.setOnContextMenuRequested(e -> menu(device, box).show(box, e.getScreenX(), e.getScreenY()));
        Sensor sensor = setup.sensor(device);
        if (sensor != null) { // on a line of its own, because their names are long
            if (!driving) row.more.setText(sensor.place().label);
            box.getChildren().add(row.more);
            box.getStyleClass().add("placed");
        } else if (driving && device.type() != Type.IMU) box.getChildren().add(row.bar);
        Node offer = names.offer(device);
        if (offer != null) box.getChildren().add(offer);
        box.getStyleClass().add("motor");
        box.hoverProperty().addListener((o, was, is) -> window.point(is ? device.id() : null));
        return box;
    }

    /* ---- What can be done with a device ---- */

    private ContextMenu menu(Device device, VBox box) {
        String name = setup.name(device);
        Sensor sensor = setup.sensor(device);
        String port = sensor == null ? ", port " : device.type() == Type.TOUCH ? ", digital port " : ", I2C port ";
        MenuItem where = new MenuItem(device.type() == Type.CAMERA ? "USB, " + place(sensor) : (device.hub() == 0 ? "Control Hub" : "Expansion Hub") + port + device.port());
        where.setDisable(true);
        MenuItem rename = item("Rename", () -> edit(device, box)), back = item("Back to \"" + device.firstName() + "\"", () -> names.rename(device, device.firstName()));
        MenuItem find = item("Find in my code", () -> window.findInCode(name));
        rename.setDisable(busy.get());
        back.setVisible(!name.equals(device.firstName()));
        back.setDisable(busy.get() || names.problemWith(device, device.firstName()) != null);
        find.setDisable(!window.codeUses(name));
        ContextMenu menu = new ContextMenu(where, rename, back, find, item("Copy the line that gets it", () -> window.copy(codeFor(device.type(), name))));
        if (sensor == null) return menu;
        for (Place next : setup.freePlaces(device.type())) menu.getItems().add(item("Move: " + next.label.toLowerCase(Locale.ROOT), () -> names.change(setup.move(sensor, next))));
        menu.getItems().add(item("Remove", () -> names.change(setup.remove(sensor))));
        for (MenuItem item : menu.getItems().subList(5, menu.getItems().size())) item.setDisable(busy.get());
        return menu;
    }

    /** Where a camera is from the robot's middle, for setCameraPose(). */
    private String place(Sensor camera) {
        SensorShape at = SensorShape.of(setup, Type.CAMERA, camera.place());
        long ahead = Math.round(at.forward() / 0.0254), left = Math.round(at.left() / 0.0254), up = Math.round(at.up() / 0.0254);
        return Math.abs(ahead) + (ahead > 0 ? " in forward, " : " in back, ") + (left == 0 ? "" : left + " in left, ") + up + " in up";
    }

    /** The action waits until the menu has closed, because it may take away the row the menu belongs to. */
    private static MenuItem item(String text, Runnable action) { MenuItem item = new MenuItem(text); item.setOnAction(e -> Platform.runLater(action)); return item; }

    /** DcMotor leftDrive = hardwareMap.get(DcMotor.class, "left_drive"); */
    static String codeFor(Type type, String name) {
        StringBuilder variable = new StringBuilder();
        for (String word : name.split("[^A-Za-z0-9]+")) if (!word.isEmpty()) variable.append(variable.isEmpty() ? Character.toLowerCase(word.charAt(0)) : Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        if (variable.isEmpty() || !Character.isLetter(variable.charAt(0)) || SourceVersion.isKeyword(variable)) variable.insert(0, "my");
        return type.className + " " + variable + " = hardwareMap.get(" + type.className + ".class, \"" + name + "\");";
    }

    /** Puts a box to type in where the name was. Enter keeps the new name, and Escape the old one. */
    private void edit(Device device, VBox box) {
        if (busy.get() || editing != null) return;
        editing = device;
        TextField field = new TextField(setup.name(device));
        field.setAccessibleText("New name for " + setup.name(device));
        Label wrong = Ui.label("", "problem-text", "small");
        Ui.show(wrong, false);
        field.textProperty().addListener((o, was, is) -> { String text = names.problemWith(device, is); wrong.setText(text == null ? "" : text); Ui.show(wrong, text != null); });
        Runnable end = () -> { if (editing == device) draw(); };
        Runnable keep = () -> {
            if (editing != device) return;
            editing = null; // first, because the list is drawn again with the new name
            if (!names.rename(device, field.getText())) draw();
        };
        field.setOnAction(e -> { if (names.problemWith(device, field.getText()) == null) keep.run(); });
        field.addEventFilter(KeyEvent.KEY_PRESSED, e -> { if (e.getCode() == KeyCode.ESCAPE) { end.run(); e.consume(); } });
        field.focusedProperty().addListener((o, was, is) -> { if (was && !is) keep.run(); });
        box.getChildren().set(0, new VBox(4, field, wrong));
        field.requestFocus();
        field.selectAll();
    }

    void update(Driver driver) {
        busy.set(driver.isBusy());
        if (!driving) return;
        for (Row row : rows) switch (row.device.type()) {
            case MOTOR -> {
                if (row.device.id().equals(World.LAUNCHER)) { double speed = driver.velocity(row.device); row.show(Math.round(speed) + " ticks/s", Math.max(-1, Math.min(1, speed / World.LAUNCHER_FASTEST))); break; }
                double power = driver.power(row.device); row.show(String.format("%.2f", Math.abs(power) < 0.005 ? 0 : power), power); }
            case SPINNING_SERVO -> { double power = driver.servoPower(row.device); row.show(String.format("%.2f", Math.abs(power) < 0.005 ? 0 : power), power); }
            case DISTANCE -> { double metres = driver.reading(setup.sensor(row.device))[0]; row.tell(metres > 2 ? "nothing near" : String.format("%.1f cm", metres * 100)); }
            case TOUCH -> row.tell(driver.reading(setup.sensor(row.device))[0] == 1 ? "pressed" : "not pressed");
            case COLOR -> {
                double[] seen = driver.reading(setup.sensor(row.device));
                row.show(String.format("%.1f cm", seen[3] * 100), 0);
                row.tell(String.format("red %.0f  green %.0f  blue %.0f", seen[0], seen[1], seen[2]));
            }
            case CAMERA -> {
                double[] seen = driver.reading(setup.sensor(row.device));
                StringBuilder tags = new StringBuilder();
                for (int i = 1; i < RobotBridge.CAMERA_SHAPES && seen[i] != 0; i += RobotBridge.CAMERA_TAG_LENGTH) tags.append(tags.isEmpty() ? "" : ", ").append((int) seen[i]);
                row.tell(tags.isEmpty() ? "no tag in view" : "tag " + tags + " in view");
            }
            case SERVO -> { Double at = driver.servo(row.device); row.show(at == null ? "not moved yet" : String.format("%.2f", at), at == null ? 0 : at); }
            case PINPOINT -> { double[] at = driver.reading(setup.sensor(row.device)); row.tell(at == null || at.length < 3 ? "measures where the robot is" : String.format("x %.0f  y %.0f mm  %.0f°", at[0], at[1], Math.toDegrees(at[2]))); }
            case IMU -> row.show(Math.round(driver.heading()) + "°", 0);
        }
    }
}
