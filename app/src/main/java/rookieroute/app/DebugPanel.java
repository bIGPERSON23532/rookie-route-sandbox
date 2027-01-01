package rookieroute.app;

import java.util.List;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rookieroute.sim.Debugger;

/** A stopped program: where it is, what its variables are, and going on step by step. */
final class DebugPanel extends VBox {
    private final Driver driver;
    private final StackPane root;
    private final Consumer<Debugger.Frame> show;
    private final Label state = Ui.label("", "dim", "small");
    private final CheckBox crash = new CheckBox("Stop when it crashes");
    private final Button go = Ui.tool(Ui.RESUME, "Go on", "F9", () -> resume()), over = Ui.tool(Ui.OVER, "Step over", "F8", () -> step(Debugger::stepOver)), into = Ui.tool(Ui.INTO, "Step into", "F7", () -> step(Debugger::stepInto)),
            out = Ui.tool(Ui.OUT, "Step out", "Shift + F8", () -> step(Debugger::stepOut)), hold = Ui.tool(Ui.PAUSE, "Stop at the next line", null, this::holdHere);
    private final VBox frames = new VBox();
    private final TreeView<Row> variables = new TreeView<>(new TreeItem<>());
    private final TextField ask = new TextField();
    private int frame;

    /** A variable, or a text in its place. */
    private record Row(Debugger.Variable variable, String text) {}

    DebugPanel(Driver driver, StackPane root, Consumer<Debugger.Frame> show, Consumer<Boolean> stopsOnCrash) {
        this.driver = driver;
        this.root = root;
        this.show = show;
        crash.setOnAction(e -> stopsOnCrash.accept(crash.isSelected()));
        HBox bar = new HBox(2, go, over, into, out, hold, state, Ui.gap(), crash);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("bar");
        HBox.setMargin(state, new javafx.geometry.Insets(0, 0, 0, 8));
        frames.getStyleClass().add("rows");
        var calls = Ui.scroll(frames);
        calls.setPrefWidth(250);
        calls.setMinWidth(120);
        variables.setShowRoot(false);
        variables.getStyleClass().add("variables");
        variables.setCellFactory(tree -> new TreeCell<>() {
            @Override protected void updateItem(Row row, boolean empty) {
                super.updateItem(row, empty);
                setText(empty || row == null ? null : row.variable == null ? row.text : row.variable.name + " = " + row.variable.text);
                setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !isEmpty() && getItem().variable != null && getItem().variable.canChange()) change(getItem().variable); });
            }
        });
        ask.getStyleClass().add("expression");
        ask.setPromptText("Any expression, such as power * 2");
        ask.setAccessibleText("Expression");
        ask.setOnAction(e -> evaluate());
        VBox right = new VBox(variables, ask);
        VBox.setVgrow(variables, Priority.ALWAYS);
        variables.setMinHeight(0);
        variables.setPrefHeight(100);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox both = new HBox(calls, right);
        both.setMinHeight(0);
        VBox.setVgrow(both, Priority.ALWAYS);
        getChildren().addAll(bar, both);
        draw();
    }
    private void holdHere() { if (driver.debugger() != null) driver.debugger().pause(); }
    boolean stopsOnCrash() { return crash.isSelected(); }

    void resume() { if (driver.stopped() != null) driver.pause(false); }
    private void step(Consumer<Debugger> how) { if (driver.stopped() != null) how.accept(driver.debugger()); }
    /** The keys Android Studio has for stepping. True if it was one of them and the program is stopped. */
    boolean pressed(javafx.scene.input.KeyEvent e) {
        if (driver.stopped() == null || e.isControlDown() || e.isAltDown()) return false;
        switch (e.getCode()) {
            case F9 -> resume();
            case F7 -> step(Debugger::stepInto);
            case F8 -> step(e.isShiftDown() ? Debugger::stepOut : Debugger::stepOver);
            default -> { return false; }
        }
        return true;
    }

    /** Call when the program stops, goes on or ends. */
    void draw() {
        Debugger.Stop stop = driver.stopped();
        for (Button b : List.of(go, over, into, out)) b.setDisable(stop == null);
        hold.setDisable(stop != null || driver.debugger() == null || !driver.isBusy());
        state.setText(stop != null ? stop.error() == null || stop.error().isEmpty() ? "Stopped" : stop.error() : driver.debugger() != null ? "Running" : "Click beside a line number to stop there");
        frames.getChildren().clear();
        variables.getRoot().getChildren().clear();
        ask.setDisable(stop == null);
        if (stop == null) return;
        for (Debugger.Frame f : stop.frames()) {
            Button row = CodeTools.row(f.method() + (f.method().startsWith("new ") ? "" : "()"), CodeFiles.simple(f.file()) + (f.line() > 0 ? ":" + f.line() : ""), () -> choose(f));
            frames.getChildren().add(row);
        }
        if (!stop.frames().isEmpty()) choose(stop.frames().get(0));
    }
    private void choose(Debugger.Frame f) {
        frame = f.index();
        var all = driver.stopped().frames();
        for (int i = 0; i < all.size(); i++) Ui.choose(frames.getChildren().get(i), all.get(i) == f);
        show.accept(f);
        refresh();
    }
    private void refresh() {
        Debugger of = driver.debugger();
        int at = frame;
        if (of != null) of.variables(at, found -> Platform.runLater(() -> { if (of == driver.debugger() && driver.stopped() != null && at == frame) variables.getRoot().getChildren().setAll(found.stream().map(v -> item(of, v)).toList()); }));
    }
    private TreeItem<Row> item(Debugger of, Debugger.Variable v) {
        TreeItem<Row> item = new TreeItem<>(new Row(v, ""));
        if (!v.hasInside()) return item;
        item.getChildren().add(new TreeItem<>(new Row(null, "")));
        item.expandedProperty().addListener((o, was, is) -> { if (is && item.getChildren().size() == 1 && item.getChildren().get(0).getValue().variable == null) of.inside(v, found -> Platform.runLater(() -> item.getChildren().setAll(found.stream().map(i -> item(of, i)).toList()))); });
        return item;
    }
    private void change(Debugger.Variable v) {
        Debugger of = driver.debugger();
        if (of == null) return;
        Popup.askName(root, "Change " + v.name, "New value", v.text, "Change", text -> text.isEmpty() ? "Type a value." : null, text -> of.change(v, frame, text, problem -> Platform.runLater(() -> { if (problem != null) state.setText(problem); else refresh(); })));
    }
    private void evaluate() {
        Debugger of = driver.debugger();
        String text = ask.getText().strip();
        if (of == null || text.isEmpty()) return;
        of.evaluate(frame, text, answer -> Platform.runLater(() -> {
            TreeItem<Row> item = answer.error() != null ? new TreeItem<>(new Row(null, text + ": " + answer.error())) : item(of, answer.variable());
            variables.getRoot().getChildren().add(0, item);
            variables.scrollTo(0);
        }));
    }
}
