package rookieroute.app;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import rookieroute.logs.LogFile;
import rookieroute.logs.LogFile.Reading;

/** A log from the real robot: where it drove, as a see-through robot beside the simulated one, and its numbers beside the simulator's. */
final class LogsView extends BorderPane {
    private static final String SIMULATED = "Simulator: ", NONE = "None";
    private enum Unit { INCHES("inches", 0.0254), METRES("meters", 1), MILLIMETRES("millimeters", 0.001), CENTIMETRES("centimeters", 0.01); final String label; final double metres; Unit(String label, double metres) { this.label = label; this.metres = metres; } }

    private final Driver driver;
    private final Supplier<Window> owner;
    private final VBox side = new VBox();
    private final StackPane place = new StackPane();
    private final GraphPanel graph = new GraphPanel();
    private final Slider time = new Slider(0, 1, 0);
    private final Label now = Ui.label("0.0 s", "mono", "small");
    private final Button play = Ui.tool(Ui.RUN, "Play", null, () -> setPlaying(!isPlaying()));
    private final SplitPane both;
    private final HBox below = new HBox(8);
    private LogFile log;
    private Reading reading;
    /** How much later than the log the simulated run begins. */
    private double shift;
    private boolean playing, moving;
    private Past shiftedFor;

    LogsView(StackPane root, Driver driver, Supplier<Window> owner) {
        this.driver = driver;
        this.owner = owner;
        side.getStyleClass().add("properties");
        time.setAccessibleText("Time in the log");
        time.valueProperty().addListener((o, was, is) -> { if (!moving) setPlaying(false); });
        HBox.setHgrow(time, Priority.ALWAYS);
        now.setMinWidth(64);
        now.setAlignment(Pos.CENTER_RIGHT);
        below.getChildren().addAll(play, time, now);
        below.setAlignment(Pos.CENTER_LEFT);
        below.getStyleClass().add("timeline");
        graph.onPick(t -> { setPlaying(false); setTime(t); });
        place.setMinSize(0, 0);
        VBox middle = new VBox(place, below);
        VBox.setVgrow(place, Priority.ALWAYS);
        middle.setMinHeight(0);
        both = new SplitPane(middle);
        both.setOrientation(Orientation.VERTICAL);
        var scroll = Ui.scroll(side);
        scroll.setMinWidth(230);
        scroll.getStyleClass().add("side-panel");
        SplitPane all = new SplitPane(scroll, both);
        all.setDividerPositions(0.22);
        SplitPane.setResizableWithParent(scroll, false);
        setCenter(all);
        setMinSize(0, 0);
        setOnDragOver(e -> { if (e.getDragboard().hasFiles()) e.acceptTransferModes(TransferMode.COPY); e.consume(); });
        setOnDragDropped(e -> { if (e.getDragboard().hasFiles()) open(e.getDragboard().getFiles().get(0)); e.setDropCompleted(true); e.consume(); });
        draw(null);
    }
    /** The one field there is, in this view for now. */
    Node with(FieldView field) { place.getChildren().setAll(field); return this; }
    void setLook(Look look) { graph.setLook(look); }

    private void ask() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open a log");
        chooser.getExtensionFilters().setAll(new FileChooser.ExtensionFilter("Logs", "*.wpilog", "*.rlog", "*.csv", "*.txt"), new FileChooser.ExtensionFilter("All files", "*.*"));
        File file = chooser.showOpenDialog(owner.get());
        if (file != null) open(file);
    }
    /** Reading can take a while, so it never holds up the window. */
    void open(File file) {
        draw("Opening " + file.getName());
        Thread reader = new Thread(() -> {
            LogFile found = null;
            String wrong = null;
            try { found = LogFile.read(file.toPath()); } catch (IOException | RuntimeException | OutOfMemoryError e) { wrong = file.getName() + " could not be read. " + (e instanceof IOException && e.getMessage() != null ? e.getMessage() + "." : "It may be damaged."); }
            LogFile opened = found;
            String problem = wrong;
            Platform.runLater(() -> { if (opened != null) use(opened); draw(problem); });
        }, "log-reader");
        reader.setDaemon(true);
        reader.start();
    }
    void use(LogFile next) {
        for (String name : graph.chosen()) graph.choose(name, false);
        log = next;
        reading = log.guess();
        time.setMax(Math.max(0.1, log.seconds()));
        setTime(0);
        line();
        draw(null);
    }
    LogFile log() { return log; }

    /** Makes both robots begin to move at the same moment. */
    private void line() {
        shiftedFor = driver.past();
        shift = 0;
        if (log == null || reading == null || driver.past().isEmpty()) return;
        var first = driver.past().first().field().robot();
        double moves = driver.past().moments().stream().filter(m -> Math.hypot(m.field().robot().x() - first.x(), m.field().robot().y() - first.y()) > 0.02).mapToDouble(Past.Moment::seconds).findFirst().orElse(driver.past().first().seconds());
        shift = Math.round(100 * (log.firstMove(reading) - moves)) / 100.0;
    }

    private void draw(String said) {
        side.getChildren().setAll(Ui.label("Logs", "title"), Ui.button("Open a log", this::ask, "small-button", "go"));
        if (said != null) side.getChildren().add(Ui.label(said, log == null || !said.startsWith("Opening") ? "problem-text" : "soft"));
        Ui.show(below, log != null);
        if (log != null && both.getItems().size() == 1) { both.getItems().add(graph); both.setDividerPositions(0.62); }
        if (log == null) { side.getChildren().add(Ui.label("WPILOG, RLOG and CSV files open here, also by dropping one on this page.", "soft")); return; }
        side.getChildren().add(Ui.label(log.name(), "mono", "small"));
        if (log.wasCut()) side.getChildren().add(Ui.label("The end of this file is missing. Everything before it is here.", "soft", "small"));
        List<String> names = new ArrayList<>(log.columns().values().stream().filter(LogFile.Column::isNumber).map(LogFile.Column::name).toList());
        names.add(0, NONE);
        Reading r = reading == null ? new Reading(null, null, null, Unit.INCHES.metres, false, 0, false) : reading;
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        int row = 0;
        grid.addRow(row++, Ui.label("x", "soft"), column("Column for x", names, r.x(), n -> read(new Reading(n, r.y(), r.heading(), r.unit(), r.fromMiddle(), r.quarterTurns(), r.degrees()))));
        grid.addRow(row++, Ui.label("y", "soft"), column("Column for y", names, r.y(), n -> read(new Reading(r.x(), n, r.heading(), r.unit(), r.fromMiddle(), r.quarterTurns(), r.degrees()))));
        grid.addRow(row++, Ui.label("Heading", "soft"), column("Column for heading", names, r.heading(), n -> read(new Reading(r.x(), r.y(), n, r.unit(), r.fromMiddle(), r.quarterTurns(), r.degrees()))));
        Unit unit = java.util.Arrays.stream(Unit.values()).filter(u -> Math.abs(u.metres - r.unit()) < 1e-9).findFirst().orElse(Unit.INCHES);
        grid.addRow(row++, Ui.label("Unit", "soft"), Ui.combo("Unit", List.of(Unit.values()), unit, u -> u.label, u -> read(new Reading(r.x(), r.y(), r.heading(), u.metres, r.fromMiddle(), r.quarterTurns(), r.degrees()))));
        grid.addRow(row++, Ui.label("Angles", "soft"), Ui.segments(List.of(true, false), d -> d ? "degrees" : "radians", r.degrees(), d -> read(new Reading(r.x(), r.y(), r.heading(), r.unit(), r.fromMiddle(), r.quarterTurns(), d))));
        grid.addRow(row++, Ui.label("Counted from", "soft"), Ui.segments(List.of(true, false), m -> m ? "middle" : "corner", r.fromMiddle(), m -> read(new Reading(r.x(), r.y(), r.heading(), r.unit(), m, r.quarterTurns(), r.degrees()))));
        grid.addRow(row++, Ui.label("Turned", "soft"), Ui.segments(List.of(0, 1, 2, 3), q -> q * 90 + "\u00b0", Math.floorMod(r.quarterTurns(), 4), q -> read(new Reading(r.x(), r.y(), r.heading(), r.unit(), r.fromMiddle(), q, r.degrees()))));
        side.getChildren().addAll(Ui.label("Where the robot was", "heading", "group"), grid);
        if (driver.past().isEmpty()) { side.getChildren().add(Ui.label("Run your program in Drive, and it is here beside the log.", "soft", "small")); return; }
        TextField starts = new TextField(LogFile.number(shift));
        starts.setPrefWidth(80);
        starts.setAccessibleText("Seconds the simulated run is moved");
        starts.setOnAction(e -> { try { double v = Double.parseDouble(starts.getText().strip()); if (Double.isFinite(v)) shift = v; } catch (NumberFormatException no) { /* goes back */ } starts.setText(LogFile.number(shift)); });
        HBox move = new HBox(8, Ui.label("Move by", "soft"), starts, Ui.label("s", "dim"), Ui.button("Line up the starts", () -> { line(); draw(null); }, "link", "small"));
        move.setAlignment(Pos.CENTER_LEFT);
        side.getChildren().addAll(Ui.label("The simulated run", "heading", "group"), move);
    }
    private static ComboBox<String> column(String name, List<String> all, String now, Consumer<String> set) { ComboBox<String> box = Ui.combo(name, all, now == null ? NONE : now, n -> n, n -> set.accept(n.equals(NONE) ? null : n)); box.setMaxWidth(190); return box; }
    private void read(Reading next) { reading = next; Platform.runLater(() -> draw(null)); }

    private boolean isPlaying() { return playing; }
    private void setPlaying(boolean on) {
        if (on == playing) return;
        if (on && time.getValue() >= time.getMax() - 0.01) setTime(0);
        playing = on;
        play.setGraphic(Ui.icon(on ? Ui.PAUSE : Ui.RUN, "tool-icon", 0.75));
        play.setAccessibleText(on ? "Pause" : "Play");
    }
    private void setTime(double t) { moving = true; time.setValue(t); moving = false; }

    /** Call every frame while this is open. */
    void tick(FieldView field, double seconds) {
        Past past = driver.past();
        if (past != shiftedFor) { line(); draw(null); }
        if (playing) { setTime(Math.min(time.getMax(), time.getValue() + seconds)); if (time.getValue() >= time.getMax()) setPlaying(false); }
        double t = time.getValue();
        boolean simulated = !past.isEmpty();
        field.show(simulated ? past.at(t - shift).field() : driver.field(), seconds);
        field.draw(null);
        field.showGhost(log == null || reading == null || reading.x() == null || reading.y() == null ? null : log.placeAt(reading, t, driver.place().field().size));
        String text = String.format(java.util.Locale.ROOT, "%.1f s", t);
        if (!now.getText().equals(text)) now.setText(text);
        if (log == null) return;
        graph.show(new GraphPanel.Source() {
            @Override public Collection<String> names() {
                List<String> all = new ArrayList<>(log.columns().values().stream().filter(LogFile.Column::isNumber).map(LogFile.Column::name).toList());
                if (simulated) past.names().forEach(n -> all.add(SIMULATED + n));
                return all;
            }
            @Override public double value(String name, double at) {
                if (name.startsWith(SIMULATED) && log.column(name) == null) {
                    if (!simulated || at - shift < past.first().seconds() || at - shift > past.last().seconds()) return Double.NaN;
                    Double v = past.at(at - shift).numbers().get(name.substring(SIMULATED.length()));
                    return v == null ? Double.NaN : v;
                }
                LogFile.Column column = log.column(name);
                return column == null ? Double.NaN : column.valueAt(at);
            }
            @Override public double from() { return 0; }
            @Override public double to() { return Math.max(0.1, log.seconds()); }
        }, false, t);
    }
}
