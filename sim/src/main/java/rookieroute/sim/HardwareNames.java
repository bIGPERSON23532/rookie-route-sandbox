package rookieroute.sim;

import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds and changes the names a program asks the hardware map for. Other text in quotes is left alone. */
public final class HardwareNames {
    /** A method or field may call the hardware map something else, such as map. */
    private static final Pattern OTHER_NAME = Pattern.compile("\\bHardwareMap\\s+(\\w+)");
    private static final String CALL = "(\\b(?:%s)\\s*\\.\\s*(?:\\w+\\s*\\.\\s*)?(?:get|tryGet)\\s*\\((?:[^;\"()]*,)?\\s*\")([^\"\\n]*)(?=\")";
    private static final Pattern LOST = Pattern.compile("Unable to find a hardware device with (?:the )?name \"([^\"]*)\"(?: and type (\\w+))?");

    private HardwareNames() {}

    private static Matcher calls(String code) {
        Set<String> names = new TreeSet<>(Set.of("hardwareMap"));
        OTHER_NAME.matcher(code).results().forEach(found -> names.add(found.group(1)));
        return Pattern.compile(CALL.replace("%s", String.join("|", names))).matcher(code);
    }

    public static boolean uses(String code, String name) {
        Matcher call = calls(code);
        while (call.find()) if (call.group(2).trim().equals(name)) return true;
        return false;
    }

    /** The first line that asks for this name, counted from 1, or 0. */
    public static int line(String code, String name) {
        Matcher call = calls(code);
        while (call.find()) if (call.group(2).trim().equals(name)) return (int) code.substring(0, call.start(2)).chars().filter(c -> c == '\n').count() + 1;
        return 0;
    }

    public static String replace(String code, String name, String next) {
        return calls(code).replaceAll(call -> Matcher.quoteReplacement(call.group(1) + (call.group(2).trim().equals(name) ? next : call.group(2))));
    }

    /** The name a program asked for, if this is the SDK's message about a name that isn't there. Otherwise null. */
    public static String missing(String message) { Matcher lost = LOST.matcher(message); return lost.find() ? lost.group(1) : null; }

    /** The robot's name most like the one in the message, among devices of the right kind that the code doesn't use yet. */
    public static String closest(String message, RobotSetup setup, String code) {
        Matcher lost = LOST.matcher(message);
        if (!lost.find()) return null;
        String wanted = lost.group(1), type = lost.group(2);
        return setup.devices().stream().filter(d -> type == null || d.type().isA(type)).map(setup::name).filter(name -> !uses(code, name))
                .min(Comparator.comparingInt(name -> distance(wanted, name))).orElse(null);
    }

    /** How many letters to add, remove or change to get from one word to the other. */
    private static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j < row.length; j++) row[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int corner = row[0]++;
            for (int j = 1; j < row.length; j++) {
                int next = Math.min(Math.min(row[j], row[j - 1]) + 1, corner + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
                corner = row[j];
                row[j] = next;
            }
        }
        return row[b.length()];
    }
}
