package rookieroute.app;

import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Places in the code: where a name is used, or a text is found. */
final class UsagesPanel extends VBox {
    private final CodeTools tools;
    private final TextField box = new TextField();
    private final Label title = Ui.label("", "dim", "small");
    private final VBox rows = new VBox();

    UsagesPanel(CodeTools tools) {
        this.tools = tools;
        box.setPromptText("Find in all files");
        box.setAccessibleText("Find in all files");
        box.setOnAction(e -> tools.search(box.getText()));
        rows.getStyleClass().add("rows");
        HBox bar = new HBox(10, box, title);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        bar.getStyleClass().add("bar");
        getChildren().addAll(bar, Ui.scroll(rows));
    }
    void ask(String text) { if (!text.isEmpty() && !text.contains("\n")) { box.setText(text); tools.search(text); } box.requestFocus(); box.selectAll(); }

    void show(String name, List<CodeTools.Found> places) {
        title.setText(places.isEmpty() ? "\"" + name + "\" isn't in your code" : "\"" + name + "\" is in " + places.size() + (places.size() == 1 ? " place" : " places"));
        rows.getChildren().clear();
        for (CodeTools.Found f : places.subList(0, Math.min(300, places.size()))) {
            Button row = CodeTools.row(f.text(), CodeFiles.simple(f.file()) + ":" + f.line(), () -> tools.go(f.file(), f.at(), f.length()));
            row.getStyleClass().add("code-row");
            rows.getChildren().add(row);
        }
    }
}
