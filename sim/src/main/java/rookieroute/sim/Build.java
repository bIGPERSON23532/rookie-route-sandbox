package rookieroute.sim;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * How a robot is built, where that can be changed: how long and wide it is in metres, how big its wheels are in
 * millimetres, and the gearing of its motors. The four wheels share one gearing, called "wheels".
 */
public record Build(double length, double width, double wheel, Map<String, Gear> gears) {
    public static final String WHEELS = "wheels";
    public static final double SMALLEST = 0.3, LARGEST = 0.457;
    /** goBILDA's motors, by their turns a minute. */
    public static final List<Integer> MOTORS = List.of(30, 43, 60, 84, 117, 223, 312, 435, 1150, 1620, 6000);
    public static final List<Integer> WHEEL_SIZES = List.of(75, 96, 104, 140);
    public static final Build USUAL = new Build(World.ROBOT_SIZE, World.ROBOT_SIZE, 96, Map.of());

    /** A motor, and how many times it turns for each turn of what it moves. */
    public record Gear(int rpm, double ratio) {
        double speed() { return rpm / ratio; }
    }

    public Build { gears = Map.copyOf(gears); }

    /** What each motor is when nobody changed it. */
    public static Gear first(String part) { return switch (part) { case World.LAUNCHER -> new Gear(6000, 1); case World.INTAKE -> new Gear(1150, 1); default -> new Gear(312, 1); }; }
    public Gear gear(String part) { return gears.getOrDefault(part, first(part)); }
    public Build withGear(String part, Gear next) { Map<String, Gear> all = new HashMap<>(gears); if (next.equals(first(part))) all.remove(part); else all.put(part, next); return new Build(length, width, wheel, all); }
    public Build withSize(double length, double width) { return new Build(length, width, wheel, gears); }
    public Build withWheel(double millimetres) { return new Build(length, width, millimetres, gears); }

    /** How many times faster a part moves than with the gearing it came with. */
    double faster(String part) { return gear(part).speed() / first(part).speed(); }
    /** The same for the robot, which also gets faster with bigger wheels. */
    double drives() { return faster(WHEELS) * wheel / USUAL.wheel; }
    /** Encoder ticks for a metre. */
    public double ticksPerMetre() { return World.TICKS_PER_METRE / drives(); }
    /** Metres a second at full power. */
    public double fastest() { return Wheels.MAX_SPEED * drives(); }

    /** Only the robots without a launcher can be made smaller. What a launcher needs around it has a fixed size. */
    public static boolean isSizeFree(RobotSetup.Kind kind) { return !kind.launches; }
    public static List<String> gearedParts(RobotSetup.Kind kind) {
        List<String> parts = new java.util.ArrayList<>(List.of(WHEELS));
        if (kind.hasArm) parts.add(World.ARM);
        if (kind.launches) parts.addAll(List.of(World.INTAKE, World.LAUNCHER));
        return parts;
    }

    /** As one line of text to save. */
    public String saved() {
        String all = gears.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> e.getKey() + "=" + e.getValue().rpm() + "/" + e.getValue().ratio()).collect(Collectors.joining(" "));
        return String.format(Locale.ROOT, "%.4f %.4f %.1f %s", length, width, wheel, all).strip();
    }
    /** Anything that can't be read, or isn't possible, is as usual. */
    public static Build read(String text, RobotSetup.Kind kind) {
        try {
            String[] words = text.strip().split(" ");
            double length = Double.parseDouble(words[0]), width = Double.parseDouble(words[1]), wheel = Double.parseDouble(words[2]);
            Map<String, Gear> gears = new HashMap<>();
            for (int i = 3; i < words.length; i++) {
                String[] gear = words[i].split("[=/]");
                Gear next = new Gear(Integer.parseInt(gear[1]), Double.parseDouble(gear[2]));
                if (gearedParts(kind).contains(gear[0]) && isPossible(next)) gears.put(gear[0], next);
            }
            boolean fits = isSizeFree(kind) && isPossible(length) && isPossible(width);
            return new Build(fits ? length : USUAL.length, fits ? width : USUAL.width, wheel >= 50 && wheel <= 160 ? wheel : USUAL.wheel, gears);
        } catch (NumberFormatException | IndexOutOfBoundsException damaged) { return USUAL; }
    }
    public static boolean isPossible(double size) { return size >= SMALLEST - 1e-9 && size <= LARGEST + 1e-9; }
    public static boolean isPossible(Gear gear) { return gear.rpm > 0 && gear.rpm <= 6000 && gear.ratio >= 0.2 && gear.ratio <= 20; }
}
