package rookieroute.app;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import rookieroute.sim.CodeIndex;

/** The project's files by package, and what is in the open one. */
final class FileTree extends VBox {
    private final CodeFiles files;
    private final CodeTools tools;
    private final VBox rows = new VBox();
    private final Set<String> folded = new HashSet<>();
    private boolean structure;

    FileTree(CodeFiles files, CodeTools tools) { this.files = files; this.tools = tools; getStyleClass().add("file-tree"); rows.getStyleClass().add("rows"); }

    void setStructure(boolean on) { structure = on; draw(); }
    boolean isStructure() { return structure; }

    void draw() {
        if (structure) { drawStructure(); return; }
        getChildren().setAll(Ui.bar("Files", Ui.tool(Ui.PLUS, "New file", null, () -> files.askNew(null))), Ui.scroll(rows));
        List<Node> all = new ArrayList<>();
        String last = "";
        for (String file : files.names().stream().sorted(java.util.Comparator.comparing((String f) -> CodeFiles.folder(f)).thenComparing(f -> f)).toList()) {
            String folder = CodeFiles.folder(file);
            if (!folder.equals(last)) {
                last = folder;
                Button head = CodeTools.row(folder.substring(0, folder.length() - 1).replace('/', '.'), "", () -> { if (!folded.remove(folder)) folded.add(folder); draw(); });
                head.getStyleClass().add("folder");
                if (head.getGraphic() instanceof javafx.scene.layout.HBox face && face.getChildren().get(0) instanceof javafx.scene.control.Label name) { name.setTextOverrun(javafx.scene.control.OverrunStyle.LEADING_ELLIPSIS); name.setMinWidth(0); name.setGraphic(Ui.icon(folded.contains(folder) ? Ui.RIGHT : Ui.DOWN, "tool-icon", 0.8)); }
                all.add(head);
            }
            if (folded.contains(folder)) continue;
            Button row = CodeTools.row(CodeFiles.simple(file), "", () -> files.openFile(file));
            row.setAccessibleText("File " + CodeFiles.simple(file)); // the tab has the name alone
            if (!folder.isEmpty()) row.getStyleClass().add("inside");
            if (files.isWrong(file)) row.getStyleClass().add("wrong");
            Ui.choose(row, file.equals(files.current()));
            row.setContextMenu(files.menu(file, false));
            all.add(row);
        }
        rows.getChildren().setAll(all);
    }

    private void drawStructure() {
        getChildren().setAll(Ui.bar("Structure"), Ui.scroll(rows));
        String file = files.current();
        if (file == null) return;
        tools.index(index -> {
            if (!structure || !file.equals(files.current())) return;
            List<Node> all = new ArrayList<>();
            for (CodeIndex.Declaration d : index.declarations()) {
                if (!file.equals(files.find(d.file()))) continue;
                boolean method = d.kind() == javax.lang.model.element.ElementKind.METHOD || d.kind() == javax.lang.model.element.ElementKind.CONSTRUCTOR;
                if (!d.isType() && !method && !d.kind().isField()) continue;
                Button row = CodeTools.row(d.name() + (method ? "()" : ""), d.isType() || d.kind() == javax.lang.model.element.ElementKind.CONSTRUCTOR ? "" : short_(d.type()), () -> tools.go(file, d.at(), d.name().length()));
                row.getStyleClass().add(d.isType() ? "folder" : "inside");
                all.add(row);
            }
            rows.getChildren().setAll(all);
        });
    }
    private static String short_(String type) { return type == null ? "" : type.replaceAll("\\b(?:[a-z_]\\w*\\.)+", ""); }
}
