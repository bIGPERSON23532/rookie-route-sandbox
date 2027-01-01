package rookieroute.app;

import java.util.Locale;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import rookieroute.sim.Build;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.World;

/** How the robot is built: its size, its wheels, its motors and their gears, and where everything is plugged in. */
final class RobotView extends VBox {
    private final Consumer<RobotSetup> change;
    private final Consumer<String> point;
    private final VBox rows = new VBox();
    private RobotSetup setup;
    private boolean busy;

    RobotView(Consumer<RobotSetup> change, Consumer<String> point) {
        this.change = change;
        this.point = point;
        rows.getStyleClass().add("properties");
        getStyleClass().add("robot-view");
        getChildren().addAll(Ui.bar("Robot"), Ui.scroll(rows));
    }

    void show(RobotSetup next, boolean isBusy) {
        if (next.equals(setup) && busy == isBusy) return;
        setup = next;
        busy = isBusy;
        Build build = next.build();
        rows.getChildren().clear();
        rows.getChildren().add(Ui.label(next.kind().label, "title"));
        GridPane grid = grid();
        if (Build.isSizeFree(next.kind())) {
            grid.addRow(0, name("Length"), number("Length", build.length() * 100, "cm", v -> { if (v / 100 < Build.SMALLEST - 1e-9 || v / 100 > Build.LARGEST + 1e-9) return false; apply(build.withSize(v / 100, build.width())); return true; }));
            grid.addRow(1, name("Width"), number("Width", build.width() * 100, "cm", v -> { if (v / 100 < Build.SMALLEST - 1e-9 || v / 100 > Build.LARGEST + 1e-9) return false; apply(build.withSize(build.length(), v / 100)); return true; }));
        } else grid.addRow(0, name("Size"), Ui.label(String.format(Locale.ROOT, "%.0f \u00d7 %.0f cm", build.length() * 100, build.width() * 100), "mono"));
        ComboBox<Integer> wheel = choice("Wheels", Build.WHEEL_SIZES, (int) build.wheel(), w -> w + " mm");
        wheel.setOnAction(e -> apply(build.withWheel(wheel.getValue())));
        grid.addRow(2, name("Wheels"), wheel);
        rows.getChildren().add(grid);
        for (String part : Build.gearedParts(next.kind())) {
            Build.Gear gear = build.gear(part);
            GridPane its = grid();
            ComboBox<Integer> motor = choice("Motor for " + label(part), Build.MOTORS, gear.rpm(), m -> m + " RPM");
            motor.setOnAction(e -> apply(build.withGear(part, new Build.Gear(motor.getValue(), gear.ratio()))));
            its.addRow(0, name("Motor"), motor);
            its.addRow(1, name("Gear ratio"), number("Gear ratio for " + label(part), gear.ratio(), ": 1", v -> { if (v < 0.1 || v > 100) return false; apply(build.withGear(part, new Build.Gear(gear.rpm(), v))); return true; }));
            rows.getChildren().addAll(Ui.label(Build.WHEELS.equals(part) ? "Drive" : name(next, part), "heading", "group"), its);
            if (part.equals(Build.WHEELS)) { its.addRow(2, name("Top speed"), Ui.label(String.format(Locale.ROOT, "%.2f m/s", build.fastest()), "mono")); its.addRow(3, name("Encoder"), Ui.label(Math.round(build.ticksPerMetre()) + " ticks per meter", "mono")); }
        }
        rows.getChildren().add(Ui.label("Ports", "heading", "group"));
        GridPane ports = grid();
        int i = 0;
        for (RobotSetup.Device d : next.devices()) {
            Label where = Ui.label((d.type() == RobotSetup.Type.CAMERA ? "USB " : (d.hub() == 0 ? "Control " : "Expansion ") + plug(d.type()) + " ") + d.port(), "dim", "small"), name = Ui.label(next.name(d), "mono", "small");
            name.hoverProperty().addListener((o, was, is) -> point.accept(is ? d.id() : null));
            ports.addRow(i++, name, where);
        }
        rows.getChildren().add(ports);
        if (!build.equals(Build.USUAL)) { Button back = Ui.button("Put the robot back as it was", () -> apply(Build.USUAL), "link"); back.setDisable(busy); rows.getChildren().add(back); }
        if (busy) grid.setDisable(true);
    }
    private static String plug(RobotSetup.Type type) { return switch (type) { case MOTOR -> "motor"; case SERVO, SPINNING_SERVO -> "servo"; case TOUCH -> "digital"; default -> "I2C"; }; }
    private static String name(RobotSetup setup, String part) { return setup.devices().stream().filter(d -> d.id().equals(part)).findFirst().map(setup::name).orElse(part); }
    private static String label(String part) { return part.equals(Build.WHEELS) ? "drive" : part.replace('_', ' '); }
    private void apply(Build next) { if (!busy) change.accept(setup.with(next)); }

    private static GridPane grid() { GridPane grid = new GridPane(); grid.setHgap(12); grid.setVgap(6); var first = new javafx.scene.layout.ColumnConstraints(); first.setMinWidth(92); grid.getColumnConstraints().add(first); return grid; }
    private static Label name(String text) { return Ui.label(text, "soft"); }
    private <T> ComboBox<T> choice(String name, java.util.List<T> all, T now, java.util.function.Function<T, String> text) { ComboBox<T> box = Ui.combo(name, all, now, text, v -> {}); box.setDisable(busy); return box; }

    private Node number(String name, double now, String unit, java.util.function.DoublePredicate set) {
        String first = String.valueOf(Math.round(now * 1000) / 1000.0).replaceFirst("\\.0$", "");
        TextField field = new TextField(first);
        field.setAccessibleText(name);
        field.setPrefWidth(86);
        field.setDisable(busy);
        Runnable keep = () -> {
            if (field.getText().strip().equals(first)) return;
            try { if (set.test(Double.parseDouble(field.getText().strip().replace(',', '.')))) return; } catch (NumberFormatException no) { /* goes back */ }
            field.setText(first);
        };
        field.setOnAction(e -> keep.run());
        field.focusedProperty().addListener((o, was, is) -> { if (was && !is) keep.run(); });
        HBox row = new HBox(6, field, Ui.label(unit, "dim"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
