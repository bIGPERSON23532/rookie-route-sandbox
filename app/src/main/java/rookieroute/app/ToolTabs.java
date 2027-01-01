package rookieroute.app;

import java.util.LinkedHashMap;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Tools under the code or the field, one at a time. Pressing the open one's name folds them away. */
final class ToolTabs extends VBox {
    private final Map<String, Node> tools = new LinkedHashMap<>();
    private final Map<String, String> notes = new LinkedHashMap<>();
    private final HBox row = new HBox();
    private final StackPane place = new StackPane();
    private final Runnable changed;
    private String shown, last;

    /** Changed runs when they are folded or opened, because the space they need is different then. */
    ToolTabs(Runnable changed) {
        this.changed = changed;
        row.getStyleClass().add("tool-row");
        getStyleClass().add("tools");
        place.setMinHeight(0);
        VBox.setVgrow(place, Priority.ALWAYS);
        getChildren().addAll(row, place);
    }
    void add(String name, Node tool) { tools.put(name, tool); if (last == null) last = name; draw(); }
    /** Something short behind the name, such as how many there are. */
    void note(String name, String text) { if (!text.equals(notes.put(name, text))) draw(); }
    boolean isOpen() { return shown != null; }
    String shown() { return shown; }
    void show(String name) {
        boolean folds = (shown == null) != (name == null);
        shown = name;
        if (name != null) last = name;
        draw();
        if (folds) changed.run();
    }
    /** For a tool that is also in another place: takes it back. */
    void draw() {
        row.getChildren().clear();
        for (String name : tools.keySet()) {
            String note = notes.getOrDefault(name, "");
            Button tab = Ui.button(note.isEmpty() ? name : name + "  " + note, () -> show(name.equals(shown) ? null : name), "tool-tab");
            tab.setAccessibleText(name);
            Ui.choose(tab, name.equals(shown));
            row.getChildren().add(tab);
        }
        row.getChildren().addAll(Ui.gap(), Ui.tool(shown == null ? Ui.UP_LINE : Ui.DOWN_LINE, shown == null ? "Open the tools" : "Fold the tools away", null, () -> show(shown == null ? last : null)));
        if (shown == null) place.getChildren().clear(); else if (place.getChildren().size() != 1 || place.getChildren().get(0) != tools.get(shown)) place.getChildren().setAll(tools.get(shown));
        Ui.show(place, shown != null);
    }
}
