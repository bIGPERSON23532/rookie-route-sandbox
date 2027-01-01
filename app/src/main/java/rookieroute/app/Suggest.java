package rookieroute.app;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rookieroute.app.Library.Member;
import rookieroute.sim.RobotSetup;

/** Works out what could come next in a program. The same rules as on the website, plus the project's own classes. */
final class Suggest {
    /**
     * One line in the list. The detail is a method's parameters and type. The insert is what is typed, with ${} for each
     * place to fill in, needs is a class to import, and more opens the list again right away.
     */
    record Suggestion(String label, String detail, String info, String insert, String needs, boolean more) {
        String typed() { return insert == null ? label : insert; }
    }
    /** Where the word being typed starts, and the suggestions, best first. */
    record Found(int from, List<Suggestion> options) {}
    /** An import to add, and where. */
    record Import(int at, String line) {}
    enum Inside { CODE, STRING, COMMENT }
    record Masked(String text, Inside inside) {}

    private static final List<String> TYPE_WORDS = List.of("double", "int", "boolean", "long", "float");
    private static final String TYPE = "(?:[A-Z]\\w*(?:\\.[A-Z]\\w*)?|" + String.join("|", TYPE_WORDS) + ")(?:\\[\\])?";
    private static final Pattern VARIABLE = Pattern.compile("[{}]|\\b(" + TYPE + ")\\s+([A-Za-z_]\\w*)\\s*(?=[=;,):])"),
            METHOD = Pattern.compile("\\b(void|" + TYPE + ")\\s+([a-z]\\w*)\\s*\\(([^()]*)\\)\\s*(?:throws \\w+\\s*)?\\{"),
            NAME = Pattern.compile("\\bhardwareMap\\s*\\.\\s*(?:(?:get|tryGet)\\(\\s*(\\w+)\\.class\\s*,|(dcMotor|servo|crservo)\\s*\\.\\s*get\\()\\s*\"([\\w ]*)$"),
            IMPORTING = Pattern.compile("(^|\\n)\\s*(import|package)\\b[^\\n]*$"), WORD = Pattern.compile("\\w*$"),
            CHAIN = Pattern.compile("((?:\\w+(?:\\([^()]*\\)|\\[[^\\[\\]]*\\])?\\.)+)$"), TARGET = Pattern.compile("(\\w+)\\s*=[^=]*$"),
            NEW_NAME = Pattern.compile("\\b(?:" + TYPE + "|void|class|extends)\\s+$"), CLASS = Pattern.compile("\\bclass\\s+(\\w+)"), EXTENDS = Pattern.compile("\\bextends\\s+(LinearOpMode|OpMode)\\b");

    /** Methods the SDK calls itself, so there is nothing to call. */
    private static final Set<String> CALLED_FOR_YOU = Set.of("runOpMode", "init", "init_loop", "start", "loop", "stop");
    /** Classes that hardwareMap.get() can be asked for. */
    private static final Set<String> DEVICES = Set.of("DcMotor", "DcMotorEx", "DcMotorSimple", "Servo", "CRServo", "IMU", "DistanceSensor", "ColorSensor", "NormalizedColorSensor", "ColorRangeSensor", "TouchSensor", "WebcamName");

    private Suggest() {}

    /** The code with everything inside strings and comments blanked out, and what the end of it is inside. */
    static Masked mask(String code) {
        StringBuilder text = new StringBuilder(code.length());
        char inside = 'c'; // code, "string", 'char', / line comment, * block comment
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i), next = i + 1 < code.length() ? code.charAt(i + 1) : 0, was = inside;
            if (inside == 'c') {
                if (c == '/' && (next == '/' || next == '*')) inside = next;
                else if (c == '"' || c == '\'') inside = c;
            } else if (c == '\n' && inside != '*') inside = 'c';
            else if (inside == '*' && c == '*' && next == '/' && i > 0) { text.append("  "); i++; inside = 'c'; continue; }
            else if ((inside == '"' || inside == '\'') && c == '\\' && next != 0 && next != '\n') { text.append("  "); i++; continue; }
            else if ((inside == '"' || inside == '\'') && c == inside) inside = 'c';
            boolean plain = c == '\n' || (was == 'c' && inside == 'c') || (c == '"' && (was == '"') != (inside == '"'));
            text.append(plain ? c : ' ');
            if (was == 'c' && inside == '*') { text.append(' '); i++; } // so that /*/ doesn't end it
        }
        return new Masked(text.toString(), inside == 'c' ? Inside.CODE : inside == '"' || inside == '\'' ? Inside.STRING : Inside.COMMENT);
    }

    /** Variables that exist where the code ends, the newest last. Ones from blocks that have closed are gone. */
    private static Map<String, String> variables(String text) {
        Deque<Map<String, String>> blocks = new ArrayDeque<>();
        blocks.add(new LinkedHashMap<>());
        for (Matcher m = VARIABLE.matcher(text); m.find(); ) {
            if (m.group().equals("{")) blocks.addLast(new LinkedHashMap<>());
            else if (m.group().equals("}")) { if (blocks.size() > 1) blocks.removeLast(); }
            else blocks.getLast().put(m.group(2), m.group(1));
        }
        Map<String, String> all = new LinkedHashMap<>();
        for (Map<String, String> block : blocks) block.forEach((name, type) -> { all.remove(name); all.put(name, type); });
        return all;
    }

    /** Methods and fields of a class the student wrote. Statics are the ones that are used with the class's name. */
    private static Map<String, Member> written(String text, Boolean statics, boolean secrets) {
        Map<String, Member> found = new LinkedHashMap<>();
        int depth = 0;
        for (Matcher m = VARIABLE.matcher(text); m.find(); ) {
            if (m.group().equals("{")) { depth++; continue; }
            if (m.group().equals("}")) { depth--; continue; }
            String before = text.substring(startOfStatement(text, m.start()), m.start());
            if (depth == 1 && !before.contains("(") && fits(before, statics, secrets)) found.put(m.group(2), new Member(m.group(1), null, "Made in this project.", null, ""));
        }
        for (Matcher m = METHOD.matcher(text); m.find(); ) {
            String before = text.substring(startOfStatement(text, m.start()), m.start());
            if (!CALLED_FOR_YOU.contains(m.group(2)) && !before.matches("(?s).*\\b(new|return|else)\\b.*") && fits(before, statics, secrets)) found.put(m.group(2), new Member(m.group(1), m.group(3).strip().replaceAll("\\s+", " "), "A method in this project.", null, ""));
        }
        return found;
    }
    private static boolean fits(String modifiers, Boolean statics, boolean secrets) {
        return (statics == null || statics == Pattern.compile("\\bstatic\\b").matcher(modifiers).find()) && (secrets || !Pattern.compile("\\bprivate\\b").matcher(modifiers).find());
    }
    private static int startOfStatement(String text, int at) { return Math.max(text.lastIndexOf(';', at - 1), Math.max(text.lastIndexOf('{', at - 1), text.lastIndexOf('}', at - 1))) + 1; }

    /** Everything that is known about the place in the program. */
    private record Place(Map<String, String> variables, Map<String, Member> own, Map<String, Member> opMode, Map<String, String> classes) {
        Map<String, Member> after(String type) {
            if (type.startsWith("static ")) {
                String name = type.substring(7);
                return classes.containsKey(name) ? written(classes.get(name), true, false) : Library.STATICS.get(name);
            }
            if (type.endsWith("[]")) return Map.of("length", new Member("int", null, "How many there are.", null, ""));
            return classes.containsKey(type) ? written(classes.get(type), false, false) : Library.MEMBERS.get(type);
        }

        /** What can follow "something.", or null. */
        Map<String, Member> afterChain(String chain) {
            List<String> parts = new ArrayList<>(List.of(chain.replaceAll("\\([^()]*\\)", "").split("\\.")));
            Map<String, Member> here = new LinkedHashMap<>(own);
            here.putAll(opMode);
            if (parts.get(0).equals("this")) { if (parts.size() == 1) return here; parts.remove(0); }
            String first = parts.get(0).replaceAll("\\[.*", "");
            String type = variables.containsKey(first) ? variables.get(first) : here.containsKey(first) ? here.get(first).type() : "static " + first;
            for (int i = 0; ; i++) {
                if (parts.get(i).endsWith("]")) type = type.replaceFirst("\\[\\]$", "");
                Map<String, Member> next = after(type);
                if (i == parts.size() - 1) return next;
                Member member = next == null ? null : next.get(parts.get(i + 1).replaceAll("\\[.*", ""));
                if (member == null) return null;
                type = member.type();
            }
        }
    }

    private static Suggestion member(String name, Member m) {
        if (m.params() != null) {
            String insert = m.insert() != null ? m.insert() : m.params().isEmpty() ? "()" : "(${})${}";
            return new Suggestion(name, "(" + m.params() + ") " + m.type(), m.info(), name + insert, null, insert.contains(".${}") || insert.contains(".class, \"${}"));
        }
        return new Suggestion(name, m.type().startsWith("static ") ? "" : m.type(), m.info(), null, null, false);
    }

    /**
     * What could come next, or null if there is nothing useful to say. Asked means the student pressed Ctrl+Space, so an
     * empty word gets a list too. The others are the texts of the project's other files.
     */
    static Found at(String code, int at, boolean asked, RobotSetup setup, Collection<String> others) {
        String before = code.substring(0, at);
        Masked masked = mask(before);
        String text = masked.text();
        if (masked.inside() == Inside.STRING) {
            Matcher name = NAME.matcher(before);
            if (!name.find()) return null;
            String asks = name.group(1) != null ? name.group(1) : Map.of("dcMotor", "DcMotor", "servo", "Servo", "crservo", "CRServo").get(name.group(2)), typed = name.group(3);
            List<Suggestion> names = setup.devices().stream().filter(d -> d.type().isA(asks)).map(d -> new Suggestion(setup.name(d), d.type().className, "A name in this robot's configuration.", null, null, false)).toList();
            return found(at - typed.length(), typed, names);
        }
        if (masked.inside() == Inside.COMMENT || IMPORTING.matcher(text).find()) return null;

        Matcher last = WORD.matcher(text);
        last.find();
        String word = last.group(), start = text.substring(0, last.start());
        int from = last.start();
        if (word.matches("\\d.*")) return null;

        String all = mask(code).text();
        Map<String, String> classes = new LinkedHashMap<>();
        for (String other : others) { String one = mask(other).text(); Matcher name = CLASS.matcher(one); if (name.find()) classes.put(name.group(1), one); }
        Matcher kind = EXTENDS.matcher(all);
        Place place = new Place(variables(start), written(all, null, true), kind.find() ? Library.MEMBERS.get(kind.group(1)) : Map.of(), classes);

        String statement = start.substring(startOfStatement(start, start.length()));
        if (start.endsWith(".")) {
            Matcher chain = CHAIN.matcher(start);
            Map<String, Member> members = chain.find() ? place.afterChain(chain.group(1).substring(0, chain.group(1).length() - 1)) : null;
            if (members == null) return null;
            // hardwareMap.get() is for the class of the variable it goes in.
            Matcher target = TARGET.matcher(statement);
            String wanted = null;
            if (members == Library.MEMBERS.get("HardwareMap") && target.find()) {
                Matcher declared = Pattern.compile("\\b(" + TYPE + ")\\s+" + target.group(1) + "\\s*=[^=]*$").matcher(statement);
                wanted = declared.find() ? declared.group(1) : place.variables().get(target.group(1));
            }
            String part = wanted != null && DEVICES.contains(wanted) ? wanted : "DcMotor";
            return found(from, word, members.entrySet().stream().map(e -> member(e.getKey(), e.getValue())).map(s -> members != Library.MEMBERS.get("HardwareMap") ? s
                    : new Suggestion(s.label(), s.detail().replace("DcMotor", part), s.info(), s.insert().replace("DcMotor", part), s.needs(), s.more())).toList());
        }
        if (start.endsWith("@")) {
            List<Suggestion> notes = new ArrayList<>();
            Library.ANNOTATIONS.forEach((label, type) -> notes.add(new Suggestion(label, "", type.info(), label + "(name = \"${}\")${}", type.from(), false)));
            notes.add(new Suggestion("Override", "", "Says this method replaces one the OpMode already has.", null, null, false));
            return found(from, word, notes);
        }
        if (word.isEmpty() && !asked) return null;
        List<Suggestion> options = new ArrayList<>();
        if (start.matches("(?s).*\\bnew\\s+")) {
            classes.keySet().forEach(name -> options.add(new Suggestion(name, "", "A class in this project.", name + "(${})${}", null, false)));
            Library.NEW.forEach((label, after) -> options.add(new Suggestion(label, "", Library.CLASSES.get(label).info(), label + after, Library.CLASSES.get(label).from(), false)));
            return found(from, word, options);
        }
        boolean extending = start.matches("(?s).*\\bextends\\s+");
        if (extending) for (String base : List.of("LinearOpMode", "OpMode")) options.add(new Suggestion(base, "", Library.CLASSES.get(base).info(), null, Library.CLASSES.get(base).from(), false));
        if (extending) return found(from, word, options);
        // The student is making up a name, so stay out of the way.
        if (NEW_NAME.matcher(start).find()) return null;

        long depth = start.chars().filter(c -> c == '{').count() - start.chars().filter(c -> c == '}').count();
        if (depth <= 0) return found(from, word, words("public", "class", "extends", "import"));
        boolean wantsValue = Pattern.compile("[=(,]|\\breturn\\b").matcher(statement).find();
        List<Suggestion> types = new ArrayList<>();
        classes.keySet().forEach(name -> types.add(new Suggestion(name, "", "A class in this project.", null, null, false)));
        Library.CLASSES.forEach((label, type) -> types.add(new Suggestion(label, "", type.info(), null, type.from(), false)));
        if (depth == 1 && !wantsValue) {
            types.addAll(words(TYPE_WORDS.toArray(String[]::new)));
            types.addAll(words("private", "public", "static", "final", "void"));
            return found(from, word, types);
        }
        List<Map.Entry<String, String>> newest = new ArrayList<>(place.variables().entrySet());
        java.util.Collections.reverse(newest);
        newest.forEach(v -> options.add(new Suggestion(v.getKey(), v.getValue(), "", null, null, false)));
        if (!wantsValue) Library.STATEMENTS.values().forEach(s -> options.add(new Suggestion(s.label(), "", s.info(), s.insert(), null, false)));
        for (Map<String, Member> some : List.of(place.opMode(), place.own())) some.forEach((name, m) -> { if (!(wantsValue && m.type().equals("void")) && !place.variables().containsKey(name)) options.add(member(name, m)); });
        options.addAll(types);
        if (wantsValue) options.addAll(words("true", "false", "new"));
        else { options.addAll(words(TYPE_WORDS.toArray(String[]::new))); options.addAll(words("final", "return", "break")); }
        return found(from, word, options);
    }

    private static List<Suggestion> words(String... labels) { return java.util.Arrays.stream(labels).map(label -> new Suggestion(label, "", "", null, null, false)).toList(); }

    /** Keeps what fits the word, best first. A finished word has nothing left to add, and Enter should start a new line. */
    private static Found found(int from, String word, List<Suggestion> options) {
        List<Suggestion> fitting = options.stream().filter(s -> score(s.label(), word) < 9 && !(s.label().equals(word) && s.insert() == null)).sorted(Comparator.comparingInt(s -> score(s.label(), word))).toList();
        return fitting.isEmpty() ? null : new Found(from, fitting);
    }

    /** How well a word fits, the lowest best: the start, the start in other capitals, the capitals (sP for setPower), or the middle. */
    private static int score(String label, String word) {
        if (label.startsWith(word)) return 0;
        String small = label.toLowerCase(java.util.Locale.ROOT), typed = word.toLowerCase(java.util.Locale.ROOT);
        if (small.startsWith(typed)) return 1;
        StringBuilder humps = new StringBuilder().append(small.charAt(0));
        for (int i = 1; i < label.length(); i++) if (Character.isUpperCase(label.charAt(i)) || label.charAt(i - 1) == '_') humps.append(small.charAt(i));
        if (typed.length() > 1 && humps.toString().startsWith(typed)) return 2;
        return typed.length() > 1 && small.contains(typed) ? 3 : 9;
    }

    /** The line that imports a class and where it goes, or null if the program already has it. */
    static Import importFor(String code, String name) {
        String text = mask(code).text(), all = name.replaceAll("\\w+$", "*");
        Matcher imports = Pattern.compile("(?m)^[ \\t]*import\\s+([\\w.*]+)\\s*;[^\\n]*$").matcher(text);
        int end = -1;
        while (imports.find()) { if (imports.group(1).equals(name) || imports.group(1).equals(all)) return null; end = imports.end(); }
        if (end >= 0) return new Import(end, "\nimport " + name + ";");
        Matcher home = Pattern.compile("(?m)^[ \\t]*package\\s[^\\n]*$").matcher(text);
        return home.find() ? new Import(home.end(), "\n\nimport " + name + ";") : new Import(0, "import " + name + ";\n\n");
    }
}
