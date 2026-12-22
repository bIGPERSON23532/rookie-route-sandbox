package rookieroute.app;

import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import rookieroute.app.Suggest.Suggestion;

/** The list under the word being typed. The editor decides when it shows and gives it the keys. */
final class SuggestionList extends VBox {
    static final double WIDTH = 460;
    private static final int ROWS = 8;

    private final VBox rows = new VBox();
    private final Label info = Ui.label("", "soft", "small", "suggestion-info");
    private final Consumer<Suggestion> take;
    private List<Suggestion> options = List.of();
    private int chosen, first;

    SuggestionList(Consumer<Suggestion> take) {
        this.take = take;
        getStyleClass().add("suggestions");
        getChildren().addAll(rows, info);
        info.setMaxWidth(Double.MAX_VALUE);
        setManaged(false);
        setVisible(false);
        setOnScroll(e -> { first = Math.max(0, Math.min(options.size() - ROWS, first + (e.getDeltaY() < 0 ? 1 : -1))); draw(); e.consume(); });
    }

    boolean isOpen() { return isVisible(); }
    void close() { setVisible(false); }

    void open(List<Suggestion> next) {
        options = next;
        chosen = first = 0;
        draw();
        setVisible(true);
    }

    void move(int by) {
        chosen = Math.floorMod(chosen + by, options.size());
        first = Math.max(chosen - ROWS + 1, Math.min(first, chosen));
        draw();
    }

    Suggestion chosen() { return options.get(chosen); }
    List<Suggestion> options() { return options; }

    private void draw() {
        rows.getChildren().clear();
        for (int i = first; i < Math.min(options.size(), first + ROWS); i++) {
            Suggestion s = options.get(i);
            Label name = Ui.label(s.label(), "mono"), detail = Ui.label(s.detail(), "dim", "small", "suggestion-detail");
            name.setWrapText(false);
            name.setMinWidth(USE_PREF_SIZE);
            detail.setWrapText(false);
            HBox row = new HBox(14, name, Ui.gap(), detail);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("suggestion");
            if (i == chosen) row.getStyleClass().add("chosen");
            row.setOnMousePressed(e -> { take.accept(s); e.consume(); });
            rows.getChildren().add(row);
        }
        String text = chosen().info();
        info.setText(text);
        Ui.show(info, !text.isEmpty());
    }
}
