package rookieroute.app;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import rookieroute.sim.Tuned;

/** Every public static value of an @Config class. A change counts at once, and can be written into the code. */
final class TuningPanel extends VBox {
    private final Driver driver;
    private final CodeFiles files;
    private final VBox rows = new VBox();
    private List<Tuned.Value> drawn;
    private final Map<String, String> first = new TreeMap<>();

    TuningPanel(Driver driver, CodeFiles files) {
        this.driver = driver;
        this.files = files;
        rows.getStyleClass().add("rows");
        getChildren().add(Ui.scroll(rows));
    }
    /** The code has changed, so the values in it are the ones to compare with. */
    void forget() { first.clear(); drawn = null; update(); }

    /** Call every frame. */
    void update() {
        List<Tuned.Value> now = driver.tunable();
        if (drawn != null && names(now).equals(names(drawn))) return;
        drawn = now;
        rows.getChildren().clear();
        if (now.isEmpty()) {
            rows.getChildren().add(Ui.label(files.names().isEmpty() || !files.all().contains("@Config") ? "Put @Config above a class, and its public static values can be changed here while it runs." : "Press INIT, and the values of your @Config classes are here.", "soft", "empty"));
            return;
        }
        String last = "";
        for (Tuned.Value v : now) {
            String owner = v.name().substring(0, v.name().lastIndexOf('.')).replaceAll(".*[.$]", "");
            if (!owner.equals(last)) { rows.getChildren().add(Ui.label(owner, "heading", "group")); last = owner; }
            first.putIfAbsent(v.name(), v.text());
            rows.getChildren().add(row(v));
        }
    }
    private static List<String> names(List<Tuned.Value> all) { return all.stream().map(Tuned.Value::name).toList(); }

    private Node row(Tuned.Value v) {
        String name = v.name().substring(v.name().lastIndexOf('.') + 1), now = driver.tuned().getOrDefault(v.name(), v.text());
        Label label = Ui.label(name, "mono");
        label.setMinWidth(170);
        Button write = Ui.button("Write into the code", null, "link", "small");
        Runnable look = () -> Ui.show(write, !driver.tuned().getOrDefault(v.name(), v.text()).equals(first.get(v.name())));
        java.util.function.Consumer<String> set = text -> { driver.tune(v.name(), text); look.run(); };
        write.setOnAction(e -> {
            String text = driver.tuned().getOrDefault(v.name(), v.text());
            for (String file : files.names()) {
                String code = files.editor(file).text(), next = TuneBack.apply(code, v, text);
                if (next == null) continue;
                files.openFile(file);
                files.editor(file).goBackTo(next);
                first.put(v.name(), text);
                look.run();
                return;
            }
        });
        Node box;
        if (v.type().equals("boolean")) {
            CheckBox check = new CheckBox();
            check.setSelected(now.equals("true"));
            check.setOnAction(e -> set.accept(String.valueOf(check.isSelected())));
            check.setAccessibleText(name);
            box = check;
        } else if (!v.options().isEmpty()) {
            ComboBox<String> choice = new ComboBox<>();
            choice.getItems().setAll(v.options());
            choice.setValue(now);
            choice.setOnAction(e -> set.accept(choice.getValue()));
            choice.setAccessibleText(name);
            box = choice;
        } else {
            TextField field = new TextField(now);
            field.setAccessibleText(name);
            field.setPrefWidth(130);
            field.textProperty().addListener((o, was, is) -> { boolean ok = fits(v.type(), is); field.getStyleClass().remove("wrong"); if (ok) set.accept(is.strip()); else field.getStyleClass().add("wrong"); });
            // Arrows change a number, as in FTC Dashboard: by a tenth of its size, or ten times as much with Shift
            field.setOnKeyPressed(e -> {
                if (v.type().equals("String") || e.getCode() != KeyCode.UP && e.getCode() != KeyCode.DOWN || !fits(v.type(), field.getText())) return;
                field.setText(step(v.type(), Double.parseDouble(field.getText()), (e.getCode() == KeyCode.UP ? 1 : -1) * (e.isShiftDown() ? 10 : 1)));
                field.end();
                e.consume();
            });
            box = field;
        }
        look.run();
        HBox row = new HBox(10, label, box, write);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("tuning-row");
        return row;
    }
    static boolean fits(String type, String text) {
        try { switch (type) { case "int" -> Integer.parseInt(text.strip()); case "long" -> Long.parseLong(text.strip()); case "double", "float" -> { if (!Double.isFinite(Double.parseDouble(text.strip()))) return false; } default -> { } } return true; }
        catch (NumberFormatException wrong) { return false; }
    }
    static String step(String type, double now, int steps) {
        boolean whole = type.equals("int") || type.equals("long");
        double one = now == 0 ? whole ? 1 : 0.01 : Math.pow(10, Math.floor(Math.log10(Math.abs(now)) + 1e-9) - 1);
        if (whole) return String.valueOf(Math.round(now + steps * Math.max(1, one)));
        return new java.math.BigDecimal(now + steps * one).setScale(8, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
