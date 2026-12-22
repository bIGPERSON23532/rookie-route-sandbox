package rookieroute.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The parts of the FTC library that the editor suggests, read from suggestions.txt. */
final class Library {
    private Library() {}

    /** A field or method. No params means a field, and an insert of null means just the name, or the name and brackets. */
    record Member(String type, String params, String info, String insert, String example) {}
    /** A class: its import, or an empty text if it doesn't need one. */
    record Type(String from, String info) {}
    record Statement(String label, String info, String insert) {}

    /** What can follow a value of each type and a dot, and what can follow the name of a class and a dot. */
    static final Map<String, Map<String, Member>> MEMBERS = new LinkedHashMap<>(), STATICS = new LinkedHashMap<>();
    static final Map<String, Type> CLASSES = new LinkedHashMap<>(), ANNOTATIONS = new LinkedHashMap<>();
    /** Classes you can make with new, and what comes after their name. */
    static final Map<String, String> NEW = new LinkedHashMap<>();
    static final Map<String, Statement> STATEMENTS = new LinkedHashMap<>();

    static {
        String text;
        try (InputStream in = Library.class.getResourceAsStream("suggestions.txt")) { text = new String(in.readAllBytes(), StandardCharsets.UTF_8); } catch (IOException e) { throw new UncheckedIOException(e); }
        String part = "";
        Map<String, Member> members = null;
        for (String line : text.split("\\R")) {
            if (line.isBlank() || line.startsWith(";")) continue;
            if (line.startsWith("[")) {
                String[] words = line.substring(1, line.length() - 1).split(" "); // [members DcMotorEx < DcMotor] has everything a DcMotor has, too
                part = words[0];
                if (words.length < 2) continue;
                members = new LinkedHashMap<>();
                if (words.length > 3) members.putAll(MEMBERS.get(words[3]));
                (part.equals("members") ? MEMBERS : STATICS).put(words[1], members);
                continue;
            }
            String[] c = java.util.Arrays.copyOf(line.split("\t", -1), 5);
            for (int i = 0; i < c.length; i++) c[i] = c[i] == null ? "" : c[i].replace("\\n", "\n").replace("\\t", "\t");
            switch (part) {
                case "classes" -> CLASSES.put(c[0], new Type(c[1], c[2]));
                case "annotations" -> ANNOTATIONS.put(c[0], new Type(c[1], c[2]));
                case "new" -> NEW.put(c[0], c[1]);
                case "statements" -> STATEMENTS.put(c[0], new Statement(c[0], c[1], c[2]));
                default -> {
                    int bracket = c[0].indexOf('(');
                    String name = bracket < 0 ? c[0] : c[0].substring(0, bracket), params = bracket < 0 ? null : c[0].substring(bracket + 1, c[0].length() - 1);
                    members.put(name, new Member(c[1], params, c[2], c[3].isEmpty() ? null : c[3], c[4]));
                }
            }
        }
    }
}
