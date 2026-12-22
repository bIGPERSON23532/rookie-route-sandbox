package rookieroute.app;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javafx.scene.input.KeyCode;

/** The keyboard as gamepad1. It starts with the website's keys, and Settings can change them. */
final class Pad {
    /** Everything a key can do. A stick or trigger has an axis and a direction (up is negative y, as on a real gamepad), a button its bit in RobotBridge.readGamepad1. */
    enum Input {
        LEFT_UP("Left stick up", KeyCode.W, 1, -1), LEFT_LEFT("Left stick left", KeyCode.A, 0, -1), LEFT_DOWN("Left stick down", KeyCode.S, 1, 1), LEFT_RIGHT("Left stick right", KeyCode.D, 0, 1),
        RIGHT_UP("Right stick up", KeyCode.UP, 3, -1), RIGHT_LEFT("Right stick left", KeyCode.LEFT, 2, -1), RIGHT_DOWN("Right stick down", KeyCode.DOWN, 3, 1), RIGHT_RIGHT("Right stick right", KeyCode.RIGHT, 2, 1),
        LEFT_TRIGGER("Left trigger", KeyCode.Q, 4, 1), RIGHT_TRIGGER("Right trigger", KeyCode.E, 5, 1), LEFT_BUMPER("Left bumper", KeyCode.R, 8), RIGHT_BUMPER("Right bumper", KeyCode.T, 9),
        A("Button A", KeyCode.Z, 0), B("Button B", KeyCode.X, 1), X("Button X", KeyCode.C, 2), Y("Button Y", KeyCode.V, 3),
        DPAD_UP("D-pad up", KeyCode.I, 4), DPAD_DOWN("D-pad down", KeyCode.K, 5), DPAD_LEFT("D-pad left", KeyCode.J, 6), DPAD_RIGHT("D-pad right", KeyCode.L, 7);

        final String label;
        final KeyCode usual;
        private final int axis, way, bit;
        Input(String label, KeyCode usual, int axis, int way) { this.label = label; this.usual = usual; this.axis = axis; this.way = way; bit = -1; }
        Input(String label, KeyCode usual, int bit) { this.label = label; this.usual = usual; this.bit = bit; axis = -1; way = 0; }
    }

    /** Letters in what a key does, so the list stays readable. */
    private static final int LONGEST = 32;
    private static final Set<KeyCode> KEPT = EnumSet.of(KeyCode.ESCAPE, KeyCode.TAB, KeyCode.CONTROL, KeyCode.ALT, KeyCode.ALT_GRAPH, KeyCode.WINDOWS, KeyCode.META, KeyCode.COMMAND, KeyCode.UNDEFINED);

    /** What to tell the student: the keys, what they do, and the gamepad1 names that make them useful. */
    record Hint(Input[] inputs, String text, String... names) {}
    static final Hint[] HINTS = {
        hint("left stick", new Input[] {Input.LEFT_UP, Input.LEFT_LEFT, Input.LEFT_DOWN, Input.LEFT_RIGHT}, "left_stick_x", "left_stick_y"),
        hint("right stick x", new Input[] {Input.RIGHT_LEFT, Input.RIGHT_RIGHT}, "right_stick_x"), hint("right stick y", new Input[] {Input.RIGHT_UP, Input.RIGHT_DOWN}, "right_stick_y"),
        hint("left trigger", new Input[] {Input.LEFT_TRIGGER}, "left_trigger"), hint("right trigger", new Input[] {Input.RIGHT_TRIGGER}, "right_trigger"),
        hint("a", new Input[] {Input.A}, "a"), hint("b", new Input[] {Input.B}, "b"), hint("x", new Input[] {Input.X}, "x"), hint("y", new Input[] {Input.Y}, "y"),
        hint("left bumper", new Input[] {Input.LEFT_BUMPER}, "left_bumper"), hint("right bumper", new Input[] {Input.RIGHT_BUMPER}, "right_bumper"),
        hint("dpad up, down", new Input[] {Input.DPAD_UP, Input.DPAD_DOWN}, "dpad_up", "dpad_down"), hint("dpad left, right", new Input[] {Input.DPAD_LEFT, Input.DPAD_RIGHT}, "dpad_left", "dpad_right"),
    };
    private static Hint hint(String text, Input[] inputs, String... names) { return new Hint(inputs, text, names); }

    /** True if the code reads one of this hint's buttons or sticks, as gamepad1.dpad_up or gamepad1.dpadUpWasPressed(). */
    static boolean isUsed(Hint hint, String code) {
        for (String name : hint.names()) if (reads(name, code)) return true;
        return false;
    }

    private static boolean reads(String name, String code) {
        String method = Pattern.compile("_(\\w)").matcher(name).replaceAll(m -> m.group(1).toUpperCase());
        return Pattern.compile("\\bgamepad1\\s*\\.\\s*(?:" + name + "|" + method + "Was(?:Pressed|Released))\\b").matcher(code).find();
    }

    /** What a comment such as "// right trigger: pick up balls" says this does, or null. */
    static String action(Hint hint, String code) {
        String name = hint.text().replaceFirst("^(right stick) ([xy])$", "$1(?: $2)?");
        Matcher comment = Pattern.compile("(?im)^\\s*(?://|\\*)\\s*" + name + "\\s*:[ \\t]*(\\S.*?)[ \\t\\r]*$").matcher(code);
        if (!comment.find()) return null;
        String action = comment.group(1);
        return action.length() <= LONGEST ? action : action.substring(0, LONGEST - 1).strip() + "…";
    }

    /** Whether a key can be used to drive. The others already mean something else. */
    static boolean allows(KeyCode key) { return !KEPT.contains(key); }

    /** A key's name, short enough for a small box. */
    static String nameOf(KeyCode key) {
        return switch (key) { case LEFT -> "←"; case RIGHT -> "→"; case UP -> "↑"; case DOWN -> "↓"; default -> key.getName(); };
    }

    private final Map<Input, KeyCode> keys = new EnumMap<>(Input.class);
    private final Set<KeyCode> held = EnumSet.noneOf(KeyCode.class);

    Pad() { for (Input input : Input.values()) keys.put(input, input.usual); }

    void setKeys(Map<Input, KeyCode> next) { keys.putAll(next); releaseAll(); }

    /** The keys to show. A stick the code only reads one way doesn't need all four. */
    List<String> keys(Hint hint, String code) {
        Stream<Input> shown = Stream.of(hint.inputs());
        if (hint.inputs().length == 4) {
            boolean across = reads(hint.names()[0], code), along = reads(hint.names()[1], code);
            shown = shown.filter(input -> input.axis == 0 ? across : along);
        }
        return shown.map(input -> nameOf(keys.get(input))).toList();
    }

    boolean uses(KeyCode key) { return keys.containsValue(key); }
    void press(KeyCode key) { held.add(key); }
    void release(KeyCode key) { held.remove(key); }
    void releaseAll() { held.clear(); }

    double[] state() {
        double[] state = new double[7];
        keys.forEach((input, key) -> {
            if (!held.contains(key)) return;
            if (input.axis >= 0) state[input.axis] += input.way;
            else state[6] += 1 << input.bit;
        });
        return state;
    }
}
