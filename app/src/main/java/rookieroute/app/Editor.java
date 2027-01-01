package rookieroute.app;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.CodeArea;
import org.fxmisc.richtext.model.TwoDimensional.Bias;
import org.fxmisc.richtext.model.StyleSpan;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import rookieroute.sim.Compiler;

/** The code editor: line numbers, colours, and a red line under mistakes. */
final class Editor extends StackPane {
    private static final Pattern JAVA = Pattern.compile("(?<comment>//[^\\n]*|/\\*[\\s\\S]*?(?:\\*/|$))|(?<string>\"(?:\\\\.|[^\"\\\\\\n])*\"?|'(?:\\\\.|[^'\\\\\\n])*'?)"
            + "|(?<type>@?\\b[A-Z]\\w*)|(?<keyword>\\b(?:abstract|boolean|break|byte|case|catch|char|class|continue|default|do|double|else|enum|extends|false|final|finally|float|for|if|implements|import|instanceof|int|interface|long|new|null|package|private|protected|public|return|short|static|super|switch|this|throw|throws|true|try|void|while)\\b)"
            + "|(?<number>\\b\\d[\\w.]*)");
    private static final Pattern PLACE = Pattern.compile("\\$\\{([^}]*)\\}");
    private static final Pattern INDENT = Pattern.compile("^[ \\t]*");

    /** Finds what could come next. Asked means Ctrl+Space was pressed. */
    interface Helper {
        Suggest.Found suggest(String code, int at, boolean asked);
        /** Asks Java itself what can follow the dot before this word, and calls back later. */
        default void deeper(int from, int at, java.util.function.Consumer<Suggest.Found> then) {}
    }
    /** A place left to fill in after taking a suggestion. The length is of text that is there to be replaced. */
    private record Stop(int at, int length) {}

    private final CodeArea area = new CodeArea();
    /** What the student chose in the settings. */
    record Options(int size, boolean suggests, boolean closesBrackets, boolean wraps) {}
    private Options options = new Options(Settings.USUAL_SIZE, true, true, false);
    private final Helper helper;
    private final SuggestionList list = new SuggestionList(this::take);
    private int wordStart;
    /** What the find bar looks for, or null, and where it is. */
    private Pattern wanted;
    private List<Stop> found = List.of();
    private Runnable foundChanged = () -> {};
    private List<Stop> stops = List.of();
    private List<Compiler.Problem> problems = List.of();
    /** Lines to stop at while debugging, counted from 1, with a condition or an empty text. */
    private final java.util.TreeMap<Integer, String> breakpoints = new java.util.TreeMap<>();
    private Runnable breakpointsChanged = () -> {};
    /** The line a stopped program is at, or 0. */
    private int stoppedAt;
    private java.util.function.IntConsumer clicked = at -> {};

    Editor(String text, Runnable changed, Helper helper) {
        this.helper = helper;
        getStyleClass().add("editor");
        area.replaceText(text);
        area.setParagraphGraphicFactory(this::margin);
        area.getUndoManager().forgetHistory();
        area.moveTo(0);
        area.showParagraphAtTop(0); // filling it in scrolled to the end
        colour();
        area.plainTextChanges().subscribe(change -> {
            int end = change.getPosition() + change.getRemoved().length(), moved = change.getNetLength();
            moveBreakpoints(change.getPosition(), change.getRemoved(), change.getInserted());
            stops = stops.stream().filter(s -> s.at > change.getPosition() && s.at >= end).map(s -> new Stop(s.at + moved, s.length)).toList();
        });
        area.plainTextChanges().subscribe(change -> { problems = List.of(); Platform.runLater(this::colour); });
        area.multiPlainChanges().successionEnds(Duration.ofMillis(500)).subscribe(change -> changed.run());
        area.addEventFilter(KeyEvent.KEY_PRESSED, this::pressed);
        area.addEventFilter(KeyEvent.KEY_TYPED, this::typed);
        area.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            closeSuggestions();
            stops = List.of();
            if (e.isControlDown() && e.getButton() == javafx.scene.input.MouseButton.PRIMARY) { int at = area.hit(e.getX(), e.getY()).getInsertionIndex(); area.moveTo(at); clicked.accept(at); e.consume(); }
        });
        area.addEventFilter(ScrollEvent.SCROLL, e -> closeSuggestions());
        area.focusedProperty().addListener((o, was, is) -> { if (!is) closeSuggestions(); });
        getChildren().addAll(new VirtualizedScrollPane<>(area), list);
    }

    void setOptions(Options next) {
        options = next;
        area.setStyle("-fx-font-size: " + next.size() + "px;");
        area.setWrapText(next.wraps());
        if (!next.suggests()) closeSuggestions();
    }

    /* ---- Line numbers and breakpoints ---- */

    private javafx.scene.Node margin(int paragraph) {
        int line = paragraph + 1;
        javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(6);
        dot.getStyleClass().add(breakpoints.containsKey(line) ? breakpoints.get(line).isEmpty() ? "breakpoint" : "breakpoint-if" : "no-breakpoint");
        StackPane left = new StackPane(dot);
        left.getStyleClass().add("margin-left");
        if (line == stoppedAt) left.getChildren().add(Ui.icon(Ui.ARROW, "stopped-arrow", 0.62));
        javafx.scene.control.Label number = new javafx.scene.control.Label(String.valueOf(line));
        number.getStyleClass().add("lineno");
        number.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        number.setPrefWidth(12 + 9 * String.valueOf(Math.max(99, area.getParagraphs().size())).length());
        number.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        javafx.scene.layout.HBox margin = new javafx.scene.layout.HBox(left, number);
        margin.getStyleClass().add("margin");
        margin.setOnMousePressed(e -> { if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY) toggleBreakpoint(line); e.consume(); });
        margin.setOnContextMenuRequested(e -> { askCondition.accept(line); e.consume(); });
        return margin;
    }
    private java.util.function.IntConsumer askCondition = line -> {};
    /** Runs when breakpoints change, when one's condition is asked for, and when a name is clicked with Ctrl. */
    void listen(Runnable breakpoints, java.util.function.IntConsumer condition, java.util.function.IntConsumer click) { breakpointsChanged = breakpoints; askCondition = condition; clicked = click; }

    java.util.Map<Integer, String> breakpoints() { return breakpoints; }
    void toggleBreakpoint(int line) { setBreakpoint(line, breakpoints.containsKey(line) ? null : ""); }
    /** Null takes it away. */
    void setBreakpoint(int line, String condition) {
        if (line < 1 || line > area.getParagraphs().size()) return;
        if (condition == null) breakpoints.remove(line); else breakpoints.put(line, condition);
        area.recreateParagraphGraphic(line - 1);
        breakpointsChanged.run();
    }
    /** Lines below a change keep their breakpoints. */
    private void moveBreakpoints(int position, String removed, String inserted) {
        int gone = (int) removed.chars().filter(c -> c == '\n').count(), come = (int) inserted.chars().filter(c -> c == '\n').count();
        if (breakpoints.isEmpty() || gone == 0 && come == 0) return;
        var at = area.offsetToPosition(Math.min(position, area.getLength()), Bias.Forward);
        int line = at.getMajor() + 1 + (at.getMinor() == 0 && gone == 0 ? -1 : 0); // a line that is pushed down takes its breakpoint along
        java.util.TreeMap<Integer, String> next = new java.util.TreeMap<>();
        breakpoints.forEach((l, condition) -> next.put(l <= line ? l : Math.max(line, l + come - gone), condition));
        if (next.equals(breakpoints)) return;
        breakpoints.clear();
        breakpoints.putAll(next);
        Platform.runLater(() -> { for (int i = 0; i < area.getParagraphs().size(); i++) area.recreateParagraphGraphic(i); breakpointsChanged.run(); });
    }
    /** Marks the line a stopped program is at. 0 for none. */
    void setStoppedAt(int line) {
        int was = stoppedAt;
        stoppedAt = line;
        for (int each : new int[] {was, line}) if (each > 0 && each <= area.getParagraphs().size()) { area.setParagraphStyle(each - 1, each == stoppedAt ? List.of("stopped-line") : List.of()); area.recreateParagraphGraphic(each - 1); }
        if (line > 0 && line <= area.getParagraphs().size()) { area.moveTo(line - 1, 0); area.showParagraphAtCenter(line - 1); }
    }
    int caret() { return area.getCaretPosition(); }
    /** Selects this text and scrolls to it. */
    void select(int from, int length) { area.selectRange(Math.min(from, area.getLength()), Math.min(from + length, area.getLength())); area.showParagraphAtCenter(area.getCurrentParagraph()); area.requestFocus(); }
    /** Where the caret is in here, for a menu beside it. */
    Bounds caretOnScreen() { return area.getCaretBounds().orElse(null); }
    boolean isFocusedHere() { return area.isFocused(); }

    /* ---- Finding ---- */

    /** Marks every place with this text, and says when their number changes. */
    void find(String text, boolean exact, Runnable changed) {
        wanted = text.isEmpty() ? null : Pattern.compile(Pattern.quote(text), exact ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        foundChanged = changed;
        colour();
    }

    int found() { return found.size(); }
    /** Which one is selected, counted from 1, or 0. */
    int foundNow() {
        for (int i = 0; i < found.size(); i++) if (found.get(i).at == area.getSelection().getStart() && found.get(i).length == area.getSelection().getLength()) return i + 1;
        return 0;
    }

    /** Selects the next one (1), the one before (-1), or the first from here on (0). After the last one it starts again. */
    void findNext(int way) {
        if (found.isEmpty()) { if (way == 0) area.moveTo(area.getSelection().getStart()); return; }
        int from = area.getSelection().getStart() + (way == 1 && foundNow() > 0 ? 1 : 0);
        Stop next = null;
        for (Stop place : found) {
            if (way < 0 ? place.at < from : place.at >= from) { next = place; if (way >= 0) break; }
        }
        if (next == null) next = found.get(way < 0 ? found.size() - 1 : 0);
        area.selectRange(next.at, next.at + next.length);
        area.showParagraphInViewport(area.getCurrentParagraph());
        area.requestFollowCaret();
        foundChanged.run();
    }

    /** Replaces the selected one and goes to the next. If none is selected yet, it only goes there. */
    void replaceFound(String with) {
        if (foundNow() > 0) {
            int at = area.getSelection().getStart();
            alone(() -> area.replaceSelection(with));
            area.moveTo(at + with.length());
            colour();
        }
        findNext(0);
    }

    void replaceAllFound(String with) {
        if (wanted == null || found.isEmpty()) return;
        int line = area.getCurrentParagraph();
        alone(() -> change(wanted.matcher(area.getText()).replaceAll(Matcher.quoteReplacement(with))));
        area.moveTo(Math.min(line, area.getParagraphs().size() - 1), 0);
        colour();
    }

    String selected() { return area.getSelectedText(); }

    /* ---- Whole lines ---- */

    /** Makes a change that is undone in one step. */
    private void alone(Runnable change) {
        area.getUndoManager().preventMerge();
        change.run();
        area.getUndoManager().preventMerge();
    }

    /** The first and last line that are selected, counted from 0. One that is only touched by the end of the selection isn't. */
    private int[] lines() {
        var from = area.offsetToPosition(area.getSelection().getStart(), Bias.Forward);
        var to = area.offsetToPosition(area.getSelection().getEnd(), Bias.Forward);
        return new int[] {from.getMajor(), to.getMinor() == 0 && to.getMajor() > from.getMajor() ? to.getMajor() - 1 : to.getMajor()};
    }

    private List<String> textOf(int[] lines) {
        List<String> all = new ArrayList<>();
        for (int i = lines[0]; i <= lines[1]; i++) all.add(area.getParagraph(i).getText());
        return all;
    }

    /** Puts other text in these lines, and keeps the caret or the selection on them. */
    private void setLines(int[] lines, List<String> next) {
        List<String> now = textOf(lines);
        if (now.equals(next)) return;
        boolean selected = area.getSelection().getLength() > 0;
        int column = area.getCaretColumn(), moved = next.get(0).length() - now.get(0).length();
        alone(() -> area.replaceText(lines[0], 0, lines[1], area.getParagraphLength(lines[1]), String.join("\n", next)));
        if (selected) area.selectRange(lines[0], 0, lines[1], area.getParagraphLength(lines[1]));
        else area.moveTo(lines[0], Math.max(0, Math.min(area.getParagraphLength(lines[0]), column + moved)));
        area.requestFollowCaret();
    }

    /** Puts // before the lines, or takes it away if they all have it. */
    void comment() {
        int[] lines = lines();
        List<String> now = textOf(lines), code = now.stream().filter(l -> !l.isBlank()).toList();
        if (code.isEmpty()) return;
        boolean off = code.stream().allMatch(l -> l.stripLeading().startsWith("//")), one = area.getSelection().getLength() == 0;
        int indent = code.stream().mapToInt(l -> l.length() - l.stripLeading().length()).min().orElse(0);
        setLines(lines, now.stream().map(l -> l.isBlank() ? l : off ? l.replaceFirst("// ?", "") : l.substring(0, indent) + "// " + l.substring(indent)).toList());
        if (one && lines[1] + 1 < area.getParagraphs().size()) area.moveTo(lines[1] + 1, Math.min(area.getCaretColumn(), area.getParagraphLength(lines[1] + 1))); // ready for the next line, as in Android Studio
        area.requestFollowCaret();
    }

    /** Copies the selection, or the line. */
    void duplicate() {
        String text = area.getSelectedText();
        int end = area.getSelection().getEnd(), line = area.getCurrentParagraph(), column = area.getCaretColumn();
        if (!text.isEmpty()) {
            alone(() -> area.insertText(end, text));
            area.selectRange(end, end + text.length());
        } else {
            alone(() -> area.insertText(line, area.getParagraphLength(line), "\n" + area.getParagraph(line).getText()));
            area.moveTo(line + 1, column);
        }
        area.requestFollowCaret();
    }

    /** Moves the lines up (-1) or down (1). */
    void moveLines(int way) {
        int[] lines = lines();
        int other = way < 0 ? lines[0] - 1 : lines[1] + 1;
        if (other < 0 || other >= area.getParagraphs().size()) return;
        List<String> moved = textOf(lines);
        moved.add(way < 0 ? moved.size() : 0, area.getParagraph(other).getText());
        var a = area.offsetToPosition(area.getAnchor(), Bias.Forward);
        int first = Math.min(other, lines[0]), last = Math.max(other, lines[1]), line = area.getCurrentParagraph(), column = area.getCaretColumn();
        alone(() -> area.replaceText(first, 0, last, area.getParagraphLength(last), String.join("\n", moved)));
        if (a.getMajor() == line && a.getMinor() == column) area.moveTo(line + way, column);
        else area.selectRange(lines[0] + way, 0, lines[1] + way, area.getParagraphLength(lines[1] + way));
        area.requestFollowCaret();
    }

    private void indentLines(int way) {
        int[] lines = lines();
        setLines(lines, textOf(lines).stream().map(l -> way > 0 ? l.isBlank() ? l : "    " + l : l.replaceFirst("^(?: {1,4}|\t)", "")).toList());
    }

    /** Lines up the selected lines, or the whole file. */
    void tidy() {
        String now = area.getText(), next = Tidy.tidy(now);
        if (next.equals(now)) return;
        int line = area.getCurrentParagraph();
        if (area.getSelection().getLength() > 0) {
            int[] lines = lines();
            setLines(lines, List.of(next.split("\n", -1)).subList(lines[0], lines[1] + 1));
            return;
        }
        // The caret stays behind the same letter.
        int letters = area.getParagraph(line).getText().substring(0, area.getCaretColumn()).replaceAll("\\s", "").length(), column = 0;
        alone(() -> change(next));
        String text = area.getParagraph(line).getText();
        while (column < text.length() && (letters > 0 || column == 0 && text.isBlank())) if (!Character.isWhitespace(text.charAt(column++))) letters--;
        area.moveTo(line, column);
        area.requestFollowCaret();
    }

    /** The shortcuts, with the keys Android Studio has on Windows. */
    private boolean shortcut(KeyEvent e) {
        boolean ctrl = e.isControlDown(), alt = e.isAltDown(), shift = e.isShiftDown();
        KeyCode key = e.getCode();
        if (ctrl && !alt && !shift && (key == KeyCode.SLASH || key == KeyCode.DIVIDE)) comment();
        else if (ctrl && !alt && !shift && key == KeyCode.D) duplicate();
        else if (ctrl && alt && !shift && key == KeyCode.L) tidy();
        else if (alt && shift && !ctrl && (key == KeyCode.UP || key == KeyCode.DOWN)) moveLines(key == KeyCode.UP ? -1 : 1);
        else if (key == KeyCode.TAB && !ctrl && !alt && (shift || stops.isEmpty() && !list.isOpen() && area.getSelection().getLength() > 0)) indentLines(shift ? -1 : 1);
        else return false;
        list.close();
        stops = List.of();
        return true;
    }

    /* ---- Brackets ---- */

    /** Types both halves of a pair, where the second half can't get in the way. */
    private boolean typePair(String typed) {
        String pair = switch (typed) { case "(" -> "()"; case "[" -> "[]"; case "\"" -> "\"\""; default -> null; };
        int at = area.getCaretPosition();
        if (pair == null || !options.closesBrackets() || area.getSelection().getLength() > 0) return false;
        if (at < area.getLength() && !" \n;,)]}".contains(area.getText(at, at + 1))) return false;
        if (Suggest.mask(area.getText(0, at)).inside() != Suggest.Inside.CODE) return false;
        area.insertText(at, pair);
        area.moveTo(at + 1);
        return true;
    }

    /** Backspace inside an empty pair takes out both halves. */
    private boolean deletePair() {
        int at = area.getCaretPosition();
        if (!options.closesBrackets() || area.getSelection().getLength() > 0 || at == 0 || at >= area.getLength()) return false;
        if (!List.of("()", "[]", "\"\"").contains(area.getText(at - 1, at + 1))) return false;
        area.deleteText(at - 1, at + 1);
        return true;
    }

    /** Whether a { is still waiting for its }. */
    private boolean needsBrace() {
        String code = Suggest.mask(area.getText()).text();
        return code.chars().filter(c -> c == '{').count() > code.chars().filter(c -> c == '}').count();
    }

    /* ---- Suggestions ---- */

    boolean isSuggesting() { return list.isOpen(); }
    List<Suggest.Suggestion> suggestions() { return list.options(); }
    void closeSuggestions() { list.close(); }

    private void suggest(boolean asked) {
        if (!asked && !options.suggests()) return;
        int at = area.getCaretPosition();
        Suggest.Found found = area.getSelection().getLength() > 0 ? null : helper.suggest(area.getText(), at, asked);
        if (found == null) {
            list.close();
            int from = at;
            String now = area.getText();
            while (from > 0 && Character.isJavaIdentifierPart(now.charAt(from - 1))) from--;
            if (from > 0 && now.charAt(from - 1) == '.' && area.getSelection().getLength() == 0) helper.deeper(from, at, later -> { if (later != null && area.getCaretPosition() == at && area.getText().equals(now) && area.isFocused()) show(later, at); });
            return;
        }
        show(found, at);
    }

    private void show(Suggest.Found found, int at) {
        wordStart = found.from();
        list.open(found.options());
        // Under the start of the word, or above it where there is no room below.
        Bounds word = area.getCaretBounds().map(this::screenToLocal).orElse(null);
        if (word == null) { list.close(); return; } // scrolled out of sight
        double letter = at == wordStart ? 0 : area.getCharacterBoundsOnScreen(wordStart, wordStart + 1).map(b -> word.getMinX() - screenToLocal(b).getMinX()).orElse(0.0);
        list.applyCss();
        double width = Math.min(SuggestionList.WIDTH, getWidth() - 16), height = list.prefHeight(width);
        double x = Math.max(8, Math.min(getWidth() - width - 8, word.getMinX() - letter - 14)), below = word.getMaxY() + 4;
        list.resizeRelocate(x, below + height > getHeight() && word.getMinY() - height - 4 > 0 ? word.getMinY() - height - 4 : below, width, height);
    }

    private void take(Suggest.Suggestion s) {
        list.close();
        int from = wordStart, to = area.getCaretPosition();
        if (s.needs() != null) {
            Suggest.Import add = Suggest.importFor(area.getText(), s.needs());
            if (add != null) { area.insertText(add.at(), add.line()); from += add.line().length(); to += add.line().length(); }
        }
        String text = s.typed();
        // The brackets are already there when a name is changed.
        if (text.startsWith(s.label() + "(") && to < area.getLength() && area.getText(to, to + 1).equals("(")) text = s.label();
        Matcher indent = INDENT.matcher(area.getParagraph(area.offsetToPosition(from, Bias.Forward).getMajor()).getText());
        indent.find();
        text = text.replace("\n", "\n" + indent.group()).replace("\t", "    ");
        List<Stop> places = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        Matcher place = PLACE.matcher(text);
        int last = 0;
        while (place.find()) {
            plain.append(text, last, place.start());
            places.add(new Stop(from + plain.length(), place.group(1).length()));
            plain.append(place.group(1));
            last = place.end();
        }
        plain.append(text.substring(last));
        List<Stop> outer = stops; // a suggestion taken inside another one's brackets comes back to those
        area.replaceText(from, to, plain.toString());
        if (!places.isEmpty()) {
            List<Stop> rest = new ArrayList<>(places);
            if (!outer.isEmpty()) rest.addAll(stops);
            stops = rest;
            nextStop();
        }
        area.requestFollowCaret();
        area.requestFocus();
        if (s.more()) Platform.runLater(() -> suggest(true));
    }

    private void nextStop() {
        Stop next = stops.get(0);
        stops = List.copyOf(stops.subList(1, stops.size()));
        area.selectRange(next.at, next.at + next.length);
        area.requestFollowCaret();
    }

    /** Typing the ) or " that a suggestion already put there moves past it, as in Android Studio. */
    private boolean typeOver(String typed) {
        int at = area.getCaretPosition();
        if (!(typed.equals(")") || typed.equals("]") || typed.equals("\"")) || area.getSelection().getLength() > 0 || at >= area.getLength() || !area.getText(at, at + 1).equals(typed)) return false;
        if (typed.equals("\"")) {
            if (Suggest.mask(area.getText(0, at)).inside() != Suggest.Inside.STRING) return false;
        } else {
            String line = Suggest.mask(area.getParagraph(area.getCurrentParagraph()).getText()).text();
            char close = typed.charAt(0), opens = close == ')' ? '(' : '[';
            if (line.chars().filter(c -> c == opens).count() > line.chars().filter(c -> c == close).count()) return false;
            // The end of a filled-in part, such as an if's condition, goes on to the next part.
            if (close == ')' && !stops.isEmpty() && !(at + 1 < area.getLength() && area.getText(at + 1, at + 2).equals(")"))) { nextStop(); return true; }
        }
        area.moveTo(at + 1);
        stops = stops.stream().filter(s -> s.at > at + 1).toList();
        return true;
    }

    private void typed(KeyEvent e) {
        String typed = e.getCharacter();
        if (typed.isEmpty() || e.isShortcutDown() && !e.isAltDown()) return;
        if (typed.charAt(0) == '\b' || typed.charAt(0) == 127) { if (list.isOpen()) Platform.runLater(() -> suggest(false)); return; }
        if (typed.charAt(0) < 32) return;
        if (typeOver(typed)) { e.consume(); list.close(); return; }
        if (typePair(typed)) e.consume();
        Platform.runLater(() -> suggest(false)); // once the letter is in
    }

    /** Keys the open list takes. */
    private boolean steer(KeyEvent e) {
        switch (e.getCode()) {
            case UP -> list.move(-1);
            case DOWN -> list.move(1);
            case ENTER, TAB -> take(list.chosen());
            case ESCAPE -> list.close();
            case LEFT, RIGHT, HOME, END, PAGE_UP, PAGE_DOWN -> { list.close(); return false; }
            default -> { return false; }
        }
        return true;
    }

    private void pressed(KeyEvent e) {
        if (shortcut(e)) { e.consume(); return; }
        if (e.getCode() == KeyCode.SPACE && e.isControlDown()) { suggest(true); e.consume(); return; }
        if (e.getCode() == KeyCode.BACK_SPACE && !e.isControlDown() && deletePair()) { e.consume(); list.close(); return; }
        if (list.isOpen() && !e.isControlDown() && !e.isAltDown() && !e.isShiftDown() && steer(e)) { e.consume(); return; }
        if (e.getCode() == KeyCode.TAB && !e.isControlDown() && !e.isShiftDown() && !stops.isEmpty()) { nextStop(); e.consume(); return; }
        if (e.getCode() == KeyCode.ESCAPE || e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.ENTER) stops = List.of();
        if (e.getCode() == KeyCode.TAB && !e.isControlDown() && !e.isShiftDown() && area.getSelection().getLength() == 0) {
            area.replaceSelection("    ");
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER && !e.isControlDown()) {
            String before = area.getParagraph(area.getCurrentParagraph()).getText().substring(0, area.getCaretColumn());
            Matcher indent = INDENT.matcher(before);
            indent.find();
            boolean opens = before.stripTrailing().endsWith("{");
            area.replaceSelection("\n" + indent.group() + (opens ? "    " : ""));
            int at = area.getCaretPosition();
            if (opens && options.closesBrackets() && needsBrace() && area.getParagraph(area.getCurrentParagraph()).getText().substring(area.getCaretColumn()).isBlank()) {
                area.insertText(at, "\n" + indent.group() + "}");
                area.moveTo(at);
            }
            area.requestFollowCaret();
            e.consume();
        } else if (e.getCode() == KeyCode.CLOSE_BRACKET && e.isShiftDown() && !e.isControlDown()) {
            String before = area.getParagraph(area.getCurrentParagraph()).getText().substring(0, area.getCaretColumn());
            if (before.length() >= 4 && before.isBlank() && area.getSelection().getLength() == 0) area.deleteText(area.getCaretPosition() - 4, area.getCaretPosition());
        }
    }

    String text() { return area.getText(); }
    void setText(String text) { area.replaceText(text); area.getUndoManager().forgetHistory(); area.moveTo(0); area.requestFollowCaret(); }
    void focus() { area.requestFocus(); }
    /** Changes only the part that is different, so undo works and the caret stays. */
    void change(String next) {
        String now = area.getText();
        int from = 0, end = 0, most = Math.min(now.length(), next.length());
        while (from < most && now.charAt(from) == next.charAt(from)) from++;
        while (end < most - from && now.charAt(now.length() - 1 - end) == next.charAt(next.length() - 1 - end)) end++;
        if (from < now.length() - end || from < next.length() - end) area.replaceText(from, now.length() - end, next.substring(from, next.length() - end));
    }
    /** The same, as one step that is undone by itself. */
    void goBackTo(String older) { alone(() -> change(older)); }
    int line() { return area.getCurrentParagraph() + 1; }
    void type(String text) { area.insertText(area.getCaretPosition(), text); Platform.runLater(() -> suggest(false)); }
    void caretToEndOfLine(int line) { area.moveTo(line - 1, area.getParagraphLength(line - 1)); area.requestFollowCaret(); }

    void showProblems(List<Compiler.Problem> found) {
        if (found.equals(problems)) return;
        problems = found;
        colour();
    }

    /** Selects a line and scrolls to it. */
    void goTo(int line) {
        int paragraph = Math.min(line, area.getParagraphs().size()) - 1;
        area.showParagraphAtCenter(paragraph);
        area.moveTo(paragraph, 0);
        area.selectLine();
        area.requestFocus();
    }

    private void colour() {
        String text = area.getText();
        found = List.of();
        if (wanted != null) {
            List<Stop> places = new ArrayList<>();
            for (Matcher m = wanted.matcher(text); m.find(); ) places.add(new Stop(m.start(), m.end() - m.start()));
            found = places;
        }
        foundChanged.run();
        if (text.isEmpty()) return;
        StyleSpans<Collection<String>> spans = syntax(text);
        if (!found.isEmpty()) {
            StyleSpansBuilder<Collection<String>> marks = new StyleSpansBuilder<>();
            int end = 0;
            for (Stop place : found) { marks.add(List.of(), place.at - end).add(List.of("found"), place.length); end = place.at + place.length; }
            spans = spans.overlay(marks.add(List.of(), text.length() - end).create(), (code, mark) -> mark.isEmpty() ? code : join(code, mark));
        }
        for (Compiler.Problem p : problems) {
            int start = Math.min(Math.max(0, p.start()), text.length() - 1), end = Math.min(text.length(), Math.max(p.end(), start + 1));
            if (text.charAt(start) == '\n' && start > 0) start--; // so a missing ; at the end of a line shows
            StyleSpansBuilder<Collection<String>> mark = new StyleSpansBuilder<>();
            mark.add(List.of(), start).add(List.of("mistake"), end - start).add(List.of(), text.length() - end);
            spans = spans.overlay(mark.create(), (code, wrong) -> wrong.isEmpty() ? code : join(code, wrong));
        }
        // Only the part that is different, because every line that is set again is also drawn again.
        StyleSpans<Collection<String>> old = area.getStyleSpans(0, text.length());
        int from = same(old, spans, false), to = text.length() - same(old, spans, true);
        if (from < to) area.setStyleSpans(from, spans.subView(from, to));
    }

    /** How many characters look the same in both, counted from the start or from the end. */
    private static int same(StyleSpans<Collection<String>> a, StyleSpans<Collection<String>> b, boolean fromEnd) {
        int i = 0, j = 0, leftA = 0, leftB = 0, count = 0;
        StyleSpan<Collection<String>> spanA = null, spanB = null;
        while (true) {
            while (leftA == 0) { if (i == a.getSpanCount()) return count; spanA = a.getStyleSpan(fromEnd ? a.getSpanCount() - 1 - i : i); i++; leftA = spanA.getLength(); }
            while (leftB == 0) { if (j == b.getSpanCount()) return count; spanB = b.getStyleSpan(fromEnd ? b.getSpanCount() - 1 - j : j); j++; leftB = spanB.getLength(); }
            if (!List.copyOf(spanA.getStyle()).equals(List.copyOf(spanB.getStyle()))) return count;
            int both = Math.min(leftA, leftB);
            leftA -= both;
            leftB -= both;
            count += both;
        }
    }

    private static Collection<String> join(Collection<String> a, Collection<String> b) {
        List<String> all = new java.util.ArrayList<>(a);
        all.addAll(b);
        return all;
    }

    private static StyleSpans<Collection<String>> syntax(String text) {
        Matcher found = JAVA.matcher(text);
        StyleSpansBuilder<Collection<String>> spans = new StyleSpansBuilder<>();
        int last = 0;
        while (found.find()) {
            String kind = null;
            for (String name : new String[] {"comment", "string", "type", "keyword", "number"}) if (found.group(name) != null) kind = name;
            spans.add(Collections.emptyList(), found.start() - last);
            spans.add(List.of(kind), found.end() - found.start());
            last = found.end();
        }
        return spans.add(Collections.emptyList(), text.length() - last).create();
    }
}
