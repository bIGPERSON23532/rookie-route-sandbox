package rookieroute.app;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import rookieroute.game.FieldBuilder;
import rookieroute.game.Sizes;
import rookieroute.sim.Compiler;
import rookieroute.sim.Field;
import rookieroute.sim.ManyRuns;
import rookieroute.sim.ManyRuns.Run;
import rookieroute.sim.Tuned;
import rookieroute.sim.Variation;

/** An autonomous many times, a little different each time: how often it scores, where the robot ends, and which values do best. */
final class RunsView extends BorderPane {
    interface Window {
        StackPane root();
        Driver driver();
        CodeFiles files();
        Look look();
        String note(String key);
        void setNote(String key, String text);
        void beforeRunning(Runnable run);
        void whenReady(Consumer<Compiler.Result> then);
        void openLine(String file, int line);
        void watch(Compiler.OpModeInfo opMode, long seed, double seconds, Map<String, String> values);
    }
    /** A range of one value to try. */
    private record Range(Tuned.Value value, double from, double to, int steps) {
        String at(int i) {
            double v = steps == 1 ? from : from + (to - from) * i / (steps - 1);
            return value.type().equals("int") || value.type().equals("long") ? String.valueOf(Math.round(v)) : new java.math.BigDecimal(v).setScale(6, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
        String shortName() { return value.name().substring(value.name().lastIndexOf('.') + 1); }
    }
    /** The runs with one choice of values. */
    private static final class Batch {
        final Map<String, String> values;
        final List<Run> runs = new ArrayList<>();
        Batch(Map<String, String> values) { this.values = values; }
        double mean() { return runs.stream().mapToInt(Run::points).average().orElse(0); }
        String name() { return String.join(", ", values.entrySet().stream().map(e -> e.getKey().substring(e.getKey().lastIndexOf('.') + 1) + " " + e.getValue()).toList()); }
    }
    private static final List<Integer> COUNTS = List.of(20, 50, 100, 300, 1000);
    private static final int MOST_BATCHES = 60;

    private final Window window;
    private final HBox bar = new HBox(8);
    private final VBox left = new VBox();
    private final Canvas map = new Canvas(), bars = new Canvas();
    final ListView<Run> list = new ListView<>();
    private final VBox detail = new VBox(6);
    private final Label progress = Ui.label("", "dim", "small");
    private final List<Range> ranges = new ArrayList<>();
    private List<Checks.Check> checks = new ArrayList<>();
    private List<Batch> batches = new ArrayList<>();
    private Batch shown;
    private Run chosen;
    private Compiler.OpModeInfo opMode, ran;
    private List<Compiler.OpModeInfo> autos = List.of();
    private int count = 100;
    private ManyRuns running;
    private int batchNow;
    /** A later start or stop makes what an earlier one still sends old. */
    private int turn;
    private boolean drawSoon;
    private Look look = Look.DARK;

    RunsView(Window window) {
        this.window = window;
        bar.getStyleClass().add("field-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        left.getStyleClass().add("rows");
        Pane mapPlace = place(map), barsPlace = place(bars);
        list.setPlaceholder(Ui.label("No runs yet", "dim"));
        list.setCellFactory(l -> new ListCell<>() {
            @Override protected void updateItem(Run run, boolean empty) {
                super.updateItem(run, empty);
                setText(null);
                if (empty || run == null) { setGraphic(null); return; }
                Label name = Ui.label("Run " + run.seed()), what = Ui.label(run.crashed() ? "crashed" : run.points() + (run.points() == 1 ? " point" : " points") + (run.tips() > 0 ? ", " + run.tips() + (run.tips() == 1 ? " TIP" : " TIPS") : ""), run.crashed() ? "problem-text" : "dim", "small");
                name.setWrapText(false);
                what.setWrapText(false);
                HBox row = new HBox(8, name, Ui.gap(), what);
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((o, was, is) -> { chosen = is; drawDetail(); drawMap(); });
        list.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && chosen != null) watch(chosen); });
        list.setMinHeight(0);
        VBox.setVgrow(list, Priority.ALWAYS);
        detail.getStyleClass().add("run-detail");
        VBox right = new VBox(Ui.bar("Runs, worst first"), list, detail);
        right.setMinWidth(210);
        SplitPane middle = new SplitPane(mapPlace, barsPlace);
        middle.setOrientation(Orientation.VERTICAL);
        middle.setDividerPositions(0.72);
        var scroll = Ui.scroll(left);
        scroll.getStyleClass().add("side-panel");
        scroll.setMinWidth(250);
        SplitPane all = new SplitPane(scroll, middle, right);
        all.setDividerPositions(0.27, 0.78);
        SplitPane.setResizableWithParent(scroll, false);
        SplitPane.setResizableWithParent(right, false);
        map.setOnMouseClicked(e -> pick(e.getX(), e.getY()));
        setTop(bar);
        setCenter(all);
        setMinSize(0, 0);
    }
    private Pane place(Canvas canvas) {
        Pane place = new Pane(canvas);
        place.setMinSize(0, 0);
        canvas.widthProperty().bind(place.widthProperty());
        canvas.heightProperty().bind(place.heightProperty());
        place.widthProperty().addListener((o, was, is) -> soon());
        place.heightProperty().addListener((o, was, is) -> soon());
        return place;
    }
    void setLook(Look next) { look = next; soon(); }
    /** Another project, or another robot: the old runs say nothing about it. */
    void reset() { stop(); batches = new ArrayList<>(); shown = null; chosen = null; ran = opMode = null; ranges.clear(); autos = List.of(); checks = new ArrayList<>(Checks.read(window.note("checks"))); draw(); }
    void open() {
        window.whenReady(result -> {
            autos = result.opModes().stream().filter(m -> m.kind() == Compiler.Kind.AUTONOMOUS).toList();
            opMode = autos.stream().filter(m -> opMode != null && m.className().equals(opMode.className())).findFirst().orElse(autos.isEmpty() ? null : autos.get(0));
            draw();
        });
        draw();
    }

    /* ---- Running ---- */

    boolean isRunning() { return running != null; }
    void stop() { turn++; if (running != null) running.stop(); running = null; }

    private void start() {
        window.beforeRunning(() -> window.whenReady(result -> {
            if (!result.ok() || opMode == null) { say("Your code has a mistake. Correct it first."); return; }
            Compiler.OpModeInfo now = result.opModes().stream().filter(m -> m.className().equals(opMode.className())).findFirst().orElse(null);
            if (now == null) { open(); return; }
            stop();
            ran = now;
            chosen = null;
            batches = new ArrayList<>();
            List<Map<String, String>> values = new ArrayList<>(List.of(new LinkedHashMap<>(window.driver().tuned())));
            for (Range r : ranges) {
                List<Map<String, String>> next = new ArrayList<>();
                for (Map<String, String> before : values) for (int i = 0; i < r.steps; i++) { Map<String, String> with = new LinkedHashMap<>(before); with.put(r.value.name(), r.at(i)); next.add(with); }
                values = next;
            }
            values.stream().distinct().forEach(v -> batches.add(new Batch(v)));
            shown = batches.get(0);
            batchNow = 0;
            next(result, turn);
            draw();
        }));
    }
    private void next(Compiler.Result program, int mine) {
        Batch batch = batches.get(batchNow);
        Driver driver = window.driver();
        running = ManyRuns.start(ran.className(), program.classes(), driver.setup(), driver.place().setting(), Variation.Amount.USUAL, batch.values, Checks.SECONDS, count, ManyRuns.usualWorkers(),
                run -> Platform.runLater(() -> { if (mine != turn) return; batch.runs.add(run); soon(); }),
                () -> Platform.runLater(() -> {
                    if (mine != turn) return;
                    batchNow++;
                    if (batchNow < batches.size()) { next(program, mine); return; }
                    running = null;
                    batches.sort(Comparator.comparingDouble(Batch::mean).reversed());
                    shown = batches.get(0);
                    draw();
                }));
    }
    private void say(String text) { progress.setText(text); }
    /** Runs finish many times a second, and drawing once for a few of them is enough. */
    private void soon() {
        if (drawSoon) return;
        drawSoon = true;
        var wait = new javafx.animation.PauseTransition(javafx.util.Duration.millis(120));
        wait.setOnFinished(e -> { drawSoon = false; drawResults(); });
        wait.play();
    }
    private void watch(Run run) { stop(); window.watch(ran, run.seed(), Checks.SECONDS, shown.values); }

    /* ---- Drawing ---- */

    private void draw() {
        bar.getChildren().clear();
        if (opMode == null) bar.getChildren().add(Ui.label("Your code has no Autonomous yet.", "soft"));
        else {
            ComboBox<Compiler.OpModeInfo> auto = Ui.combo("Autonomous", autos, opMode, Compiler.OpModeInfo::name, m -> { opMode = m; draw(); });
            ComboBox<Integer> many = Ui.combo("How many runs", COUNTS, count, n -> n + " runs", n -> count = n);
            auto.setDisable(isRunning());
            many.setDisable(isRunning());
            Button go = isRunning() ? Ui.button("Stop", () -> { stop(); if (batches.size() > 1) batches.sort(Comparator.comparingDouble(Batch::mean).reversed()); draw(); }, "small-button", "red") : Ui.button("Run", this::start, "small-button", "go");
            progress.setWrapText(false);
            bar.getChildren().addAll(auto, many, go, progress);
        }
        drawResults();
    }

    private void drawResults() {
        List<Run> runs = shown == null ? List.of() : shown.runs;
        int all = batches.stream().mapToInt(b -> b.runs.size()).sum();
        if (isRunning()) progress.setText(all + " of " + count * batches.size());
        else if (!batches.isEmpty()) progress.setText(all + " runs of " + ran.name());
        else progress.setText("");
        Run keep = chosen;
        list.getItems().setAll(runs.stream().sorted(Comparator.comparing((Run r) -> !r.crashed()).thenComparingInt(Run::points).thenComparingLong(Run::seed)).toList());
        if (keep != null && runs.contains(keep)) list.getSelectionModel().select(keep);
        drawLeft(runs);
        drawMap();
        drawBars(runs);
        drawDetail();
    }

    private void drawLeft(List<Run> runs) {
        // A box that is being typed in stays
        Node focus = getScene() == null ? null : getScene().getFocusOwner();
        for (Node n = focus; n != null; n = n.getParent()) if (n == left && focus instanceof TextField) return;
        left.getChildren().clear();
        if (!runs.isEmpty()) {
            long crashed = runs.stream().filter(Run::crashed).count();
            left.getChildren().add(Ui.label(String.format(Locale.ROOT, "%.1f points on average", runs.stream().mapToInt(Run::points).average().orElse(0)), "title", "group"));
            if (crashed > 0) left.getChildren().add(Ui.label(crashed + " of " + runs.size() + " crashed", "problem-text"));
            Map<String, Integer> often = new TreeMap<>(), points = new TreeMap<>();
            for (Run r : runs) for (String line : r.lines()) { String[] w = line.split("\t"); often.merge(w[0], 1, Integer::sum); points.merge(w[0], Integer.parseInt(w[2]), Integer::sum); }
            for (Map.Entry<String, Integer> e : often.entrySet()) left.getChildren().add(line(e.getKey(), Math.round(100.0 * e.getValue() / runs.size()) + "%", String.format(Locale.ROOT, "+%.1f", points.get(e.getKey()) / (double) runs.size())));
        }
        if (batches.size() > 1) {
            left.getChildren().add(Ui.label(isRunning() ? "Values" : "Values, best first", "heading", "group"));
            for (Batch b : batches) {
                Button row = CodeTools.row(b.name(), b.runs.isEmpty() ? "" : String.format(Locale.ROOT, "%.1f", b.mean()), () -> { shown = b; chosen = null; drawResults(); });
                Ui.choose(row, b == shown);
                left.getChildren().add(row);
            }
            if (!isRunning() && shown != null) left.getChildren().add(Ui.button("Use these values", this::useValues, "small-button"));
        }
        if (opMode == null) return;
        left.getChildren().add(Ui.label("Checks", "heading", "group"));
        for (Checks.Check c : checks) {
            if (!c.opMode().equals(opMode.className())) continue;
            boolean known = !runs.isEmpty() && ran != null && ran.className().equals(c.opMode()), holds = known && c.holds(runs);
            Label text = Ui.label(c.text()), result = Ui.label(!known ? "" : holds ? "OK" : Math.round(Math.floor(c.share(runs))) + "", holds ? "good" : "problem-text");
            result.setMinWidth(USE_PREF_SIZE);
            HBox row = new HBox(6, text, Ui.gap(), result, Ui.tool(Ui.CLOSE, "Remove this check", null, () -> { checks.remove(c); keepChecks(); }));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("line");
            left.getChildren().add(row);
        }
        left.getChildren().add(newCheck());
        left.getChildren().add(Ui.label("Try values", "heading", "group"));
        for (Range r : ranges) {
            HBox row = new HBox(6, Ui.label(r.shortName() + "  " + r.at(0) + " to " + r.at(r.steps - 1) + ", " + r.steps + " steps"), Ui.gap(), Ui.tool(Ui.CLOSE, "Remove " + r.shortName(), null, () -> { ranges.remove(r); drawResults(); }));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("line");
            left.getChildren().add(row);
        }
        List<Tuned.Value> can = tunable().stream().filter(v -> ranges.stream().noneMatch(r -> r.value.name().equals(v.name()))).toList();
        if (!can.isEmpty() && ranges.size() < 3) left.getChildren().add(Ui.button("Add a value", () -> askRange(can), "small-button"));
        else if (ranges.isEmpty()) left.getChildren().add(Ui.label("Put @Config above a class, and its public static numbers can be tried here.", "soft", "small", "empty"));
    }
    private static Node line(String what, String often, String points) {
        Label share = Ui.label(often, "mono", "small"), plus = Ui.label(points, "mono", "small", "dim");
        share.setMinWidth(44);
        plus.setMinWidth(48);
        share.setAlignment(Pos.CENTER_RIGHT);
        plus.setAlignment(Pos.CENTER_RIGHT);
        HBox row = new HBox(6, Ui.label(what), Ui.gap(), share, plus);
        row.setAlignment(Pos.BASELINE_LEFT);
        row.getStyleClass().add("line");
        return row;
    }

    private void keepChecks() { window.setNote("checks", Checks.save(checks)); drawResults(); }
    private Node newCheck() {
        TextField least = small("2", "At least"), percent = small("95", "Of 100 runs");
        ComboBox<Checks.What> what = Ui.combo("What to check", List.of(Checks.What.values()), Checks.What.POINTS, w -> w.label, w -> least.setDisable(w == Checks.What.FINISHES));
        Button add = Ui.button("Add", null, "small-button");
        add.setAccessibleText("Add this check");
        Runnable look = () -> add.setDisable(!whole(least, 0, 1000) || !whole(percent, 1, 100));
        least.textProperty().addListener(o -> look.run());
        percent.textProperty().addListener(o -> look.run());
        add.setOnAction(e -> { checks.add(new Checks.Check(opMode.className(), what.getValue(), Integer.parseInt(least.getText().strip()), Integer.parseInt(percent.getText().strip()))); left.requestFocus(); add.requestFocus(); keepChecks(); });
        HBox first = new HBox(6, Ui.label("At least"), least, what), second = new HBox(6, Ui.label("in"), percent, Ui.label("of 100 runs"), Ui.gap(), add);
        first.setAlignment(Pos.CENTER_LEFT);
        second.setAlignment(Pos.CENTER_LEFT);
        VBox both = new VBox(6, first, second);
        both.getStyleClass().add("new-check");
        return both;
    }
    private static TextField small(String text, String name) { TextField field = new TextField(text); field.setPrefWidth(56); field.setMinWidth(44); field.setAccessibleText(name); return field; }
    private static boolean whole(TextField field, int from, int to) { try { int n = Integer.parseInt(field.getText().strip()); return n >= from && n <= to; } catch (NumberFormatException no) { return false; } }

    private static final Pattern CLASS = Pattern.compile("@Config\\b(?:\\s*\\([^)]*\\))?[\\s\\S]*?\\bclass\\s+(\\w+)"), FIELD = Pattern.compile("\\bpublic\\s+static\\s+(int|long|double|float)\\s+(\\w+)\\s*=\\s*(-?[\\d._]+(?:[eE]-?\\d+)?)[fFLdD]?\\s*;"), PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");
    /** The numbers that can be tuned. They are in the code, so nothing has to run first. */
    private List<Tuned.Value> tunable() {
        Map<String, Tuned.Value> all = new LinkedHashMap<>();
        for (String file : window.files().names()) {
            String code = window.files().editor(file).text();
            Matcher type = CLASS.matcher(code);
            if (!type.find()) continue;
            Matcher in = PACKAGE.matcher(code), field = FIELD.matcher(code);
            String owner = (in.find() ? in.group(1) + "." : "") + type.group(1);
            for (int at = type.end(); field.find(at); at = field.end()) all.put(owner + "." + field.group(2), new Tuned.Value(owner + "." + field.group(2), field.group(1), field.group(3).replace("_", ""), List.of()));
        }
        window.driver().tunable().stream().filter(v -> List.of("int", "long", "double", "float").contains(v.type())).forEach(v -> all.put(v.name(), v));
        return List.copyOf(all.values());
    }
    private void askRange(List<Tuned.Value> can) {
        Popup popup = new Popup(window.root());
        TextField from = new TextField(), to = new TextField(), steps = small("5", "Steps");
        from.setAccessibleText("From");
        to.setAccessibleText("To");
        Consumer<Tuned.Value> usual = v -> { double now = Double.parseDouble(v.text()); from.setText(new Range(v, now == 0 ? -1 : now * 0.8, 0, 2).at(0)); to.setText(new Range(v, now == 0 ? 1 : now * 1.2, 0, 2).at(0)); };
        ComboBox<Tuned.Value> value = Ui.combo("Value", can, can.get(0), v -> v.name().replaceAll(".*\\.(\\w+\\.\\w+)$", "$1"), usual);
        usual.accept(can.get(0));
        Label wrong = Ui.label("", "problem-text");
        Button add = Ui.button("Add", null, "primary");
        add.setOnAction(e -> {
            try {
                Range r = new Range(value.getValue(), Double.parseDouble(from.getText().strip()), Double.parseDouble(to.getText().strip()), Integer.parseInt(steps.getText().strip()));
                int batches = ranges.stream().mapToInt(Range::steps).reduce(1, (a, b) -> a * b) * r.steps;
                if (!Double.isFinite(r.from) || !Double.isFinite(r.to) || r.steps < 2) wrong.setText("Use two numbers and at least 2 steps.");
                else if (batches > MOST_BATCHES) wrong.setText("That is " + batches + " combinations. The most is " + MOST_BATCHES + ".");
                else { ranges.add(r); popup.close(); drawResults(); }
            } catch (NumberFormatException no) { wrong.setText("Use two numbers and at least 2 steps."); }
        });
        HBox numbers = new HBox(8, Ui.label("From"), from, Ui.label("to"), to, Ui.label("in"), steps, Ui.label("steps")), buttons = new HBox(12, add, Ui.button("Cancel", popup::close, "glass"));
        from.setPrefWidth(100);
        to.setPrefWidth(100);
        numbers.setAlignment(Pos.CENTER_LEFT);
        popup.show(from, Ui.label("Try values", "title"), value, numbers, wrong, buttons);
    }
    private void useValues() {
        for (Map.Entry<String, String> e : shown.values.entrySet()) {
            Tuned.Value v = tunable().stream().filter(t -> t.name().equals(e.getKey())).findFirst().orElse(null);
            if (v == null) continue;
            for (String file : window.files().names()) { String next = TuneBack.apply(window.files().editor(file).text(), v, e.getValue()); if (next != null) { window.files().editor(file).goBackTo(next); break; } }
        }
        progress.setText("The values are in your code now.");
    }

    private void drawDetail() {
        detail.getChildren().clear();
        Ui.show(detail, chosen != null);
        if (chosen == null) return;
        Run r = chosen;
        for (String line : r.lines()) { String[] w = line.split("\t"); detail.getChildren().add(Ui.label(w[0] + (w[1].equals("1") ? "" : " \u00d7 " + w[1]) + "  +" + w[2], "small")); }
        Variation v = Variation.number(r.seed(), Variation.Amount.USUAL);
        detail.getChildren().add(Ui.label(String.format(Locale.ROOT, "Battery %+.0f%%, grip %+.0f%%, start %.1f cm and %.1f\u00b0 off", (v.battery() - 1) * 100, (v.grip() - 1) * 100, 100 * Math.hypot(v.forward(), v.left()), Math.abs(Math.toDegrees(v.turned()))), "dim", "small"));
        if (r.crashed()) {
            detail.getChildren().add(Ui.label(r.message(), "problem-text", "small"));
            if (r.line() > 0) detail.getChildren().add(Ui.button("Go to line " + r.line(), () -> window.openLine(r.file(), r.line()), "link", "small"));
        }
        detail.getChildren().add(Ui.button("Watch this run", () -> watch(r), "small-button", "go"));
    }

    private double scale, mapX, mapY;
    private boolean fails(Run run) { return run.crashed() || ran != null && checks.stream().anyMatch(c -> c.opMode().equals(ran.className()) && !c.passes(run)); }
    private void drawMap() {
        GraphicsContext g = map.getGraphicsContext2D();
        double w = map.getWidth(), h = map.getHeight(), size = window.driver().place().field().size;
        g.clearRect(0, 0, w, h);
        scale = Math.min(w, h - 26) * 0.96 / size;
        if (scale <= 0) return;
        mapX = (w - size * scale) / 2;
        mapY = (h - 26 - size * scale) / 2;
        boolean dark = look == Look.DARK;
        Color edge = dark ? Color.gray(1, 0.3) : Color.gray(0, 0.3), faint = dark ? Color.gray(1, 0.07) : Color.gray(0, 0.07), ink = dark ? Color.web("#eceee9") : Color.web("#262b33"), good = dark ? Color.web("#4a9bf0") : Color.web("#1f77d0"), bad = dark ? Color.web("#f07a52") : Color.web("#bd4826");
        g.setLineWidth(1);
        g.setStroke(faint);
        for (int i = 1; i < 6; i++) { double at = size * scale * i / 6; g.strokeLine(mapX + at, mapY, mapX + at, mapY + size * scale); g.strokeLine(mapX, mapY + at, mapX + size * scale, mapY + at); }
        g.setStroke(edge);
        g.strokeRect(mapX, mapY, size * scale, size * scale);
        if (window.driver().place().field() == Field.BIOBUZZ) {
            double in = Sizes.INCH * scale;
            g.strokeRect(x(size / 2) - Sizes.FRAME_X / 2 * in, y(size / 2) - Sizes.FRAME_Y / 2 * in, Sizes.FRAME_X * in, Sizes.FRAME_Y * in);
            for (int i = 0; i < 4; i++) { double[] at = FieldBuilder.flower(i, false); double r = Sizes.FLOWER_OUTSIDE / 2 * in; g.strokeOval(x(FieldBuilder.metres(at[0])) - r, y(FieldBuilder.metres(at[1])) - r, 2 * r, 2 * r); }
        }
        List<Run> runs = shown == null ? List.of() : shown.runs;
        g.setGlobalAlpha(Math.max(0.05, Math.min(0.5, 12.0 / Math.max(1, runs.size()))));
        g.setLineWidth(1.5);
        for (Run r : runs) { g.setStroke(fails(r) ? bad : good); path(g, r.path()); }
        g.setGlobalAlpha(0.85);
        for (Run r : runs) { if (!fails(r)) { g.setFill(good); g.fillOval(x(r.x()) - 3.5, y(r.y()) - 3.5, 7, 7); } }
        for (Run r : runs) if (fails(r)) { g.setStroke(bad); g.setLineWidth(2); double x = x(r.x()), y = y(r.y()); g.strokeLine(x - 4, y - 4, x + 4, y + 4); g.strokeLine(x + 4, y - 4, x - 4, y + 4); }
        g.setGlobalAlpha(1);
        if (chosen != null) { g.setStroke(ink); g.setLineWidth(2.5); path(g, chosen.path()); g.strokeOval(x(chosen.x()) - 7, y(chosen.y()) - 7, 14, 14); }
        if (runs.isEmpty()) return;
        g.setFont(Font.font("Atkinson Hyperlegible Next", 13));
        g.setTextAlign(TextAlignment.LEFT);
        double y = h - 10;
        boolean some = runs.stream().anyMatch(this::fails);
        g.setFill(good);
        g.fillOval(14, y - 8, 7, 7);
        g.setFill(ink);
        g.fillText(some ? "Ended well" : "Where the robot ended", 28, y);
        if (some) { g.setStroke(bad); g.setLineWidth(2); g.strokeLine(114, y - 9, 122, y - 1); g.strokeLine(122, y - 9, 114, y - 1); g.fillText("Crashed or failed a check", 130, y); }
    }
    private double x(double metres) { return mapX + metres * scale; }
    private double y(double metres) { return mapY + (window.driver().place().field().size - metres) * scale; }
    private void path(GraphicsContext g, float[] path) { if (path.length < 4) return; g.beginPath(); g.moveTo(x(path[0]), y(path[1])); for (int i = 2; i + 1 < path.length; i += 2) g.lineTo(x(path[i]), y(path[i + 1])); g.stroke(); }
    private void pick(double px, double py) {
        if (shown == null) return;
        Run nearest = shown.runs.stream().min(Comparator.comparingDouble(r -> Math.hypot(x(r.x()) - px, y(r.y()) - py))).orElse(null);
        if (nearest == null || Math.hypot(x(nearest.x()) - px, y(nearest.y()) - py) > 14) return;
        list.getSelectionModel().select(nearest);
        list.scrollTo(nearest);
    }

    /** How many runs got how many points. */
    private void drawBars(List<Run> runs) {
        GraphicsContext g = bars.getGraphicsContext2D();
        double w = bars.getWidth(), h = bars.getHeight();
        g.clearRect(0, 0, w, h);
        if (runs.isEmpty() || w < 120 || h < 70) return;
        int least = Math.max(0, runs.stream().mapToInt(Run::points).min().orElse(0) - 2), most = Math.max(1, runs.stream().mapToInt(Run::points).max().orElse(0)) - least, wide = Math.max(1, (int) Math.ceil((most + 1) / Math.max(4, Math.min(30, (w - 40) / 26))));
        int[] amount = new int[most / wide + 1];
        for (Run r : runs) amount[Math.max(0, r.points() - least) / wide]++;
        int tallest = java.util.Arrays.stream(amount).max().orElse(1);
        boolean dark = look == Look.DARK;
        Color ink = dark ? Color.web("#c3c8d2") : Color.web("#4c5364"), dim = dark ? Color.web("#a9b1b9") : Color.web("#5b6270");
        double each = Math.min(70, (w - 40) / amount.length), left = (w - each * amount.length) / 2, room = h - 62;
        g.setFont(Font.font("Atkinson Hyperlegible Next", 12));
        g.setTextAlign(TextAlignment.CENTER);
        for (int i = 0; i < amount.length; i++) {
            double tall = room * amount[i] / tallest, x = left + i * each;
            g.setFill(dark ? Color.web("#4a9bf0") : Color.web("#1f77d0"));
            if (amount[i] > 0) { tall = Math.max(2, tall); g.fillRoundRect(x + 1, h - 38 - tall, each - 2, tall, Math.min(8, tall), Math.min(8, tall)); g.setFill(ink); g.fillText(String.valueOf(amount[i]), x + each / 2, h - 42 - tall); }
            g.setFill(dim);
            if (wide == 1 || each > 44 || i % 2 == 0) g.fillText(wide == 1 ? String.valueOf(least + i) : least + i * wide + "\u2013" + (least + i * wide + wide - 1), x + each / 2, h - 23);
        }
        g.setStroke(dark ? Color.gray(1, 0.2) : Color.gray(0, 0.2));
        g.setLineWidth(1);
        g.strokeLine(left, h - 37.5, left + each * amount.length, h - 37.5);
        g.setFill(dim);
        g.fillText("Points", w / 2, h - 7);
    }
}
