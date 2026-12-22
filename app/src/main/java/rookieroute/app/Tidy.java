package rookieroute.app;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lines code up the way Android Studio does. It changes only spaces at the ends of lines and between words, so every line stays where it is. */
final class Tidy {
    private static final String GAP = "[ \\t]*";
    /** Where one space belongs: after the first group, before the second one. */
    private static final Pattern[] SPACED = {
        Pattern.compile("(\\b(?:if|for|while|switch|catch))" + GAP + "(\\()"), Pattern.compile("([\\w)])" + GAP + "(\\{)"),
        Pattern.compile("(\\})" + GAP + "((?:else|catch|finally|while)\\b)"), Pattern.compile("([,;])" + GAP + "([\\w\"(!{@-])"),
        Pattern.compile("([\\w)\\]\"])" + GAP + "((?:==|!=|<=|>=|&&|\\|\\||[-+*/%]=|=)(?!=))"), Pattern.compile("((?<=[\\w)\\]\" \\t])(?:==|!=|<=|>=|&&|\\|\\||[-+*/%]=|=))" + GAP + "([\\w\"(!{.-])"),
    };
    private static final Pattern LABEL = Pattern.compile("(?:case\\b.*|default\\s*):.*"), BODY_NEXT = Pattern.compile("(?s)(?:\\}\\s*)?(?:(?:else\\s+)?(?:if|for|while)\\b.*\\)|else|do)");

    /** Something that is still open. Lines inside it start at "inner", and its closing bracket at "outer". A block inside other brackets keeps the statement it is in. */
    private record Open(char bracket, int outer, int inner, boolean choices, String before, int start) {}

    private Tidy() {}

    static String tidy(String code) {
        List<String> done = new ArrayList<>();
        Deque<Open> open = new ArrayDeque<>();
        boolean comment = false; // inside a comment that goes on over several lines
        String statement = ""; // what has been read of the one that hasn't ended yet
        int start = 0; // where that statement starts
        for (String raw : code.split("\n", -1)) {
            int end = comment ? raw.indexOf("*/") : 0;
            if (comment && end < 0) {
                String text = raw.strip();
                done.add(text.startsWith("*") ? " ".repeat(indentOf(done) + (last(done).startsWith("/*") ? 1 : 0)) + text : raw.stripTrailing());
                continue;
            }
            String text = comment ? raw : space(raw.strip()), plain = comment ? " ".repeat(end + 2) + Suggest.mask(raw.substring(end + 2)).text() : Suggest.mask(text).text();
            boolean wasComment = comment, blank = plain.isBlank();
            comment = Suggest.mask((comment ? raw.substring(end + 2) : text) + "\n").inside() == Suggest.Inside.COMMENT;
            String words = plain.strip();

            Open top = open.peek();
            boolean closes = !blank && top != null && !wasComment && "})]".indexOf(plain.charAt(0)) >= 0, label = LABEL.matcher(words).matches() && top != null && top.choices;
            int indent;
            if (closes) indent = top.outer;
            else if (statement.isEmpty() || top != null && top.bracket != '{') indent = top == null ? 0 : top.inner - (label ? 4 : 0);
            else if (words.startsWith("{")) indent = start;
            else if (BODY_NEXT.matcher(statement).matches()) { indent = start + 4; if (!blank) { statement = ""; } }
            else indent = start + 8;
            if (wasComment) done.add(text.strip().startsWith("*") ? " ".repeat(indentOf(done) + (last(done).startsWith("/*") ? 1 : 0)) + text.strip() : raw.stripTrailing());
            else done.add(text.isEmpty() ? "" : " ".repeat(indent) + text);
            if (blank) continue;

            if (statement.isEmpty()) start = indent;
            for (char c : words.toCharArray()) {
                if (c == '(' || c == '[') open.push(new Open(c, indent, indent + 8, false, "", 0));
                else if (c == '{') {
                    boolean list = open.peek() != null && open.peek().bracket != '{', choices = statement.startsWith("switch");
                    int outer = list ? indent : start;
                    open.push(new Open(c, outer, outer + (choices ? 8 : 4), choices, list ? statement + "{" : "", start));
                    statement = "";
                    start = open.peek().inner;
                    continue;
                } else if ((c == ')' || c == ']' || c == '}') && !open.isEmpty()) {
                    Open closed = open.pop();
                    if (closed.bracket == '{') {
                        statement = closed.before;
                        start = !statement.isEmpty() ? closed.start : closes ? indent : open.peek() == null ? 0 : open.peek().inner;
                        if (statement.isEmpty()) continue;
                    }
                }
                boolean between = open.peek() == null || open.peek().bracket == '{';
                if (between && c == ';') { statement = ""; start = open.peek() == null ? 0 : open.peek().inner; }
                else if (!statement.isEmpty() || c != ' ') statement += c;
            }
            statement = statement.strip();
            boolean between = open.peek() == null || open.peek().bracket == '{';
            if (between && (label && words.endsWith(":") || statement.startsWith("@") && !words.matches(".*[=,]") || statement.endsWith(","))) statement = "";
            else if (!statement.isEmpty()) statement += " ";
            statement = statement.isBlank() ? "" : statement.strip() + (between ? "" : " ");
        }
        String result = String.join("\n", done);
        // Whatever strange code this is, only its spaces may change.
        return result.replaceAll("\\s", "").equals(code.replaceAll("\\s", "")) ? result : code;
    }

    /** One space around the things that have them in Android Studio. Text in quotes and comments stays as it is. */
    private static String space(String line) {
        for (Pattern pattern : SPACED) {
            String plain = Suggest.mask(line).text();
            StringBuilder next = new StringBuilder();
            int from = 0;
            for (Matcher m = pattern.matcher(plain); m.find(from); from = m.start(2)) {
                if (m.start(2) <= from && from > 0) break;
                next.append(line, from, m.end(1)).append(line.substring(m.end(1), m.start(2)).isBlank() ? " " : line.substring(m.end(1), m.start(2)));
            }
            line = next.append(line.substring(from)).toString();
        }
        return line;
    }

    private static String last(List<String> lines) { return lines.isEmpty() ? "" : lines.get(lines.size() - 1).strip(); }
    private static int indentOf(List<String> lines) {
        String line = lines.isEmpty() ? "" : lines.get(lines.size() - 1);
        return line.length() - line.stripLeading().length();
    }
}
