package rookieroute.app;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import rookieroute.game.Match;

/** The run as a line to go back along, with what happened marked on it. Looking back works while the robot is paused or stopped. */
final class Timeline extends HBox {
    private static final List<Double> SPEEDS = List.of(0.1, 0.25, 0.5, 1.0, 2.0, 4.0);
    private final Driver driver;
    private final Canvas canvas = new Canvas();
    private final Pane line = new Pane(canvas);
    private final Label time = Ui.label("0.0 s", "mono", "small");
    private final Button pause = Ui.tool(Ui.PAUSE, "Pause", "P", () -> togglePause()), live = Ui.button("Back to now", () -> lookAt(-1), "small-button"), save;
    private final ComboBox<Double> speed = new ComboBox<>();
    private Look look = Look.DARK;
    /** The time that is looked at, or -1 for now. */
    private double at = -1;
    private Past of;

    Timeline(Driver driver, Runnable saveLog) {
        this.driver = driver;
        save = Ui.tool(Ui.KEEP, "Save this run as a log", null, saveLog);
        speed.getItems().setAll(SPEEDS);
        speed.setValue(1.0);
        speed.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Double d) { return d == null ? "" : (d == Math.rint(d) ? String.valueOf(d.intValue()) : String.valueOf(d)) + "\u00d7"; }
            @Override public Double fromString(String s) { return 1.0; }
        });
        speed.setAccessibleText("Speed");
        speed.setTooltip(new javafx.scene.control.Tooltip("Speed"));
        speed.setFocusTraversable(false);
        speed.setOnAction(e -> driver.setSpeed(speed.getValue()));
        canvas.widthProperty().bind(line.widthProperty());
        canvas.heightProperty().bind(line.heightProperty());
        line.setMinWidth(0);
        line.setFocusTraversable(true);
        line.setAccessibleText("Timeline");
        line.getStyleClass().add("timeline-line");
        HBox.setHgrow(line, Priority.ALWAYS);
        line.setOnMousePressed(e -> { line.requestFocus(); drag(e.getX()); });
        line.setOnMouseDragged(e -> drag(e.getX()));
        line.setOnKeyPressed(e -> {
            if (!mayLook() || e.getCode() != KeyCode.LEFT && e.getCode() != KeyCode.RIGHT) return;
            lookAt(Math.max(driver.past().first().seconds(), (at < 0 ? driver.past().last().seconds() : at) + (e.getCode() == KeyCode.LEFT ? -1 : 1) * (e.isShiftDown() ? 1 : Past.EVERY)));
            e.consume();
        });
        time.setMinWidth(64);
        time.setAlignment(Pos.CENTER_RIGHT);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("timeline");
        getChildren().addAll(pause, speed, line, time, live, save);
    }
    void setLook(Look next) { look = next; }
    void togglePause() { if (driver.isBusy()) driver.pause(!driver.isPaused()); }

    boolean mayLook() { return !driver.past().isEmpty() && (!driver.isBusy() || driver.isPaused()); }
    private void drag(double x) {
        if (driver.past().isEmpty()) return;
        if (driver.isBusy() && !driver.isPaused()) driver.pause(true);
        Past past = driver.past();
        lookAt(past.first().seconds() + Math.max(0, Math.min(1, x / Math.max(1, line.getWidth()))) * (past.last().seconds() - past.first().seconds()));
    }
    void lookAt(double seconds) { at = seconds < 0 || !mayLook() || seconds >= driver.past().last().seconds() ? -1 : seconds; }
    double at() { return at; }
    /** The moment that is looked at, or null for now. */
    Past.Moment looking() { if (at >= 0 && (!mayLook() || of != driver.past())) at = -1; of = driver.past(); return at < 0 ? null : of.at(at); }

    /** Call every frame. */
    void update() {
        Past past = driver.past();
        boolean busy = driver.isBusy(), paused = driver.isPaused();
        if (pause.isDisabled() == busy) pause.setDisable(!busy);
        if (!Boolean.valueOf(paused).equals(pause.getUserData())) { pause.setUserData(paused); pause.setGraphic(Ui.icon(paused ? Ui.RUN : Ui.PAUSE, "tool-icon", 0.75)); pause.setAccessibleText(paused ? "Go on" : "Pause"); }
        if (live.isVisible() != at >= 0) Ui.show(live, at >= 0);
        if (save.isDisabled() != past.isEmpty()) save.setDisable(past.isEmpty());
        double w = canvas.getWidth(), h = canvas.getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        Color track = look == Look.DARK ? Color.web("#3c434e") : Color.web("#cdd2de"), ink = look == Look.DARK ? Color.web("#eceee9") : Color.web("#262b33");
        g.setFill(track);
        g.fillRoundRect(0, h / 2 - 3, w, 6, 6, 6);
        String text = "0.0 s";
        if (!past.isEmpty()) {
            double from = past.first().seconds(), to = Math.max(from + 0.1, past.last().seconds()), now = at < 0 ? past.last().seconds() : at;
            double x = w * (now - from) / (to - from);
            g.setFill(Look.RED);
            g.fillRoundRect(0, h / 2 - 3, Math.max(6, x), 6, 6, 6);
            var match = past.last().field().match();
            if (match != null && past.started() >= 0) {
                // The MATCH's clock may have begun before this program
                Past.Moment begun = past.at(past.started() + 0.1);
                double shift = begun.seconds() - begun.field().match().time();
                for (Match.Event e : match.events()) {
                    double t = e.seconds() + shift;
                    if (t < from || t > to) continue;
                    g.setFill(e.rule() != null ? Color.web("#e8a020") : e.points() > 0 ? MatchField.BLUE : ink);
                    g.fillRect(Math.min(w - 2, w * (t - from) / (to - from)), h / 2 - 8, 2, 16);
                }
            }
            g.setFill(ink);
            g.fillOval(Math.max(0, Math.min(w - 12, x - 6)), h / 2 - 6, 12, 12);
            text = String.format(java.util.Locale.ROOT, "%.1f s", past.started() < 0 ? now - from : now - past.started());
        }
        if (!time.getText().equals(text)) time.setText(text);
    }
}
