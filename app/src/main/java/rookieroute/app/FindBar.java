package rookieroute.app;

import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Find and replace, above the code of the open file. */
final class FindBar extends VBox {
    private final Supplier<Editor> editor;
    private final TextField what = new TextField(), with = new TextField();
    private final Label count = Ui.label("", "soft", "small");
    private final ToggleButton exact = new ToggleButton("Aa");
    private final HBox replacing;
    private final Button replace = Ui.button("Replace", () -> open().replaceFound(with()), "find-button"), replaceAll = Ui.button("Replace all", () -> open().replaceAllFound(with()), "find-button");
    private final Button before = icon(Ui.UP, "Previous match", "Shift + Enter", () -> open().findNext(-1)), after = icon(Ui.DOWN, "Next match", "Enter", () -> open().findNext(1));

    FindBar(Supplier<Editor> editor) {
        this.editor = editor;
        what.setPromptText("Find");
        what.setAccessibleText("Find");
        with.setPromptText("Replace with");
        with.setAccessibleText("Replace with");
        exact.getStyleClass().setAll("button", "find-button");
        exact.setAccessibleText("Match capital letters");
        exact.setTooltip(new Tooltip("Match capital letters"));
        exact.setMinWidth(USE_PREF_SIZE);
        count.setMinWidth(76);
        count.setWrapText(false);
        for (TextField field : new TextField[] {what, with}) { HBox.setHgrow(field, Priority.ALWAYS); field.setMinWidth(80); field.setMaxWidth(340); }
        Button close = icon(Ui.CROSS, "Close find", "Esc", this::close);
        HBox finding = new HBox(6, what, count, before, after, exact, Ui.gap(), close);
        replacing = new HBox(6, with, replace, replaceAll);
        finding.setAlignment(Pos.CENTER_LEFT);
        replacing.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(finding, replacing);
        getStyleClass().add("find-bar");
        what.textProperty().addListener((o, was, is) -> { look(); if (isVisible()) open().findNext(0); });
        exact.setOnAction(e -> { look(); open().findNext(0); });
        addEventFilter(KeyEvent.KEY_PRESSED, this::pressed);
        Ui.show(this, false);
    }

    private static Button icon(String path, String name, String key, Runnable action) {
        Button button = Ui.button(null, action, "tool");
        button.setGraphic(Ui.icon(path, "tool-icon", 1));
        button.setAccessibleText(name);
        button.setTooltip(new Tooltip(name + " (" + key + ")"));
        return button;
    }

    private Editor open() { return editor.get(); }
    private String with() { return with.getText(); }
    boolean isOpen() { return isVisible(); }

    /** Opens it, looking for what is selected. What is being typed here already stays. */
    void open(boolean replaces) {
        String selected = isOpen() && getScene().getFocusOwner() instanceof TextField ? "" : open().selected();
        Ui.show(replacing, replaces);
        Ui.show(this, true);
        if (!selected.isEmpty() && !selected.contains("\n")) what.setText(selected);
        look();
        what.requestFocus();
        what.selectAll();
    }

    void close() {
        if (!isVisible()) return;
        Ui.show(this, false);
        if (open() == null) return;
        look();
        open().focus();
    }

    /** Marks the matches in the open file. Call it when another file is opened too. */
    void look() { if (open() != null) open().find(isVisible() ? what.getText() : "", exact.isSelected(), this::count); }

    void next(int way) { if (isVisible()) open().findNext(way); else open(false); }

    private void count() {
        int all = open().found(), now = open().foundNow();
        count.setText(what.getText().isEmpty() ? "" : all == 0 ? "No matches" : now == 0 ? all + (all == 1 ? " match" : " matches") : now + " of " + all);
        for (Button button : new Button[] {before, after, replace, replaceAll}) button.setDisable(all == 0);
    }

    private void pressed(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE) close();
        else if (e.getCode() == KeyCode.ENTER && e.getTarget() == what) open().findNext(e.isShiftDown() ? -1 : 1);
        else if (e.getCode() == KeyCode.ENTER && e.getTarget() == with) open().replaceFound(with());
        else return;
        e.consume();
    }
}
