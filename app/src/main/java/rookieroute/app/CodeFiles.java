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
import javafx.scene.control.TextField;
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
    /** Files that have a tab, in the order of the tabs. */
    private final List<String> opened = new ArrayList<>();
    private static final int TABS_AT_FIRST = 6;
    /** Other parts of the window that show the files. */
    private Runnable filesChanged = () -> {};
    private Runnable breakpointsChanged = () -> {};
    private CodeTools tools;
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
        bar.getChildren().addAll(scroll, problem, Ui.button("History", this::showHistory, "file-new"), Ui.button("New file", () -> askNew(null), "file-new"), more);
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
        opened.clear();
        if (texts.size() <= TABS_AT_FIRST) opened.addAll(editors.keySet());
        if (project != null) for (String line : project.note("breakpoints").split("\n")) {
            String[] parts = line.split("\t", 3);
            if (parts.length == 3 && editors.containsKey(parts[0])) try { editors.get(parts[0]).setBreakpoint(Integer.parseInt(parts[1]), parts[2]); } catch (NumberFormatException damaged) { /* left out */ }
        }
        select(first);
        filesChanged.run();
        breakpointsChanged.run();
    }

    void close() { project = null; history = null; }

    private Editor newEditor(String text) {
        Editor editor = new Editor(text, changed, new Editor.Helper() {
            @Override public Suggest.Found suggest(String code, int at, boolean asked) { return CodeFiles.this.suggest(code, at, asked); }
            @Override public void deeper(int from, int at, java.util.function.Consumer<Suggest.Found> then) { if (tools != null) tools.complete(from, at, then); }
        });
        if (options != null) editor.setOptions(options);
        editor.listen(this::breakpointsMoved, line -> askCondition(editor, line), at -> { if (tools != null) tools.goToDeclaration(); });
        return editor;
    }

    void setOptions(Editor.Options next) {
        if (next.equals(options)) return;
        options = next;
        editors.values().forEach(e -> e.setOptions(next));
    }

    void setTools(CodeTools next) { tools = next; }
    /** Runs when files come, go or get another name, and when another one is opened. */
    void onFiles(Runnable action) { filesChanged = action; }

    /* ---- Breakpoints ---- */

    void onBreakpoints(Runnable action) { breakpointsChanged = action; }
    private void breakpointsMoved() {
        List<String> lines = new ArrayList<>();
        editors.forEach((file, editor) -> editor.breakpoints().forEach((line, condition) -> lines.add(file + "\t" + line + "\t" + condition)));
        if (project != null && editors.size() == saved.size()) try { projects.setNote(project, "breakpoints", String.join("\n", lines)); } catch (IOException e) { /* only the breakpoints are lost */ }
        breakpointsChanged.run();
    }
    /** By the names the debugger knows files by. */
    Map<String, Map<Integer, String>> breakpoints() {
        Map<String, Map<Integer, String>> all = new TreeMap<>();
        editors.forEach((file, editor) -> { if (!editor.breakpoints().isEmpty()) all.put(packaged(file), new TreeMap<>(editor.breakpoints())); });
        return all;
    }
    /** Where Java looks for this file: its package as folders, whatever folder it is in. */
    private String packaged(String file) {
        String home = packageOf(editors.get(file).text());
        return (home.isEmpty() ? "" : home.replace('.', '/') + "/") + simple(wanted(file));
    }
    private static final Pattern PACKAGE = Pattern.compile("(?m)^[ \\t]*package\\s+([\\w.\\s]+);");
    static String packageOf(String code) { Matcher m = PACKAGE.matcher(code); return m.find() ? m.group(1).replaceAll("\\s", "") : ""; }
    static String simple(String file) { return file.substring(file.lastIndexOf('/') + 1); }
    static String folder(String file) { return file.substring(0, file.lastIndexOf('/') + 1); }

    private void askCondition(Editor editor, int line) {
        String now = editor.breakpoints().getOrDefault(line, "");
        Popup.askName(root, "Stop at line " + line, "Only if", now, "Save", text -> null, text -> editor.setBreakpoint(line, text));
    }
    /** Marks where a stopped program is. A line of 0 takes the mark away. */
    void setStoppedAt(String file, int line) {
        editors.values().forEach(e -> e.setStoppedAt(0));
        String name = file == null ? null : find(file);
        if (name == null || line < 1) return;
        select(name);
        Platform.runLater(() -> editors.get(name).setStoppedAt(line));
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
        if (!opened.contains(file)) opened.add(file);
        setCenter(editor());
        if (find.isOpen()) find.look();
        try { if (project != null && !file.equals(project.file())) projects.setFile(project, file); } catch (IOException e) { /* only which file opens first is lost */ }
        draw();
        filesChanged.run();
    }
    String current() { return current; }
    java.util.Set<String> names() { return editors.keySet(); }
    Editor editor(String file) { return editors.get(file); }
    void openFile(String file) { if (editors.containsKey(file)) { select(file); editor().focus(); } }
    private void closeTab(String file) {
        if (opened.size() < 2) return;
        int at = opened.indexOf(file);
        opened.remove(file);
        if (file.equals(current)) select(opened.get(Math.max(0, at - 1))); else draw();
    }

    /** The file this name is for: one the compiler, the debugger or a crash used. Null if it isn't the project's. */
    String find(String file) {
        if (editors.containsKey(file)) return nameOf(file);
        if (compiledAs.containsKey(file)) return nameOf(compiledAs.get(file));
        for (String each : editors.keySet()) if (packaged(each).equalsIgnoreCase(file)) return each;
        List<String> same = editors.keySet().stream().filter(each -> simple(each).equalsIgnoreCase(simple(file)) || simple(wanted(each)).equalsIgnoreCase(simple(file))).toList();
        return same.size() == 1 ? same.get(0) : null;
    }
    /** The file the compiler knows by this name. */
    String compiled(String file) { return wanted(file); }

    /** Opens a file at a line. The name may be one the compiler used. */
    void goTo(String file, int line) {
        String name = find(file);
        if (name == null) return;
        select(name);
        if (line > 0) Platform.runLater(() -> editor().goTo(line));
    }

    /** One file's code, by a name the compiler may have used. */
    String text(String file) {
        String name = find(file);
        return editors.get(name == null ? current : name).text();
    }

    /** The name with its own capitals. */
    private String nameOf(String file) { return editors.keySet().stream().filter(file::equalsIgnoreCase).findFirst().orElse(file); }

    private void draw() {
        tabs.getChildren().clear();
        opened.removeIf(file -> !editors.containsKey(file));
        for (String file : opened) {
            Button tab = Ui.button(simple(file), () -> { select(file); editor().focus(); }, "file-tab");
            tab.setOnMousePressed(e -> { if (e.getButton() == javafx.scene.input.MouseButton.MIDDLE) closeTab(file); });
            MenuItem close = item("Close", null, () -> closeTab(file)), others = item("Close the others", null, () -> { select(file); opened.removeIf(f -> !f.equals(file)); draw(); });
            tab.setContextMenu(new ContextMenu(close, others));
            if (!folder(file).isEmpty()) tab.setTooltip(new javafx.scene.control.Tooltip(file));
            if (file.equals(current)) tab.getStyleClass().add("chosen");
            if (problems.stream().anyMatch(p -> isIn(p, file))) { tab.getStyleClass().add("wrong"); tab.setAccessibleText(file + ", has a problem"); }
            tabs.getChildren().add(tab);
        }
    }

    boolean isWrong(String file) { return problems.stream().anyMatch(p -> isIn(p, file)); }
    List<Compiler.Problem> problemsIn(String file) { return problems.stream().filter(p -> isIn(p, file)).toList(); }
    private boolean isIn(Compiler.Problem p, String file) { return file.equalsIgnoreCase(p.file()) || file.equalsIgnoreCase(compiledAs.get(p.file())); }

    void showProblems(List<Compiler.Problem> found) {
        problems = found;
        editors.forEach((file, editor) -> editor.showProblems(found.stream().filter(p -> isIn(p, file)).toList()));
        draw();
        filesChanged.run();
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
        String next = folder(file) + name.group(1) + ".java";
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
            if (opened.contains(file)) opened.set(opened.indexOf(file), next);
            String text = saved.remove(file);
            editors.put(next, editor);
            if (text != null) saved.put(next, text);
            if (file.equals(current)) current = next;
        }
        compiledAs.clear();
        draw();
        filesChanged.run();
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

    /** Changes files as one step for each, and gives one the name of its class. */
    void apply(Map<String, String> texts, String renamed, String next) {
        texts.forEach((file, text) -> { if (editors.containsKey(file)) editors.get(file).goBackTo(text); });
        if (renamed != null && editors.containsKey(renamed)) matchNames();
        changed.run();
    }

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

    private ContextMenu menu() { return menu(current, true); }
    /** What can be done with a file. Some of it is only for the open one. */
    ContextMenu menu(String file, boolean open) {
        MenuItem delete = new MenuItem("Delete " + simple(file));
        delete.setOnAction(e -> askDelete(file));
        delete.setDisable(editors.size() < 2);
        MenuItem copy = item("Copy path", null, () -> { javafx.scene.input.ClipboardContent text = new javafx.scene.input.ClipboardContent(); text.putString(file); javafx.scene.input.Clipboard.getSystemClipboard().setContent(text); });
        if (!open) return new ContextMenu(item("New file here", null, () -> askNew(file)), copy, delete);
        return new ContextMenu(item("Find", "Shortcut+F", () -> find(false)), item("Find and replace", "Shortcut+R", () -> find(true)), new SeparatorMenuItem(),
                item("Format code", "Shortcut+Alt+L", () -> { editor().focus(); editor().tidy(); }), item("Turn into a comment and back", "Shortcut+Slash", () -> { editor().focus(); editor().comment(); }), item("Copy line down", "Shortcut+D", () -> { editor().focus(); editor().duplicate(); }), new SeparatorMenuItem(),
                item("Rename", "Shift+F6", () -> tools.rename()), item("Find usages", "Alt+F7", () -> tools.usages()), item("Go to declaration", "Shortcut+B", () -> tools.goToDeclaration()), item("Tidy imports", "Shortcut+Alt+O", () -> tools.tidyImports()), new SeparatorMenuItem(),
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
        {"Alt + Enter", "Fix what is wrong here"}, {"Shift + F6", "Rename everywhere"}, {"Alt + F7", "Find usages"}, {"Ctrl + B", "Go to where it is declared (Ctrl + click too)"}, {"Ctrl + P", "What goes between the brackets"},
        {"Ctrl + N", "Go to a file or class"}, {"Ctrl + Shift + F", "Find in all files"}, {"Ctrl + Alt + O", "Tidy imports"}, {"Ctrl + F8", "Stop at this line, or not"}, {"F8 / F7 / Shift + F8", "Step over, into and out"}, {"F9", "Go on"},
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
            int half = (SHORTCUTS.length + 1) / 2;
            rows.add(keys, i / half * 2, i % half);
            rows.add(Ui.label(SHORTCUTS[i][1]), i / half * 2 + 1, i % half);
        }
        Popup popup = new Popup(root);
        Button done = Ui.button("Done", popup::close, "primary");
        popup.show(done, Ui.label("Shortcuts", "title"), Ui.label("Most are the same as in Android Studio.", "soft"), rows, done);
    }

    private String problemWith(String name, String home) {
        if (!home.isEmpty() && !home.matches("[a-z_][\\w]*(\\.[a-z_]\\w*)*")) return "A package looks like org.firstinspires.ftc.teamcode";
        if (name.isEmpty()) return "Type a name.";
        if (!name.matches("[A-Z][A-Za-z0-9_]*")) return "Start with a capital letter, and use only letters and numbers.";
        return editors.containsKey((home.isEmpty() ? "" : home.replace('.', '/') + "/") + name + ".java") ? "This project already has a file with that name." : null;
    }

    /** Beside is the file whose package is offered, or null for the open one. */
    void askNew(String beside) {
        String near = beside == null ? current : beside;
        javafx.scene.control.ComboBox<String> home = new javafx.scene.control.ComboBox<>();
        home.setEditable(true);
        home.setAccessibleText("Package");
        home.getItems().add("");
        editors.values().stream().map(e -> packageOf(e.text())).filter(p -> !p.isEmpty()).distinct().sorted().forEach(home.getItems()::add);
        if (home.getItems().size() == 1) home.getItems().add("org.firstinspires.ftc.teamcode");
        home.getEditor().setText(packageOf(editors.get(near).text()));
        home.setMaxWidth(Double.MAX_VALUE);
        ToggleGroup kinds = new ToggleGroup();
        HBox choices = new HBox(10, Ui.choice(kinds, null, "TeleOp", "You drive", Compiler.Kind.TELEOP), Ui.choice(kinds, null, "Autonomous", "It drives itself", Compiler.Kind.AUTONOMOUS), Ui.choice(kinds, null, "Class", "For your own methods", "class"));
        RobotSetup setup = project == null ? null : project.setup();
        if (setup != null && setup.kind().mecanum && setup.hasCamera()) choices.getChildren().add(Ui.choice(kinds, null, "Drive to a tag", "Example for the camera", "tag"));
        TextField box = Popup.askName(root, "New file", "Name of the class", "NewOpMode", "Create", name -> problemWith(name, home.getEditor().getText().strip()), name -> {
            Object kind = kinds.getSelectedToggle().getUserData();
            String where = home.getEditor().getText().strip();
            add((where.isEmpty() ? "" : where.replace('.', '/') + "/") + name + ".java", (where.isEmpty() ? "" : "package " + where + ";\n\n") + (kind instanceof Compiler.Kind k ? StarterCode.emptyOpMode(name, spaced(name), k) : kind.equals("tag") ? StarterCode.driveToATag(name, spaced(name), setup) : StarterCode.emptyClass(name)));
        }, Ui.label("Start with", "heading"), choices, Ui.label("Package", "heading"), home);
        home.getEditor().textProperty().addListener((o, was, is) -> { String typed = box.getText(); box.setText(typed + " "); box.setText(typed); }); // looks at both again
        // The example has its own name, unless one was typed already
        kinds.selectedToggleProperty().addListener((o, was, is) -> {
            boolean tag = is != null && is.getUserData().equals("tag");
            if (box.getText().equals(tag ? "NewOpMode" : "DriveToTag")) box.setText(tag ? "DriveToTag" : "NewOpMode");
        });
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
        String shown = simple(file);
        Label wrong = Ui.label("", "problem-text");
        Ui.show(wrong, false);
        HBox buttons = new HBox(12, Ui.button("Delete", () -> {
            try { if (project != null) { save(); keep(History.Why.DELETING); projects.deleteFile(project, file); } }
            catch (IOException e) { wrong.setText("That didn't work. " + e.getMessage()); Ui.show(wrong, true); return; }
            popup.close();
            editors.remove(file);
            saved.remove(file);
            opened.remove(file);
            select(opened.isEmpty() ? editors.keySet().iterator().next() : opened.get(0));
            changed.run();
        }, "primary"), cancel);
        popup.show(cancel, Ui.label("Delete " + shown + "?", "title"), Ui.label("It moves to the Recycle Bin, and History keeps a copy too.", "soft"), wrong, buttons);
    }
}
