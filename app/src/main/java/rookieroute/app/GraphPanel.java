package rookieroute.app;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import rookieroute.logs.LogFile;

/** Numbers over time, up to six of them on one scale. Each keeps its colour as long as it is chosen. */
final class GraphPanel extends HBox {
    /** Where numbers come from: a run, a log, or both. NaN where there is none. */
    interface Source { Collection<String> names(); double value(String name, double seconds); double from(); double to(); }

    private static final Color[] DARK = {Color.web("#4a9bf0"), Color.web("#e8703f"), Color.web("#25a885"), Color.web("#b07af0"), Color.web("#b98f1f"), Color.web("#e0609f")};
    private static final Color[] LIGHT = {Color.web("#1f77d0"), Color.web("#d4572a"), Color.web("#0f8f6b"), Color.web("#a24bd6"), Color.web("#a8790a"), Color.web("#d13f86")};
    private static final double LEFT = 54, BOTTOM = 20, TOP = 8, RIGHT = 10;
    /** Seconds that are in view while it runs. */
    private static final double WINDOW = 10;

    private final Canvas canvas = new Canvas();
    private final Pane plot = new Pane(canvas);
    private final VBox rows = new VBox(1);
    private final TextField filter = new TextField();
    private final Map<String, Integer> chosen = new LinkedHashMap<>();
    private final Map<String, Label> values = new LinkedHashMap<>();
    private Set<String> listed = new LinkedHashSet<>();
    private Source source;
    private Look look = Look.DARK;
    private double mouse = -1, first, span = 1;
    private DoubleConsumer picked = t -> {};

    GraphPanel() {
        filter.setPromptText("Filter");
        filter.setAccessibleText("Filter values");
        filter.textProperty().addListener((o, was, is) -> list());
        rows.getStyleClass().add("rows");
        VBox side = new VBox(filter, Ui.scroll(rows));
        side.getStyleClass().add("graph-side");
        side.setMinWidth(230);
        side.setMaxWidth(230);
        plot.setMinSize(0, 0);
        canvas.widthProperty().bind(plot.widthProperty());
        canvas.heightProperty().bind(plot.heightProperty());
        HBox.setHgrow(plot, Priority.ALWAYS);
        plot.setOnMouseMoved(e -> mouse = e.getX());
        plot.setOnMouseExited(e -> mouse = -1);
        plot.setOnMousePressed(e -> pick(e.getX()));
        plot.setOnMouseDragged(e -> { mouse = e.getX(); pick(e.getX()); });
        setMinHeight(0);
        getChildren().addAll(side, plot);
    }
    void setLook(Look next) { look = next; listed = new LinkedHashSet<>(); }
    /** Runs with the time that was clicked. */
    void onPick(DoubleConsumer action) { picked = action; }
    private void pick(double x) { if (x >= LEFT) picked.accept(first + (x - LEFT) / Math.max(1, plot.getWidth() - LEFT - RIGHT) * span); }

    List<String> chosen() { return List.copyOf(chosen.keySet()); }
    void choose(String name, boolean on) {
        if (!on) chosen.remove(name);
        else if (!chosen.containsKey(name) && chosen.size() < 6) { int free = 0; while (chosen.containsValue(free)) free++; chosen.put(name, free); }
        list();
    }

    private void list() {
        rows.getChildren().clear();
        values.clear();
        String wanted = filter.getText().strip().toLowerCase(java.util.Locale.ROOT);
        List<String> all = new ArrayList<>(listed);
        all.sort(java.util.Comparator.comparing(n -> !chosen.containsKey(n))); // the chosen ones stay in view
        int shown = 0;
        for (String name : all) {
            if (!chosen.containsKey(name) && (!name.toLowerCase(java.util.Locale.ROOT).contains(wanted) || shown > 300)) continue;
            shown++;
            CheckBox box = new CheckBox(name);
            box.setMnemonicParsing(false);
            box.setMinWidth(0);
            box.setSelected(chosen.containsKey(name));
            box.setDisable(!box.isSelected() && chosen.size() >= 6);
            box.setOnAction(e -> choose(name, box.isSelected()));
            Rectangle mark = new Rectangle(10, 3, chosen.containsKey(name) ? colour(chosen.get(name)) : Color.TRANSPARENT);
            Label value = Ui.label("", "mono", "small");
            value.setMinWidth(Label.USE_PREF_SIZE);
            value.setWrapText(false);
            HBox.setHgrow(box, Priority.ALWAYS);
            box.setMaxWidth(Double.MAX_VALUE);
            HBox row = new HBox(6, mark, box, value);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("graph-row");
            values.put(name, value);
            rows.getChildren().add(row);
        }
        if (listed.isEmpty()) rows.getChildren().add(Ui.label("No numbers yet", "dim", "empty"));
    }
    private Color colour(int i) { return (look == Look.DARK ? DARK : LIGHT)[i]; }

    /** Draws everything again. Live follows the end; otherwise the whole time is in view. At is the time that is looked at. */
    void show(Source next, boolean live, double at) {
        source = next;
        if (!new LinkedHashSet<>(next.names()).equals(listed)) {
            boolean fresh = listed.isEmpty() && chosen.isEmpty();
            listed = new LinkedHashSet<>(next.names());
            if (fresh) listed.stream().filter(n -> !n.endsWith(" power")).limit(2).toList().forEach(n -> choose(n, true));
            list();
        }
        double w = canvas.getWidth(), h = canvas.getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        if (w < 120 || h < 50) return;
        double end = Math.max(next.from() + 0.1, next.to());
        first = live ? Math.max(next.from(), end - WINDOW) : next.from();
        span = live ? Math.max(WINDOW, end - first) : end - first;
        int columns = (int) (w - LEFT - RIGHT);
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        Map<String, double[]> lines = new LinkedHashMap<>();
        for (String name : chosen.keySet()) {
            double[] line = new double[columns + 1];
            for (int i = 0; i <= columns; i++) {
                double t = first + span * i / columns;
                line[i] = t > end + 1e-9 ? Double.NaN : next.value(name, t);
                if (Double.isFinite(line[i])) { low = Math.min(low, line[i]); high = Math.max(high, line[i]); }
            }
            lines.put(name, line);
        }
        if (low > high) { low = 0; high = 1; }
        double room = high - low < 1e-9 ? Math.max(0.5, Math.abs(high) * 0.1) : (high - low) * 0.06;
        low -= room;
        high += room;
        Color dim = look == Look.DARK ? Color.web("#a9b1b9") : Color.web("#5b6270"), grid = look == Look.DARK ? Color.gray(1, 0.09) : Color.gray(0, 0.09);
        g.setFont(Font.font("Atkinson Hyperlegible Next", 12));
        g.setLineWidth(1);
        double tall = h - TOP - BOTTOM, step = step((high - low) / Math.max(2, tall / 34));
        for (double v = Math.ceil(low / step) * step; v <= high; v += step) {
            double y = Math.round(TOP + tall * (1 - (v - low) / (high - low))) + 0.5;
            g.setStroke(grid);
            g.strokeLine(LEFT, y, w - RIGHT, y);
            g.setFill(dim);
            g.setTextAlign(javafx.scene.text.TextAlignment.RIGHT);
            g.fillText(LogFile.number(Math.abs(v) < step / 1e6 ? 0 : v), LEFT - 6, y + 4);
        }
        g.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        double each = step(span / Math.max(2, columns / 90.0));
        for (double t = Math.ceil(first / each) * each; t <= first + span; t += each) g.fillText(LogFile.number(Math.abs(t) < 1e-9 ? 0 : t) + " s", Math.min(LEFT + columns * (t - first) / span, LEFT + columns - 12), h - 5);
        for (Map.Entry<String, double[]> line : lines.entrySet()) {
            g.setStroke(colour(chosen.get(line.getKey())));
            g.setLineWidth(2);
            g.beginPath();
            boolean down = false;
            for (int i = 0; i <= columns; i++) {
                double v = line.getValue()[i];
                if (!Double.isFinite(v)) { down = false; continue; }
                double y = TOP + tall * (1 - (v - low) / (high - low));
                if (down) g.lineTo(LEFT + i, y); else g.moveTo(LEFT + i, y);
                down = true;
            }
            g.stroke();
        }
        double read = mouse >= LEFT && mouse <= w - RIGHT ? first + span * (mouse - LEFT) / columns : at >= 0 ? at : end;
        if (mouse >= LEFT && mouse <= w - RIGHT || at >= 0) { double x = LEFT + columns * (read - first) / span; g.setStroke(dim); g.setLineWidth(1); g.strokeLine(x, TOP, x, h - BOTTOM); }
        for (String name : chosen.keySet()) { Label label = values.get(name); if (label == null) continue; double v = next.value(name, Math.min(read, end)); String text = Double.isNaN(v) ? "" : LogFile.number(v); if (!label.getText().equals(text)) label.setText(text); }
    }
    /** 1, 2 or 5 times a power of ten. */
    private static double step(double least) { double ten = Math.pow(10, Math.floor(Math.log10(least))); return least <= ten ? ten : least <= 2 * ten ? 2 * ten : least <= 5 * ten ? 5 * ten : 10 * ten; }

    /** A run's numbers. */
    static Source of(Past past) {
        return new Source() {
            @Override public Collection<String> names() { return past.names(); }
            @Override public double value(String name, double t) { Double v = past.isEmpty() ? null : past.at(t).numbers().get(name); return v == null ? Double.NaN : v; }
            @Override public double from() { return past.isEmpty() ? 0 : past.first().seconds(); }
            @Override public double to() { return past.isEmpty() ? 1 : past.last().seconds(); }
        };
    }
}
