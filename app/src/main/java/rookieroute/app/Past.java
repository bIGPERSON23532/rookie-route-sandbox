package rookieroute.app;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rookieroute.logs.LogFile;
import rookieroute.sim.FieldState;
import rookieroute.sim.RobotState;

/** Everything that happened in a run, so it can be watched again and saved: the field, the motors, and every number the code sent. */
final class Past {
    /** One moment, in seconds since INIT. Numbers has the motors' powers and what the code sent. */
    record Moment(double seconds, FieldState field, String telemetry, Map<String, Double> numbers) {}

    static final double EVERY = 1 / 30.0;
    /** Ten minutes. Older moments are dropped. */
    private static final int MOST = 18_000;
    private static final Pattern NUMBER = Pattern.compile("^\\s*(.{1,60}?)\\s*[:=]\\s*(-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?|true|false)\\s*$");

    private final List<Moment> moments = new ArrayList<>();
    private final Set<String> names = new LinkedHashSet<>();
    /** When START was pressed, or -1. */
    private double started = -1;
    private String lastText = "", lastGraphed = "";
    private Map<String, Double> lastNumbers = Map.of();

    /** True if it is time for the next moment. */
    boolean wants(double seconds) { return moments.isEmpty() || seconds >= last().seconds + EVERY - 1e-6; }

    void add(double seconds, FieldState field, String telemetry, String graphed, Map<String, Double> powers) {
        if (!telemetry.equals(lastText) || !graphed.equals(lastGraphed)) { lastText = telemetry; lastGraphed = graphed; lastNumbers = numbers(telemetry + "\n" + graphed); }
        Map<String, Double> all = new LinkedHashMap<>(lastNumbers);
        powers.forEach(all::putIfAbsent);
        names.addAll(all.keySet());
        if (moments.size() == MOST) moments.subList(0, MOST / 10).clear();
        moments.add(new Moment(seconds, field, telemetry, all));
    }
    void start(double seconds) { started = seconds; }

    /** Each line such as "Launcher : 1250.0" as a name and a number. */
    static Map<String, Double> numbers(String text) {
        Map<String, Double> found = new LinkedHashMap<>();
        for (String line : text.split("\n")) {
            Matcher m = NUMBER.matcher(line);
            if (m.matches()) found.putIfAbsent(m.group(1).strip(), switch (m.group(2)) { case "true" -> 1.0; case "false" -> 0.0; default -> Double.parseDouble(m.group(2)); });
        }
        return found;
    }

    boolean isEmpty() { return moments.isEmpty(); }
    Moment first() { return moments.get(0); }
    Moment last() { return moments.get(moments.size() - 1); }
    double started() { return started; }
    List<Moment> moments() { return moments; }
    Set<String> names() { return names; }
    /** The moment at this time, or the nearest one. */
    Moment at(double seconds) {
        int from = 0, to = moments.size() - 1;
        while (from < to) { int middle = (from + to + 1) / 2; if (moments.get(middle).seconds <= seconds + 1e-9) from = middle; else to = middle - 1; }
        return moments.get(from);
    }

    /** As a log AdvantageScope opens, or a CSV. Positions are in metres from the red side's corner, as WPILib has them. */
    void save(Path file) throws IOException {
        int n = moments.size();
        double[] times = new double[n], pose = new double[3 * n];
        String[] telemetry = new String[n];
        Map<String, double[]> numbers = new LinkedHashMap<>();
        for (String name : names) { double[] all = new double[n]; java.util.Arrays.fill(all, Double.NaN); numbers.put(name, all); }
        for (int i = 0; i < n; i++) {
            Moment m = moments.get(i);
            RobotState r = m.field.robot();
            times[i] = m.seconds;
            pose[3 * i] = r.x();
            pose[3 * i + 1] = r.y();
            pose[3 * i + 2] = r.heading();
            telemetry[i] = m.telemetry;
            int at = i;
            m.numbers.forEach((name, value) -> numbers.get(name)[at] = value);
        }
        LogFile.Recording all = new LogFile.Recording(times).pose("Robot/Pose", pose).text("Telemetry", telemetry);
        numbers.forEach((name, values) -> all.number("Values/" + name, values));
        all.save(file);
    }
}
