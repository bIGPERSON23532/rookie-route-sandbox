package rookieroute.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.geometry.Bounds;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rookieroute.sim.CodeIndex;
import rookieroute.sim.Compiler;
import rookieroute.sim.Completion;

/** What needs Java's own compiler to be right: renaming, finding usages, going to a declaration, and fixing mistakes. */
final class CodeTools {
    /** What the tools ask the window to do. */
    interface Window {
        /** Does this with the compiler, on its own thread, and the rest on the window's. */
        <T> void ask(Function<Compiler, T> work, Consumer<T> then);
        void showUsages(String title, List<Found> places);
        void say(String text);
    }
    /** A place in the code: the editor's file, the offset, the length, its line, and the text of that line. */
    record Found(String file, int at, int length, int line, String text) {}

    private final CodeFiles files;
    private final StackPane root;
    private final Window window;
    private Map<String, String> indexed;
    private CodeIndex index;

    CodeTools(CodeFiles files, StackPane root, Window window) { this.files = files; this.root = root; this.window = window; }

    /** Everything that is declared and used in the code as it is now. */
    void index(Consumer<CodeIndex> then) {
        Map<String, String> now = files.toCompile();
        if (now.equals(indexed)) { then.accept(index); return; }
        window.ask(compiler -> CodeIndex.of(compiler, now), made -> {
            if (!now.equals(files.toCompile())) return; // it was changed meanwhile
            indexed = now;
            index = made;
            then.accept(made);
        });
    }
    private String here() { return files.compiled(files.current()); }
    private void declaration(Consumer<CodeIndex.Declaration> then, String nothing) {
        int at = files.editor().caret();
        index(found -> { CodeIndex.Declaration d = found.at(here(), at); if (d == null) window.say(nothing); else then.accept(d); });
    }

    void goToDeclaration() {
        int at = files.editor().caret();
        index(found -> {
            CodeIndex.Declaration d = found.at(here(), at);
            if (d == null) { String library = found.libraryAt(here(), at); window.say(library == null ? "Nothing is declared under that name." : library.replace('#', '.') + " is in the library."); return; }
            if (files.find(d.file()).equals(files.current()) && at >= d.at() && at <= d.at() + d.name().length()) { usages(); return; } // already there, as in Android Studio
            go(files.find(d.file()), d.at(), d.name().length());
        });
    }
    void go(String file, int at, int length) { files.openFile(file); javafx.application.Platform.runLater(() -> files.editor().select(at, length)); }

    void usages() {
        declaration(d -> window.showUsages(d.name(), index.places(d).stream().map(p -> found(files.find(p.file()), p.at(), p.length())).toList()), "Put the cursor on a name from your own code.");
    }
    private Found found(String file, int at, int length) {
        String code = files.editor(file).text();
        int from = code.lastIndexOf('\n', Math.max(0, at - 1)) + 1, to = code.indexOf('\n', at);
        if (at == 0) from = 0;
        return new Found(file, at, length, (int) code.substring(0, at).chars().filter(c -> c == '\n').count() + 1, code.substring(from, to < 0 ? code.length() : to).strip());
    }
    /** Every place with this text, in all files. */
    void search(String text) {
        List<Found> all = new ArrayList<>();
        if (!text.isEmpty()) for (String file : files.names()) {
            Matcher m = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(files.editor(file).text());
            while (m.find() && all.size() < 1000) all.add(found(file, m.start(), m.end() - m.start()));
        }
        window.showUsages(text, all);
    }

    void rename() {
        declaration(d -> {
            CodeIndex from = index;
            TextField[] box = new TextField[1];
            box[0] = Popup.askName(root, "Rename " + d.name(), "New name", d.name(), "Rename", name -> !name.matches("[A-Za-z_$][\\w$]*") || javax.lang.model.SourceVersion.isKeyword(name) ? "That isn't a name in Java." : null, name -> {
                if (name.equals(d.name())) return;
                window.ask(compiler -> from.rename(compiler, d, name), done -> {
                    if (done.problem() != null) { window.say(done.problem()); return; }
                    if (!files.toCompile().equals(from.sources())) { window.say("The code changed meanwhile. Try again."); return; }
                    Map<String, String> next = new LinkedHashMap<>();
                    done.edits().forEach((file, edits) -> { String at = files.find(file); next.put(at, CodeIndex.apply(files.editor(at).text(), edits)); });
                    files.apply(next, done.file() == null ? null : files.find(done.file()), name);
                });
            });
        }, "Put the cursor on a name from your own code.");
    }

    void tidyImports() { files.editor().goBackTo(CodeIndex.tidyImports(files.editor().text())); }

    /* ---- Suggestions from Java itself ---- */

    /** Members of the project's own classes, Java's, and the team libraries'. What the robot library has is in Suggest, because not all of it works here. */
    void complete(int from, int at, Consumer<Suggest.Found> then) {
        Map<String, String> now = files.toCompile();
        String file = here(), word = files.editor().text().substring(from, at).toLowerCase(java.util.Locale.ROOT);
        window.ask(compiler -> Completion.members(compiler, now, file, from, at), members -> {
            List<Suggest.Suggestion> all = new ArrayList<>();
            for (Completion.Member m : members) {
                if (!m.name().toLowerCase(java.util.Locale.ROOT).startsWith(word) || m.owner().equals("java.lang.Object") || m.owner().startsWith("com.qualcomm.") || m.owner().startsWith("org.firstinspires.ftc.robotcore") || m.owner().startsWith("org.firstinspires.ftc.vision")) continue;
                String label = m.params() == null ? m.name() : m.name() + "(" + m.params() + ")";
                all.add(new Suggest.Suggestion(m.name(), m.type(), m.params() == null ? "" : label, m.params() == null ? null : m.name() + (m.params().isEmpty() ? "()" : "(${})") + "${}", null, false));
            }
            then.accept(all.isEmpty() ? null : new Suggest.Found(from, all));
        });
    }

    /** What goes between the brackets here, in a small note above the line. */
    void parameters() {
        Map<String, String> now = files.toCompile();
        String file = here();
        int at = files.editor().caret();
        window.ask(compiler -> Completion.call(compiler, now, file, at), call -> {
            if (call == null || call.forms().isEmpty()) { window.say("The cursor isn't between the brackets of a call."); return; }
            VBox lines = new VBox(2);
            for (String form : call.forms()) lines.getChildren().add(Ui.label(form.isEmpty() ? "nothing" : form, "mono"));
            note(lines);
        });
    }
    private void note(VBox lines) {
        Bounds at = files.editor().caretOnScreen();
        if (at == null) return;
        lines.getStyleClass().addAll("window", "note");
        if (root.getStyleClass().contains("light")) lines.getStyleClass().add("light");
        javafx.stage.Popup popup = new javafx.stage.Popup();
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        lines.getStylesheets().setAll(root.getScene().getStylesheets());
        popup.getContent().add(lines);
        popup.show(root.getScene().getWindow(), at.getMinX(), at.getMinY() - 18 - 24 * lines.getChildren().size());
    }

    /* ---- Alt + Enter ---- */

    /** Something that would put the code right. */
    record Fix(String name, Runnable action) {}
    private static final Pattern SYMBOL = Pattern.compile("(?s)cannot find symbol.*?symbol:\\s*(class|variable|method)\\s+(\\w+)"), EXPECTED = Pattern.compile("'(.)' expected"), LOSSY = Pattern.compile("possible lossy conversion from (\\w+) to (\\w+)");
    /** Classes that programs often need, with their imports. */
    private static final Map<String, String> JAVA = Map.of("List", "java.util.List", "ArrayList", "java.util.ArrayList", "Map", "java.util.Map", "HashMap", "java.util.HashMap", "Arrays", "java.util.Arrays", "Locale", "java.util.Locale", "Config", "com.acmerobotics.dashboard.config.Config", "FtcDashboard", "com.acmerobotics.dashboard.FtcDashboard", "MultipleTelemetry", "com.acmerobotics.dashboard.telemetry.MultipleTelemetry", "Follower", "com.pedropathing.follower.Follower");

    List<Fix> fixes() {
        Editor editor = files.editor();
        String code = editor.text();
        int at = editor.caret(), line = editor.line();
        List<Fix> all = new ArrayList<>();
        for (Compiler.Problem p : files.problemsIn(files.current())) {
            if (p.line() != line && !(at >= p.start() && at <= p.end())) continue;
            Matcher symbol = SYMBOL.matcher(p.message()), expected = EXPECTED.matcher(p.message()), lossy = LOSSY.matcher(p.message());
            if (symbol.find()) {
                String name = symbol.group(2), from = Library.CLASSES.containsKey(name) ? Library.CLASSES.get(name).from() : Library.ANNOTATIONS.containsKey(name) ? Library.ANNOTATIONS.get(name).from() : JAVA.get(name);
                if (from == null || from.isEmpty()) from = ownImport(name);
                if (!symbol.group(1).equals("method") && from != null && !from.isEmpty()) { String wanted = from; all.add(new Fix("Import " + name, () -> { Suggest.Import add = Suggest.importFor(editor.text(), wanted); if (add != null) editor.goBackTo(editor.text().substring(0, add.at()) + add.line() + editor.text().substring(add.at())); })); }
                String near = nearest(name, code);
                if (near != null) all.add(new Fix("Change to " + near, () -> replace(editor, p.start(), code.indexOf(name, p.start()), name.length(), near)));
                if (symbol.group(1).equals("variable") && at > 0) all.add(new Fix("Make a variable " + name, () -> { int start = code.lastIndexOf('\n', p.start()) + 1; String indent = code.substring(start).replaceFirst("(?s)^([ \\t]*).*", "$1"); editor.goBackTo(code.substring(0, start) + indent + "double " + name + " = 0;\n" + code.substring(start)); }));
                if (symbol.group(1).equals("method")) all.add(new Fix("Make a method " + name + "()", () -> { int end = code.lastIndexOf('}'); editor.goBackTo(code.substring(0, end).stripTrailing() + "\n\n    private void " + name + "() {\n    }\n" + code.substring(end)); }));
            } else if (expected.find()) { int end = lastBefore(code, p.start()); all.add(new Fix("Add " + expected.group(1), () -> editor.goBackTo(code.substring(0, end) + expected.group(1) + code.substring(end)))); }
            else if (lossy.find()) {
                String to = lossy.group(2);
                all.add(new Fix("Turn it into " + to, () -> editor.goBackTo(code.substring(0, p.start()) + "(" + to + ") (" + code.substring(p.start(), p.end()) + ")" + code.substring(p.end()))));
                String start = code.substring(code.lastIndexOf('\n', p.start()) + 1, p.start());
                if (start.matches("(?s)\\s*(?:\\w+ )*" + to + " \\w+ = .*")) all.add(new Fix("Make the variable " + lossy.group(1), () -> { int from = code.lastIndexOf('\n', p.start()) + 1 + start.indexOf(to + " "); editor.goBackTo(code.substring(0, from) + lossy.group(1) + code.substring(from + to.length())); }));
            }
        }
        if (!CodeIndex.unusedImports(code).isEmpty()) all.add(new Fix("Take out imports nothing uses", this::tidyImports));
        return all;
    }
    private String ownImport(String name) {
        for (String file : files.names()) { String home = CodeFiles.packageOf(files.editor(file).text()); if (CodeFiles.simple(file).equals(name + ".java") && !home.isEmpty()) return home + "." + name; }
        return null;
    }
    private static void replace(Editor editor, int start, int at, int length, String next) { String code = editor.text(); int from = at < 0 ? start : at; editor.goBackTo(code.substring(0, from) + next + code.substring(from + length)); }
    /** Behind the last letter before this place, where a forgotten ; belongs. */
    private static int lastBefore(String code, int at) { int end = Math.min(at + 1, code.length()); if (at > 0 && !Character.isWhitespace(code.charAt(Math.min(at, code.length() - 1)))) return end; while (end > 0 && Character.isWhitespace(code.charAt(end - 1))) end--; return end; }
    /** A name in the file, or in the library, that is at most two letters different. */
    private static String nearest(String name, String code) {
        String best = null;
        int least = Math.max(1, Math.min(2, name.length() / 3)) + 1;
        List<String> all = new ArrayList<>(Library.CLASSES.keySet());
        Matcher words = Pattern.compile("\\b[A-Za-z_]\\w{2,}\\b").matcher(Suggest.mask(code).text());
        while (words.find()) all.add(words.group());
        for (Map<String, Library.Member> members : Library.MEMBERS.values()) all.addAll(members.keySet());
        for (String other : all) if (!other.equals(name)) { int far = distance(name, other); if (far < least) { least = far; best = other; } }
        return best;
    }
    static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) row[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int corner = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) { int up = row[j]; row[j] = Math.min(Math.min(row[j], row[j - 1]) + 1, corner + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1)); corner = up; }
        }
        return row[b.length()];
    }

    private void showFixes() {
        List<Fix> all = fixes();
        Bounds at = files.editor().caretOnScreen();
        if (all.isEmpty() || at == null) { window.say("Nothing to fix here that I know of."); return; }
        ContextMenu menu = new ContextMenu();
        for (Fix fix : all) { MenuItem item = new MenuItem(fix.name()); item.setOnAction(e -> { fix.action().run(); files.editor().focus(); }); menu.getItems().add(item); }
        menu.show(files.editor(), at.getMinX(), at.getMaxY() + 4);
    }

    /* ---- Going to a file or class ---- */

    void goToClass() {
        index(found -> {
            Popup popup = new Popup(root);
            TextField box = new TextField();
            box.setAccessibleText("File, class or method");
            box.setPromptText("File, class or method");
            VBox rows = new VBox(1);
            List<Runnable> first = new ArrayList<>();
            Runnable look = () -> {
                String wanted = box.getText().strip().toLowerCase(java.util.Locale.ROOT);
                rows.getChildren().clear();
                first.clear();
                for (CodeIndex.Declaration d : found.declarations()) {
                    boolean method = d.kind() == javax.lang.model.element.ElementKind.METHOD;
                    if (!d.isType() && !method || !d.name().toLowerCase(java.util.Locale.ROOT).contains(wanted) || first.size() >= 12) continue;
                    String file = files.find(d.file());
                    Runnable go = () -> { popup.close(); go(file, d.at(), d.name().length()); };
                    first.add(go);
                    rows.getChildren().add(row(d.name() + (method ? "()" : ""), CodeFiles.simple(file), go));
                }
            };
            box.textProperty().addListener((o, was, is) -> look.run());
            box.setOnAction(e -> { if (!first.isEmpty()) first.get(0).run(); });
            look.run();
            rows.setMinHeight(340);
            popup.show(box, Ui.label("Go to", "title"), box, rows);
        });
    }
    /** A line in a list: a name, and something paler at its end. */
    static javafx.scene.control.Button row(String name, String more, Runnable action) {
        javafx.scene.control.Button row = Ui.button(null, action, "row");
        Label text = Ui.label(name), end = Ui.label(more, "dim", "small");
        text.setWrapText(false);
        end.setWrapText(false);
        end.setMinWidth(0);
        javafx.scene.layout.HBox face = new javafx.scene.layout.HBox(8, text, Ui.gap(), end);
        face.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        face.prefWidthProperty().bind(row.widthProperty().subtract(18));
        row.setGraphic(face);
        row.setAccessibleText(name);
        row.setMinWidth(0);
        row.setMaxWidth(Double.MAX_VALUE);
        return row;
    }

    /** The keys Android Studio has for these on Windows. True if it was one of them. */
    boolean pressed(KeyEvent e) {
        boolean ctrl = e.isControlDown(), alt = e.isAltDown(), shift = e.isShiftDown();
        KeyCode key = e.getCode();
        if (alt && !ctrl && !shift && key == KeyCode.ENTER) showFixes();
        else if (shift && !ctrl && !alt && key == KeyCode.F6) rename();
        else if (alt && !ctrl && !shift && key == KeyCode.F7) usages();
        else if (ctrl && !alt && !shift && key == KeyCode.B) goToDeclaration();
        else if (ctrl && !alt && !shift && key == KeyCode.P) parameters();
        else if (ctrl && !alt && !shift && key == KeyCode.N) goToClass();
        else if (ctrl && alt && !shift && key == KeyCode.O) tidyImports();
        else if (ctrl && !alt && !shift && key == KeyCode.F8) files.editor().toggleBreakpoint(files.editor().line());
        else return false;
        return true;
    }
}
