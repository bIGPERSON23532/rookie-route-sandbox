package rookieroute.app;

import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** A card over the darkened window. Escape or a click beside it closes it. */
final class Popup {
    private final StackPane root;
    private final StackPane cover = new StackPane();

    /** Asked first when Escape is pressed. True means it was for something inside the card. */
    private BooleanSupplier escape = () -> false;

    Popup(StackPane root) { this.root = root; }
    void onEscape(BooleanSupplier first) { escape = first; }

    void show(Node focus, Node... content) {
        VBox card = new VBox(16, content);
        card.getStyleClass().add("card");
        card.setMaxSize(VBox.USE_PREF_SIZE, VBox.USE_PREF_SIZE);
        cover.getChildren().setAll(card);
        cover.getStyleClass().setAll("cover");
        cover.setOnMouseClicked(e -> { if (e.getTarget() == cover) close(); });
        cover.addEventFilter(KeyEvent.KEY_PRESSED, e -> { if (e.getCode() == KeyCode.ESCAPE) { if (!escape.getAsBoolean()) close(); e.consume(); } });
        root.getChildren().get(0).setDisable(true); // so Tab stays in the card
        root.getChildren().add(cover);
        focus.requestFocus();
    }

    interface NameAction { void accept(String name) throws IOException; }

    /** Asks for a name. The check says what is wrong with one, or null. */
    static TextField askName(StackPane root, String title, String label, String suggestion, String verb, UnaryOperator<String> check, NameAction action, Node... more) {
        Popup popup = new Popup(root);
        TextField name = new TextField(suggestion);
        name.setAccessibleText(label);
        name.selectAll();
        Label wrong = Ui.label("", "problem-text");
        Button go = Ui.button(verb, null, "primary");
        Runnable look = () -> { String text = check.apply(name.getText().strip()); wrong.setText(text == null ? "" : text); go.setDisable(text != null); };
        name.textProperty().addListener((o, was, is) -> look.run());
        look.run();
        go.setOnAction(e -> {
            try { action.accept(name.getText().strip()); popup.close(); }
            catch (IOException problem) { wrong.setText("That didn't work. " + problem.getMessage()); }
        });
        name.setOnAction(e -> go.fire());
        HBox buttons = new HBox(12, go, Ui.button("Cancel", popup::close, "glass"));
        buttons.setAlignment(Pos.CENTER_LEFT);
        VBox field = new VBox(6, Ui.label(label, "heading"), name, wrong), extra = new VBox(8, more);
        Ui.show(extra, more.length > 0);
        popup.show(name, Ui.label(title, "title"), field, extra, buttons);
        return name;
    }

    void close() {
        root.getChildren().remove(cover);
        root.getChildren().get(0).setDisable(false);
    }
}
