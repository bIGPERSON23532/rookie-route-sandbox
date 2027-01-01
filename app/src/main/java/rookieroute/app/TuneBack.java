package rookieroute.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rookieroute.sim.Tuned;

/** Writes a tuned value into the code, so it stays. */
final class TuneBack {
    private TuneBack() {}

    /** The code with this value in the field's place, or null if the field isn't in it. */
    static String apply(String code, Tuned.Value value, String text) {
        String name = value.name().substring(value.name().lastIndexOf('.') + 1);
        String owner = value.name().substring(0, value.name().lastIndexOf('.')).replaceAll(".*[.$]", "");
        String masked = Suggest.mask(code).text();
        Matcher type = Pattern.compile("\\b(?:class|enum|interface)\\s+" + Pattern.quote(owner) + "\\b").matcher(masked);
        if (!type.find()) return null;
        Matcher field = Pattern.compile("\\bstatic\\s+[\\w.<>\\[\\]]+\\s+(?:[^;{}()]*?,\\s*)?" + Pattern.quote(name) + "\\b\\s*").matcher(masked);
        if (!field.find(type.end())) return null;
        int at = field.end();
        if (at >= masked.length() || masked.charAt(at) != '=') return code.substring(0, at).stripTrailing() + " = " + literal(value, text, "") + code.substring(at);
        int from = at + 1, depth = 0;
        while (from < code.length() && Character.isWhitespace(code.charAt(from))) from++;
        int to = from;
        for (; to < masked.length(); to++) { char c = masked.charAt(to); if (c == '(' || c == '{' || c == '[') depth++; else if (c == ')' || c == '}' || c == ']') depth--; else if (depth == 0 && (c == ';' || c == ',')) break; }
        String old = code.substring(from, to).stripTrailing();
        return code.substring(0, from) + literal(value, text, old) + code.substring(from + old.length());
    }

    private static String literal(Tuned.Value value, String text, String old) {
        return switch (value.type()) {
            case "double" -> text.matches(".*[.eE].*") || text.equals("NaN") ? text : text + ".0";
            case "float" -> text.replaceFirst("[fF]$", "") + "f";
            case "long" -> text + "L";
            case "String" -> "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
            case "enum" -> old.contains(".") ? old.replaceAll("\\.\\w+$", "." + text) : text;
            default -> text;
        };
    }
}
