package rookieroute.logs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * What a robot wrote down while it ran: numbers and texts over time. Reads WPILOG, RLOG and CSV files. Lists of numbers and
 * poses become columns of their own, such as Robot/Pose/x. Seconds count from the first value.
 */
public final class LogFile {
    /** One thing that was written down. values is null for a text, and texts for a number. True is 1 and false is 0. */
    public record Column(String name, double[] times, double[] values, String[] texts) {
        public boolean isNumber() { return values != null; }
        /** Where the value from this time is, or -1 before the first one. */
        public int indexAt(double seconds) { int i = Arrays.binarySearch(times, seconds); if (i < 0) return -i - 2; while (i + 1 < times.length && times[i + 1] == seconds) i++; return i; }
        public double valueAt(double seconds) { int i = indexAt(seconds); return i < 0 ? Double.NaN : values[i]; }
        public String textAt(double seconds) { int i = indexAt(seconds); return i < 0 ? "" : values == null ? texts[i] : number(values[i]); }
    }
    private static final int MOST_IN_A_LIST = 16;
    private static final long LARGEST = 400L << 20;

    private final String name;
    private final Map<String, Column> columns;
    private final double length;
    /** True if the file stopped in the middle of something, as when a robot is switched off. */
    private final boolean cut;

    private LogFile(String name, Map<String, Column> columns, double length, boolean cut) { this.name = name; this.columns = columns; this.length = length; this.cut = cut; }

    public String name() { return name; }
    public Map<String, Column> columns() { return columns; }
    public Column column(String name) { return columns.get(name); }
    public double seconds() { return length; }
    public boolean wasCut() { return cut; }

    public static LogFile read(Path file) throws IOException {
        if (Files.size(file) > LARGEST) throw new IOException("This file is larger than 400 MB");
        byte[] bytes = Files.readAllBytes(file);
        Builder found = new Builder();
        if (bytes.length == 0) throw new IOException("This file is empty");
        if (bytes.length >= 12 && new String(bytes, 0, 6, StandardCharsets.US_ASCII).equals("WPILOG")) Wpilog.read(bytes, found);
        else if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rlog") || bytes[0] == 1 || bytes[0] == 2) Rlog.read(bytes, found);
        else Csv.read(new String(bytes, StandardCharsets.UTF_8), found);
        return found.build(file.getFileName().toString());
    }

    /** Collects values while a file is read. */
    static final class Builder {
        private static final class Growing {
            final boolean text;
            double[] times = new double[64], values;
            String[] texts;
            int size;
            Growing(boolean text) { this.text = text; if (text) texts = new String[64]; else values = new double[64]; }
            void add(double time, double value, String said) {
                if (size == times.length) { times = Arrays.copyOf(times, size * 2); if (text) texts = Arrays.copyOf(texts, size * 2); else values = Arrays.copyOf(values, size * 2); }
                times[size] = time;
                if (text) texts[size] = said; else values[size] = value;
                size++;
            }
        }
        private final Map<String, Growing> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        boolean cut;

        void number(String name, double time, double value) { Growing g = all.computeIfAbsent(name, n -> new Growing(false)); if (!g.text) g.add(time, value, null); }
        void text(String name, double time, String value) { Growing g = all.computeIfAbsent(name, n -> new Growing(true)); if (g.text) g.add(time, 0, value); }
        void numbers(String name, double time, double[] values) {
            if (values.length > MOST_IN_A_LIST) return;
            for (int i = 0; i < values.length; i++) number(name + "[" + i + "]", time, values[i]);
        }

        LogFile build(String file) throws IOException {
            double from = Double.MAX_VALUE, to = -Double.MAX_VALUE;
            for (Growing g : all.values()) for (int i = 0; i < g.size; i++) { from = Math.min(from, g.times[i]); to = Math.max(to, g.times[i]); }
            if (from > to) throw new IOException("There is nothing in this file that can be shown");
            Map<String, Column> columns = new LinkedHashMap<>();
            for (Map.Entry<String, Growing> each : all.entrySet()) {
                Growing g = each.getValue();
                Integer[] order = new Integer[g.size];
                boolean sorted = true;
                for (int i = 0; i < g.size; i++) { order[i] = i; if (i > 0 && g.times[i] < g.times[i - 1]) sorted = false; }
                double[] times = new double[g.size], values = g.text ? null : new double[g.size];
                String[] texts = g.text ? new String[g.size] : null;
                if (!sorted) Arrays.sort(order, java.util.Comparator.comparingDouble(i -> g.times[i])); // a file may have them in any order
                for (int i = 0; i < g.size; i++) { times[i] = g.times[order[i]] - from; if (g.text) texts[i] = g.texts[order[i]]; else values[i] = g.values[order[i]]; }
                columns.put(each.getKey(), new Column(each.getKey(), times, values, texts));
            }
            return new LogFile(file, columns, to - from, cut);
        }
    }

    public static String number(double value) {
        if (Double.isNaN(value)) return "";
        if (value == Math.rint(value) && Math.abs(value) < 1e9) return String.valueOf((long) value);
        return String.format(Locale.ROOT, Math.abs(value) >= 100 ? "%.1f" : "%.3f", value);
    }

    /* ---- Where the robot was ---- */

    /** How positions in a log are to be read: the size of its unit in metres, from the field's middle or a corner, turned by quarter turns, and degrees or radians. */
    public record Reading(String x, String y, String heading, double unit, boolean fromMiddle, int quarterTurns, boolean degrees) {}

    private static final Pattern X = Pattern.compile("(?i)(.*?[/_. ]|.*(?=X))?(x|pos_?x|x_?pos|pose_?x|robot_?x)(?:[ _]*\\(?(in|inches|m|metres|meters|mm)\\)?)?"), LIST = Pattern.compile("(?i)(.*pose.*)\\[0\\]");

    /** The columns that look like the robot's position, or null. */
    public Reading guess() {
        for (Column column : columns.values()) {
            if (!column.isNumber()) continue;
            String name = column.name, y = null, heading = null;
            var list = LIST.matcher(name);
            if (list.matches()) { y = list.group(1) + "[1]"; heading = list.group(1) + "[2]"; }
            else if (X.matcher(name).matches()) {
                int at = X.matcher(name).replaceFirst("$1").length();
                String before = name.substring(0, at), word = name.substring(at);
                y = before + word.replaceFirst("x(?!.*pos)", "y").replaceFirst("X(?!.*pos)", "Y");
                if (y.equals(name)) y = before + word.replace('x', 'y').replace('X', 'Y');
                for (String one : List.of("heading", "Heading", "rotation", "theta", "yaw", "h", "headingDeg", "heading (deg)", "heading_deg", "headingRad", "heading (rad)")) if (columns.containsKey(before + one)) { heading = before + one; break; }
            }
            if (y == null || !isNumber(y) || y.equals(name)) continue;
            if (!isNumber(heading)) heading = null;
            double[] across = range(column), up = range(columns.get(y));
            double most = Math.max(Math.max(Math.abs(across[0]), Math.abs(across[1])), Math.max(Math.abs(up[0]), Math.abs(up[1])));
            double unit = most > 200 ? 0.001 : most > 4.2 ? 0.0254 : 1, half = 1.83 / unit;
            boolean middle = across[0] < -0.05 * half || up[0] < -0.05 * half || across[1] < half && up[1] < half && across[0] < 0;
            double[] turned = heading == null ? new double[2] : range(columns.get(heading));
            return new Reading(column.name, columns.get(y).name, heading == null ? null : columns.get(heading).name, unit, middle, 0, Math.max(Math.abs(turned[0]), Math.abs(turned[1])) > 13);
        }
        return null;
    }
    private boolean isNumber(String name) { return name != null && columns.containsKey(name) && columns.get(name).isNumber(); }
    private static double[] range(Column column) { double from = Double.MAX_VALUE, to = -Double.MAX_VALUE; for (double v : column.values) if (!Double.isNaN(v)) { from = Math.min(from, v); to = Math.max(to, v); } return new double[] {from, to}; }

    /** The robot's place at a time: metres from the corner of a field that is this large, and radians. Null before the first one. */
    public double[] placeAt(Reading reading, double seconds, double field) {
        Column x = columns.get(reading.x), y = columns.get(reading.y), h = reading.heading == null ? null : columns.get(reading.heading);
        if (x == null || y == null || x.times.length == 0 || y.times.length == 0) return null;
        double turn = reading.degrees ? Math.PI / 180 : 1, half = reading.fromMiddle ? 0 : 72 * 0.0254; // libraries count a field as 144 inches
        double px = between(x, seconds, 0) * reading.unit - half, py = between(y, seconds, 0) * reading.unit - half, ph = h == null ? 0 : between(h, seconds, 2 * Math.PI / turn) * turn;
        for (int i = 0; i < Math.floorMod(reading.quarterTurns, 4); i++) { double was = px; px = -py; py = was; ph += Math.PI / 2; }
        return Double.isNaN(px + py + ph) ? null : new double[] {px + field / 2, py + field / 2, ph};
    }
    /** Between two values, the short way around if it is an angle. */
    private static double between(Column column, double seconds, double around) {
        int i = Math.max(0, column.indexAt(seconds));
        double a = column.values[i];
        if (i + 1 >= column.times.length || seconds <= column.times[i]) return a;
        double span = column.times[i + 1] - column.times[i], change = column.values[i + 1] - a;
        if (around > 0) change = Math.IEEEremainder(change, around);
        return span > 0.5 ? a : a + change * (seconds - column.times[i]) / span; // a long gap isn't a slow move
    }
    /** When the robot first moves, so a log and a simulated run can start together. */
    public double firstMove(Reading reading) {
        double[] from = placeAt(reading, 0, 0);
        if (from == null) return 0;
        for (double t : columns.get(reading.x).times) { double[] now = placeAt(reading, t, 0); if (now != null && Math.hypot(now[0] - from[0], now[1] - from[1]) > 0.02) return t; }
        return 0;
    }

    /* ---- Writing ---- */

    /** Something to save: a number for each time, or a text. */
    public static final class Recording {
        final double[] times;
        final Map<String, double[]> numbers = new LinkedHashMap<>();
        final Map<String, String[]> texts = new LinkedHashMap<>();
        /** Name, then x, y in metres and the heading in radians, one after the other. */
        final Map<String, double[]> poses = new LinkedHashMap<>();
        public Recording(double[] times) { this.times = times; }
        public Recording number(String name, double[] values) { numbers.put(name, values); return this; }
        public Recording text(String name, String[] values) { texts.put(name, values); return this; }
        public Recording pose(String name, double[] values) { poses.put(name, values); return this; }

        /** The end of the file's name says which kind it is. */
        public void save(Path file) throws IOException {
            Files.write(file, file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".csv") ? Csv.write(this).getBytes(StandardCharsets.UTF_8) : Wpilog.write(this));
        }
    }
    static List<String> names(Map<String, ?> map) { return new ArrayList<>(map.keySet()); }
}
