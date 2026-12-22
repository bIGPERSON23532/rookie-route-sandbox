package rookieroute.app;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rookieroute.sim.Compiler;
import rookieroute.sim.HardwareNames;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.StarterCode;

/** The project's .java files: a tab and an editor for each one, and saving them. */
final class CodeFiles extends BorderPane {
    private static final Pattern PUBLIC_CLASS = Pattern.compile("(?m)^[ \\t]*public\\s+(?:final\\s+|abstract\\s+)*(?:class|interface|enum)\\s+(\\w+)");

    private final StackPane root;
    private final Runnable changed;
    /** The robot whose names the editor suggests. */
    private final Supplier<RobotSetup> robot;
    private final Map<String, Editor> editors = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    /** What is on the disk. */
    private final Map<String, String> saved = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    /** While a class is being renamed, the compiler already knows its file by the new name. */
    private final Map<String, String> compiledAs = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final HBox tabs = new HBox(4), bar = new HBox(8);
    private final Label problem = Ui.label("", "problem-text", "small");
    private List<Compiler.Problem> problems = List.of();
    private Projects projects;
    private Projects.Project project;
    /** Null while no project is open. */
    private History history;
    private String current;
    private Editor.Options options;
    private final FindBar find = new FindBar(this::editor);

    /** The action runs when typing pauses, and after a file is added or deleted. */
    CodeFiles(StackPane root, Runnable changed, Supplier<RobotSetup> robot) {
        this.robot = robot;
        this.root = root;
        this.changed = changed;
        tabs.setAlignment(Pos.CENTER_LEFT);
        ScrollPane scroll = new ScrollPane(tabs);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToHeight(true);
        scroll.setOnScroll(e -> scroll.setHvalue(scroll.getHvalue() - e.getDeltaY() / 400));
        HBox.setHgrow(scroll, Priority.ALWAYS);
        Button more = Ui.button(null, null, "more");
        more.setGraphic(Ui.icon(Ui.MORE, "more-icon", 1));
        more.setAccessibleText("More for this file");
        more.setOnAction(e -> menu().show(more, Side.BOTTOM, 0, 4));
        bar.getChildren().addAll(scroll, problem, Ui.button("History", this::showHistory, "file-new"), Ui.button("New file", this::askNew, "file-new"), more);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("file-bar");
        Ui.show(problem, false);
        setTop(new VBox(bar, find));
    }

    /** Opens a project's files. */
    void open(Projects projects, Projects.Project project) throws IOException {
        Map<String, String> texts = projects.files(project);
        this.projects = projects;
        this.project = project;
        load(texts, texts.containsKey(project.file()) ? project.file() : texts.keySet().iterator().next());
        history = new History(project.folder());
        keep(History.Why.OPENED);
    }

    /** Opens files that are saved nowhere. */
    void load(Map<String, String> texts, String first) {
        find.close();
        editors.clear();
        current = null;
        saved.clear();
        compiledAs.clear();
        problems = List.of();
        texts.forEach((name, text) -> editors.put(name, newEditor(text)));
        saved.putAll(texts);
        select(first);
    }

    void close() { project = null; history = null; }

    private Editor newEditor(String text) {
        Editor editor = new Editor(text, changed, this::suggest);
        if (options != null) editor.setOptions(options);
        return editor;
    }

    void setOptions(Editor.Options next) {
        if (next.equals(options)) return;
        options = next;
        editors.values().forEach(e -> e.setOptions(next));
    }

    /* ---- The open file ---- */

    Editor editor() { return current == null ? null : editors.get(current); }

    /** What could come next in the open file. */
    private Suggest.Found suggest(String code, int at, boolean asked) {
        return Suggest.at(code, at, asked, robot.get(), editors.values().stream().filter(e -> e != editor()).map(Editor::text).toList());
    }

    private void select(String file) {
        if (editor() != null) { editor().closeSuggestions(); editor().find("", false, () -> {}); }
        current = file;
        setCenter(editor());
        if (find.isOpen()) find.look();
        try { if (project != null && !file.equals(project.file())) projects.setFile(project, file); } catch (IOException e) { /* only which file opens first is lost */ }
        draw();
    }

    /** Opens a file at a line. The name may be one the compiler used. */
    void goTo(String file, int line) {
        String name = editors.containsKey(file) ? file : compiledAs.get(file);
        if (name == null) return;
        select(nameOf(name));
        if (line > 0) Platform.runLater(() -> editor().goTo(line));
    }

    /** One file's code, by a name the compiler may have used. */
    String text(String file) {
        Editor editor = editors.containsKey(file) ? editors.get(file) : editors.get(compiledAs.getOrDefault(file, current));
        return editor.text();
    }

    /** The name with its own capitals. */
    private String nameOf(String file) { return editors.keySet().stream().filter(file::equalsIgnoreCase).findFirst().orElse(file); }

    private void draw() {
        tabs.getChildren().clear();
        for (String file : editors.keySet()) {
            Button tab = Ui.button(file, () -> { select(file); editor().focus(); }, "file-tab");
            if (file.equals(current)) tab.getStyleClass().add("chosen");
            if (problems.stream().anyMatch(p -> isIn(p, file))) { tab.getStyleClass().add("wrong"); tab.setAccessibleText(file + ", has a problem"); }
            tabs.getChildren().add(tab);
        }
    }

    private boolean isIn(Compiler.Problem p, String file) { return file.equalsIgnoreCase(p.file()) || file.equalsIgnoreCase(compiledAs.get(p.file())); }

    void showProblems(List<Compiler.Problem> found) {
        problems = found;
        editors.forEach((file, editor) -> editor.showProblems(found.stream().filter(p -> isIn(p, file)).toList()));
        draw();
    }

    /* ---- All files ---- */

    /** Everything, by the names Java wants: a file is named after its public class. */
    Map<String, String> toCompile() {
        Map<String, String> texts = new LinkedHashMap<>();
        compiledAs.clear();
        editors.forEach((file, editor) -> {
            String name = wanted(file);
            texts.put(name, editor.text());
            if (!name.equals(file)) compiledAs.put(name, file);
        });
        return texts;
    }

    /** What this file should be called, unless another one has that name. */
    private String wanted(String file) {
        Matcher name = PUBLIC_CLASS.matcher(editors.get(file).text());
        if (!name.find()) return file;
        String next = name.group(1) + ".java";
        return next.equalsIgnoreCase(file) || (!editors.containsKey(next) && !compiledAs.containsKey(next)) ? next : file;
    }

    /** Names each file after its class. Call once the code compiles, so half-typed names never reach the disk. */
    void matchNames() {
        for (String file : List.copyOf(editors.keySet())) {
            compiledAs.clear();
            String next = wanted(file);
            if (next.equals(file)) continue;
            try { if (project != null && !projects.nameFile(project, file, next)) continue; } catch (IOException e) { continue; } // the code is safe under the old name
            Editor editor = editors.remove(file);
            String text = saved.remove(file);
            editors.put(next, editor);
            if (text != null) saved.put(next, text);
            if (file.equals(current)) current = next;
        }
        compiledAs.clear();
        draw();
    }

    /** All the code in one text, to look for the gamepad buttons it uses. */
    String all() { return editors.values().stream().map(Editor::text).collect(Collectors.joining("\n")); }

    boolean usesName(String name) { return editors.values().stream().anyMatch(e -> HardwareNames.uses(e.text(), name)); }

    /** Opens the first line that asks the hardware map for this name. */
    void goToName(String name) {
        for (var e : editors.entrySet()) {
            int line = HardwareNames.line(e.getValue().text(), name);
            if (line > 0) { goTo(e.getKey(), line); return; }
        }
    }

    /** Changes a motor's or servo's name wherever the code asks the hardware map for it. Undo works. */
    void replaceName(String name, String next) {
        editors.values().forEach(e -> e.change(HardwareNames.replace(e.text(), name, next)));
        changed.run();
    }

    /* ---- Saving ---- */

    /** False if something could not be saved. */
    boolean save() {
        if (project == null) return true;
        boolean ok = true;
        for (Map.Entry<String, Editor> e : editors.entrySet()) {
            String text = e.getValue().text();
            if (text.equals(saved.get(e.getKey()))) continue;
            try { projects.save(project, e.getKey(), text); saved.put(e.getKey(), text); } catch (IOException problem) { ok = false; }
        }
        return ok;
    }

    private Map<String, String> texts() {
        Map<String, String> texts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        editors.forEach((file, editor) -> texts.put(file, editor.text()));
        return texts;
    }

    /** Keeps the code as a version in the history. Work goes on if that fails: the code itself is saved apart from it. */
    void keep(History.Why why) {
        if (history == null) return;
        try { history.keep(texts(), why, System.currentTimeMillis()); } catch (IOException e) { /* tried again the next time */ }
    }

    /** Keeps a version now and then. Call when the code has changed and is saved. */
    void keepNowAndThen() {
        if (history == null) return;
        try { history.changed(texts(), System.currentTimeMillis()); } catch (IOException e) { /* tried again the next time */ }
    }

    void showHistory() {
        if (history == null || root.getChildren().size() > 1) return;
        HistoryPanel.show(root, history, texts(), current, this::goBack);
    }

    /** Puts an older version's files in place of the ones there are now, which are kept as a version first. */
    private void goBack(Map<String, String> older) throws IOException {
        history.keep(texts(), History.Why.GOING_BACK, System.currentTimeMillis());
        try {
            for (Map.Entry<String, String> file : older.entrySet()) projects.save(project, file.getKey(), file.getValue());
            for (String file : editors.keySet()) if (!older.containsKey(file)) projects.removeFile(project, file);
        } catch (IOException e) {
            saved.clear(); // some files may have changed already, so put back what is on screen
            save();
            throw e;
        }
        for (String file : List.copyOf(editors.keySet())) if (!older.containsKey(file)) editors.remove(file);
        older.forEach((file, text) -> { if (editors.containsKey(file)) editors.get(file).goBackTo(text); else editors.put(file, newEditor(text)); });
        saved.clear();
        saved.putAll(older);
        select(editors.containsKey(current) ? current : editors.keySet().iterator().next());
        changed.run();
        editor().focus();
    }

    /** The files that could not be saved, as one text. */
    String unsaved() {
        List<String> texts = new ArrayList<>();
        editors.forEach((file, editor) -> { if (!editor.text().equals(saved.get(file))) texts.add(editor.text()); });
        return String.join("\n\n", texts);
    }

    /* ---- New and delete ---- */

    private ContextMenu menu() {
        String file = current;
        MenuItem delete = new MenuItem("Delete " + file);
        delete.setOnAction(e -> askDelete(file));
        delete.setDisable(editors.size() < 2);
        return new ContextMenu(item("Find", "Shortcut+F", () -> find(false)), item("Find and replace", "Shortcut+R", () -> find(true)), new SeparatorMenuItem(),
                item("Format code", "Shortcut+Alt+L", () -> { editor().focus(); editor().tidy(); }), item("Turn into a comment and back", "Shortcut+Slash", () -> { editor().focus(); editor().comment(); }), item("Copy line down", "Shortcut+D", () -> { editor().focus(); editor().duplicate(); }), new SeparatorMenuItem(),
                item("All shortcuts", null, this::showShortcuts), delete);
    }

    private static MenuItem item(String text, String keys, Runnable action) {
        MenuItem item = new MenuItem(text);
        item.setOnAction(e -> Platform.runLater(action)); // once the menu has closed, so the focus stays where the action puts it
        if (keys != null) item.setAccelerator(KeyCombination.valueOf(keys));
        return item;
    }

    /** Opens find, or find and replace. */
    void find(boolean replaces) { find.open(replaces); }
    void findNext(int way) { find.next(way); }

    static final String[][] SHORTCUTS = {
        {"Ctrl + F", "Find"}, {"Ctrl + R", "Find and replace"}, {"F3", "Next match (Shift + F3 for the one before)"},
        {"Ctrl + /", "Turn lines into comments and back"}, {"Ctrl + D", "Copy the line or selection"}, {"Alt + Shift + ↑ ↓", "Move the line up or down"},
        {"Ctrl + Alt + L", "Format: line up the code"}, {"Tab", "Indent the selected lines (Shift + Tab to go back)"},
        {"Ctrl + Space", "Suggest code"}, {"Ctrl + Z", "Undo (Ctrl + Shift + Z to redo)"}, {"Ctrl + plus / minus", "Bigger or smaller text"},
    };

    private void showShortcuts() {
        GridPane rows = new GridPane();
        rows.setHgap(20);
        rows.setVgap(9);
        for (int i = 0; i < SHORTCUTS.length; i++) {
            Label keys = Ui.label(SHORTCUTS[i][0], "key");
            keys.setMinWidth(Label.USE_PREF_SIZE);
            rows.addRow(i, keys, Ui.label(SHORTCUTS[i][1]));
        }
        Popup popup = new Popup(root);
        Button done = Ui.button("Done", popup::close, "primary");
        popup.show(done, Ui.label("Shortcuts", "title"), Ui.label("Most are the same as in Android Studio.", "soft"), rows, done);
    }

    private String problemWith(String name) {
        if (name.isEmpty()) return "Type a name.";
        if (!name.matches("[A-Z][A-Za-z0-9_]*")) return "Start with a capital letter, and use only letters and numbers.";
        return editors.containsKey(name + ".java") ? "This project already has a file with that name." : null;
    }

    private void askNew() {
        ToggleGroup kinds = new ToggleGroup();
        HBox choices = new HBox(10, Ui.choice(kinds, null, "TeleOp", "You drive", Compiler.Kind.TELEOP), Ui.choice(kinds, null, "Autonomous", "It drives itself", Compiler.Kind.AUTONOMOUS), Ui.choice(kinds, null, "Class", "For your own methods", "class"));
        Popup.askName(root, "New file", "Name of the class", "NewOpMode", "Create", this::problemWith, name -> {
            Object kind = kinds.getSelectedToggle().getUserData();
            add(name + ".java", kind instanceof Compiler.Kind k ? StarterCode.emptyOpMode(name, spaced(name), k) : StarterCode.emptyClass(name));
        }, Ui.label("Start with", "heading"), choices);
    }

    /** "ScoreHigh" becomes "Score High", as OpModes are usually named. */
    static String spaced(String name) { return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])", " "); }

    private void add(String file, String text) throws IOException {
        if (project != null) projects.save(project, file, text);
        saved.put(file, text);
        editors.put(file, newEditor(text));
        select(file);
        changed.run();
    }

    private void askDelete(String file) {
        Popup popup = new Popup(root);
        Button cancel = Ui.button("Cancel", popup::close, "glass");
        Label wrong = Ui.label("", "problem-text");
        Ui.show(wrong, false);
        HBox buttons = new HBox(12, Ui.button("Delete", () -> {
            try { if (project != null) { save(); keep(History.Why.DELETING); projects.deleteFile(project, file); } }
            catch (IOException e) { wrong.setText("That didn't work. " + e.getMessage()); Ui.show(wrong, true); return; }
            popup.close();
            editors.remove(file);
            saved.remove(file);
            select(editors.keySet().iterator().next());
            changed.run();
        }, "primary"), cancel);
        popup.show(cancel, Ui.label("Delete " + file + "?", "title"), Ui.label("It moves to the Recycle Bin, and History keeps a copy too.", "soft"), wrong, buttons);
    }
}
