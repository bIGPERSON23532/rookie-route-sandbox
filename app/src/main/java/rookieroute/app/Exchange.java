package rookieroute.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import rookieroute.sim.Build;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotSetup.Device;
import rookieroute.sim.RobotSetup.Kind;
import rookieroute.sim.RobotSetup.Type;
import rookieroute.sim.World;

/** Projects as zips: the same ones the sandbox on rookieroute.org has, with the code where Android Studio keeps it and the robot's configuration file. */
final class Exchange {
    static final String JAVA_ROOT = "TeamCode/src/main/java/", OURS = "rookie-route.json";
    private static final int MOST_FILES = 400, LARGEST = 1_000_000, MOST_ENTRIES = 20_000;

    /** What was in a zip. Skipped has the files that were left out, and why. */
    record Found(String name, RobotSetup setup, Place place, Map<String, String> files, List<String> skipped) {}

    private Exchange() {}

    /* ---- Saving ---- */

    static void save(Path zip, String name, RobotSetup setup, Place place, Map<String, String> files) throws IOException {
        Path half = zip.resolveSibling(zip.getFileName() + ".saving");
        try (OutputStream to = Files.newOutputStream(half); ZipOutputStream out = new ZipOutputStream(to)) {
            for (Map.Entry<String, String> f : files.entrySet()) write(out, JAVA_ROOT + pathFor(f.getKey(), f.getValue()), f.getValue());
            String called = name.replaceAll("[^\\w -]", "").strip();
            write(out, (called.isEmpty() ? "robot" : called) + ".xml", toXml(setup));
            write(out, OURS, toJson(name, setup, place));
        }
        Files.move(half, zip, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
    private static void write(ZipOutputStream out, String name, String text) throws IOException { out.putNextEntry(new ZipEntry(name)); out.write(text.getBytes(StandardCharsets.UTF_8)); out.closeEntry(); }

    private static String tag(Type type) {
        return switch (type) { case MOTOR -> "goBILDA5202SeriesMotor"; case SERVO -> "Servo"; case SPINNING_SERVO -> "ContinuousRotationServo"; case IMU -> "ControlHubImuBHI260AP"; case DISTANCE -> "REV_VL53L0X_RANGE_SENSOR"; case COLOR -> "RevColorSensorV3"; case TOUCH -> "RevTouchSensor"; case CAMERA -> "Webcam"; case PINPOINT -> "goBILDAPinpoint"; };
    }
    private static boolean isI2c(Type type) { return type == Type.IMU || type == Type.DISTANCE || type == Type.COLOR || type == Type.PINPOINT; }

    /** The configuration as a Driver Station writes it. */
    static String toXml(RobotSetup setup) {
        StringBuilder x = new StringBuilder("<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>\n<Robot>\n");
        for (Device d : setup.devices()) if (d.type() == Type.CAMERA) x.append("    <Webcam name=\"").append(escape(setup.name(d))).append("\" serialNumber=\"\" />\n");
        x.append("    <LynxUsbDevice name=\"Control Hub Portal\" serialNumber=\"(embedded)\" parentModuleAddress=\"173\">\n");
        for (int hub = 0; hub < 2; hub++) {
            int at = hub;
            List<Device> its = setup.devices().stream().filter(d -> d.hub() == at && d.type() != Type.CAMERA).toList();
            if (hub == 1 && its.isEmpty()) continue;
            x.append("        <LynxModule name=\"").append(hub == 0 ? "Control Hub" : "Expansion Hub 2").append("\" port=\"").append(hub == 0 ? 173 : 2).append("\">\n");
            for (Type type : new Type[] {Type.MOTOR, Type.SERVO, Type.SPINNING_SERVO, Type.TOUCH, Type.IMU, Type.DISTANCE, Type.COLOR, Type.PINPOINT}) for (Device d : its) if (d.type() == type)
                x.append("            <").append(tag(type)).append(" name=\"").append(escape(setup.name(d))).append("\" port=\"").append(isI2c(type) ? 0 : d.port()).append("\"").append(isI2c(type) ? " bus=\"" + d.port() + "\"" : "").append(" />\n");
            x.append("        </LynxModule>\n");
        }
        return x.append("    </LynxUsbDevice>\n</Robot>\n").toString();
    }
    private static String escape(String text) { return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    private static String plain(String text) { return text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&"); }

    /** The website's robot, as near as it has one, and everything of ours under "app". */
    private static String toJson(String name, RobotSetup setup, Place place) {
        boolean tank = setup.kind() == Kind.TANK;
        Map<String, String> roles = new HashMap<>(Map.of(World.LEFT, "left", World.RIGHT, "right", World.FRONT_LEFT, "frontLeft", World.BACK_LEFT, "backLeft", World.FRONT_RIGHT, "frontRight", World.BACK_RIGHT, "backRight"));
        if (setup.kind() == Kind.ARM) { roles.put(World.ARM, "arm"); roles.put(World.CLAW, "claw"); }
        List<String> parts = new ArrayList<>();
        for (Device d : setup.devices()) {
            String type = switch (d.type()) { case MOTOR -> "gobilda312"; case SERVO -> "servo"; case SPINNING_SERVO -> "crservo"; case IMU -> "imu"; case DISTANCE -> "distance"; case COLOR -> "color"; case TOUCH -> "touch"; case PINPOINT -> "pinpoint"; case CAMERA -> null; };
            if (type == null) continue;
            String role = roles.getOrDefault(d.id(), isI2c(d.type()) || d.type() == Type.TOUCH ? "sensor" : "free"), mount = setup.sensor(d) == null ? null : switch (setup.sensor(d).place()) { case BACK -> "back"; case LEFT -> "left"; case RIGHT -> "right"; case CLAW -> "claw"; case ARM_DOWN -> "armDown"; default -> "front"; };
            parts.add("{\"id\":" + quoted(d.id()) + ",\"name\":" + quoted(setup.name(d)) + ",\"type\":\"" + type + "\",\"role\":\"" + role + "\",\"hub\":" + d.hub() + ",\"port\":" + d.port()
                    + (role.equalsIgnoreCase("left") || role.endsWith("Left") ? ",\"mirrored\":true" : "") + (d.type() == Type.MOTOR ? ",\"ratio\":1" : "") + (d.type() == Type.PINPOINT ? ",\"xPod\":100,\"yPod\":-60" : mount == null ? "" : ",\"mount\":\"" + mount + "\"") + "}");
        }
        Map<String, String> app = new TreeMap<>();
        app.put("kind", setup.kind().name());
        app.put("build", setup.build().saved());
        app.put("place", place.saved());
        setup.names().forEach((id, text) -> app.put("name." + id, text));
        setup.saved().forEach((id, text) -> app.put("sensor." + id, text));
        return "{\n  \"name\": " + quoted(name) + ",\n  \"robot\": {\"drive\":\"" + (tank ? "tank" : "mecanum") + "\",\"arm\":" + (setup.kind() == Kind.ARM) + ",\"parts\":[" + String.join(",", parts) + "]},\n  \"app\": {"
                + String.join(",", app.entrySet().stream().map(e -> quoted(e.getKey()) + ":" + quoted(e.getValue())).toList()) + "}\n}\n";
    }
    private static String quoted(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) { if (c == '"' || c == '\\') out.append('\\').append(c); else if (c < 32 || c > 126) out.append(String.format("\\u%04x", (int) c)); else out.append(c); }
        return out.append('"').toString();
    }

    /* ---- Opening ---- */

    private static final Pattern PACKAGE = Pattern.compile("(?m)^[ \\t]*package\\s+([\\w.]+)\\s*;");
    private static final Pattern PUBLIC = Pattern.compile("\\bpublic\\s+(?:(?:final|abstract)\\s+)*(?:class|interface|enum)\\s+([A-Za-z_$][\\w$]*)");

    /** Where a class belongs, going by its package. Nothing in a zip can choose a folder in another way. */
    static String pathFor(String name, String code) {
        String base = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).replaceFirst("(?i)\\.java$", "");
        Matcher in = PACKAGE.matcher(code), type = PUBLIC.matcher(code.replaceAll("(?s)/\\*.*?\\*/|//[^\\n]*", ""));
        if (!base.matches("[A-Za-z_$][\\w$]*")) base = type.find() ? type.group(1) : base.replaceAll("[^\\w$]", "_").replaceFirst("^(?=\\d|$)", "_");
        return (in.find() && in.group(1).matches("[A-Za-z_]\\w*(\\.[A-Za-z_]\\w*){0,14}") ? in.group(1).replace('.', '/') + "/" : "") + base + ".java";
    }

    static Found open(Path zip) throws IOException {
        Map<String, String> files = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        List<String> skipped = new ArrayList<>();
        String xml = null, json = null;
        try (ZipFile in = new ZipFile(zip.toFile())) {
            if (in.size() > MOST_ENTRIES) throw new IOException("There are too many files in it");
            for (var entries = in.entries(); entries.hasMoreElements();) {
                ZipEntry e = entries.nextElement();
                String name = e.getName().replace('\\', '/'), last = name.substring(name.lastIndexOf('/') + 1), lower = last.toLowerCase(java.util.Locale.ROOT);
                // A whole robot controller project also has FTC's own samples, which aren't the team's
                if (e.isDirectory() || name.contains("external/samples/") || name.startsWith("__MACOSX") || ("/" + name).contains("/build/") || !(lower.endsWith(".java") || lower.endsWith(".xml") || last.equals(OURS))) continue;
                String text = read(in, e);
                if (text == null) { skipped.add(last + " (too large)"); continue; }
                if (last.equals(OURS)) json = text;
                else if (lower.endsWith(".xml")) { if (xml == null && text.contains("<Robot")) xml = text; }
                else if (files.size() >= MOST_FILES) skipped.add(last + " (more than " + MOST_FILES + " files)");
                else { String path = pathFor(name, text), before = files.putIfAbsent(path, text); if (before != null && !before.equals(text)) skipped.add(last + " (there are two)"); }
            }
        } catch (java.util.zip.ZipException damaged) { throw new IOException("It isn't a zip, or it is damaged"); }
        if (files.isEmpty()) throw new IOException("There is no .java file in it");
        Map<?, ?> ours = Map.of();
        try { if (json != null && new Json(json).value() instanceof Map<?, ?> map) ours = map; } catch (RuntimeException damaged) { /* the code is still there */ }
        String called = ours.get("name") instanceof String s && !s.isBlank() ? s : zip.getFileName().toString().replaceFirst("(?i)\\.zip$", "");
        Map<?, ?> app = ours.get("app") instanceof Map<?, ?> m ? m : Map.of(), robot = ours.get("robot") instanceof Map<?, ?> m ? m : Map.of();
        Kind kind = null;
        for (Kind k : Kind.values()) if (k.name().equals(app.get("kind"))) kind = k;
        if (kind == null) kind = guess(robot, xml, String.join("\n", files.values()));
        RobotSetup setup = RobotSetup.of(kind);
        if (!app.isEmpty()) {
            Map<String, String> names = new HashMap<>(), sensors = new HashMap<>();
            app.forEach((k, v) -> { if (v instanceof String text && k instanceof String key) { if (key.startsWith("name.")) names.put(key.substring(5), text); if (key.startsWith("sensor.")) sensors.put(key.substring(7), text); } });
            try { setup = named(new RobotSetup(kind, Map.of(), List.of()).withSaved(sensors), names).with(Build.read(app.get("build") instanceof String b ? b : "", kind)); } catch (RuntimeException damaged) { setup = RobotSetup.of(kind); }
        } else if (xml != null) setup = fromXml(xml, setup, skipped);
        Place place = Place.read(app.get("place") instanceof String p ? p : "", kind);
        return new Found(called, setup, place, files, skipped);
    }
    private static String read(ZipFile in, ZipEntry e) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream from = in.getInputStream(e)) {
            byte[] some = new byte[8192];
            for (int n; (n = from.read(some)) > 0;) { out.write(some, 0, n); if (out.size() > LARGEST) return null; } // what a zip says about sizes can be wrong
        }
        return out.toString(StandardCharsets.UTF_8).replaceFirst("^\uFEFF", "").replace("\r\n", "\n");
    }
    /** Names that don't fit are left as they were. */
    private static RobotSetup named(RobotSetup setup, Map<String, String> names) {
        Map<String, String> good = new HashMap<>();
        java.util.Set<String> taken = new java.util.HashSet<>();
        for (Device d : setup.devices()) { String next = names.get(d.id()); if (next == null) taken.add(d.firstName()); }
        for (Device d : setup.devices()) { String next = names.get(d.id()); if (next != null && !next.isBlank() && next.length() <= 60 && !next.matches(".*[\"\\\\\\p{Cntrl}].*") && taken.add(next)) good.put(d.id(), next); }
        return new RobotSetup(setup.kind(), good, setup.sensors(), setup.build());
    }

    /** Which of our robots is nearest. */
    private static Kind guess(Map<?, ?> robot, String xml, String code) {
        if (robot.get("drive") instanceof String drive) return drive.equals("tank") ? Kind.TANK : Kind.ARM;
        String all = (xml == null ? "" : xml) + code;
        int motors = xml == null ? 0 : xml.split("Motor name=|Motor\\s+name=", -1).length - 1;
        if (all.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(launcher|flywheel|shooter).*")) return all.toLowerCase(java.util.Locale.ROOT).matches("(?s).*\"[^\"\\n]*(lift|slide|claw)[^\"\\n]*\".*") ? Kind.FORAGER : Kind.LAUNCHER;
        return motors == 2 || motors == 0 && code.contains("\"left_drive\"") ? Kind.TANK : Kind.ARM;
    }

    private static final Pattern DEVICE = Pattern.compile("<(\\w+)((?:\\s+[\\w:.-]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'))*)\\s*/?>"), ATTRIBUTE = Pattern.compile("([\\w:.-]+)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");
    private static Type typeOf(String tag) {
        for (Type t : Type.values()) if (tag(t).equals(tag)) return t;
        return tag.endsWith("Motor") || tag.contains("SeriesMotor") || tag.startsWith("NeveRest") ? Type.MOTOR : tag.startsWith("LynxEmbeddedIMU") || tag.startsWith("ControlHubImu") ? Type.IMU : null;
    }

    /** Puts a configuration's names on the robot: by name first, then by port, then in order. Sensors are added where there is room. */
    static RobotSetup fromXml(String xml, RobotSetup setup, List<String> skipped) {
        record Given(String name, Type type, int hub, int port) {}
        List<Given> left = new ArrayList<>();
        int hub = 0, modules = 0;
        Matcher m = DEVICE.matcher(xml.replaceAll("(?s)<!--.*?-->", ""));
        while (m.find()) {
            Map<String, String> a = new HashMap<>();
            Matcher each = ATTRIBUTE.matcher(m.group(2));
            while (each.find()) a.put(each.group(1), plain(each.group(2) != null ? each.group(2) : each.group(3)));
            if (m.group(1).equals("LynxModule")) { hub = "173".equals(a.get("port")) || modules == 0 && !xml.contains("\"173\"") ? 0 : 1; modules++; continue; }
            if (m.group(1).equals("Robot") || m.group(1).equals("LynxUsbDevice") || !a.containsKey("name")) continue;
            Type type = typeOf(m.group(1));
            int port = 0;
            try { port = Integer.parseInt(a.getOrDefault(isI2c(type == null ? Type.MOTOR : type) ? "bus" : "port", "0")); } catch (NumberFormatException odd) { /* any port */ }
            if (type == null) skipped.add(a.get("name") + " (" + m.group(1) + " isn't in the simulator)"); else left.add(new Given(a.get("name"), type, hub, port));
        }
        Map<String, String> names = new LinkedHashMap<>();
        for (int pass = 0; pass < 3; pass++) for (Device d : setup.devices()) {
            if (names.containsKey(d.id())) continue;
            int way = pass;
            Given found = left.stream().filter(g -> g.type == d.type() && (way == 0 ? g.name.equals(d.firstName()) : way == 2 || g.hub == d.hub() && g.port == d.port())).findFirst().orElse(null);
            if (found != null) { names.put(d.id(), found.name); left.remove(found); }
        }
        RobotSetup next = setup;
        for (Given g : left) {
            List<RobotSetup.Place> free = g.type.isAdded() ? next.freePlaces(g.type) : List.of();
            if (free.isEmpty()) { skipped.add(g.name + " (no place for it on this robot)"); continue; }
            java.util.Set<String> before = new java.util.HashSet<>(next.devices().stream().map(Device::id).toList());
            next = next.add(g.type, free.get(0));
            next.devices().stream().map(Device::id).filter(id -> !before.contains(id)).forEach(id -> names.put(id, g.name));
        }
        return named(next, names);
    }

    /** Reads JSON into maps, lists, texts, numbers and booleans. */
    private static final class Json {
        private final String text;
        private int at, deep;
        Json(String text) { this.text = text; }
        private char next() { while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++; return at < text.length() ? text.charAt(at) : 0; }
        private void take(char c) { if (next() != c) throw new IllegalArgumentException("at " + at); at++; }
        Object value() {
            if (++deep > 40) throw new IllegalArgumentException("too deep");
            try {
                char c = next();
                if (c == '{') {
                    Map<String, Object> map = new LinkedHashMap<>();
                    at++;
                    if (next() == '}') { at++; return map; }
                    do { next(); String key = string(); take(':'); map.put(key, value()); } while (next() == ',' && at++ >= 0);
                    take('}');
                    return map;
                }
                if (c == '[') {
                    List<Object> list = new ArrayList<>();
                    at++;
                    if (next() == ']') { at++; return list; }
                    do list.add(value()); while (next() == ',' && at++ >= 0);
                    take(']');
                    return list;
                }
                if (c == '"') return string();
                int from = at;
                while (at < text.length() && "+-.eE0123456789truefalsn".indexOf(text.charAt(at)) >= 0) at++;
                String word = text.substring(from, at);
                return switch (word) { case "true" -> true; case "false" -> false; case "null" -> ""; default -> Double.parseDouble(word); };
            } finally { deep--; }
        }
        private String string() {
            take('"');
            StringBuilder out = new StringBuilder();
            for (char c; (c = text.charAt(at++)) != '"';) {
                if (c != '\\') { out.append(c); continue; }
                char e = text.charAt(at++);
                switch (e) { case 'n' -> out.append('\n'); case 't' -> out.append('\t'); case 'r' -> out.append('\r'); case 'b', 'f' -> { } case 'u' -> { out.append((char) Integer.parseInt(text.substring(at, at + 4), 16)); at += 4; } default -> out.append(e); }
            }
            return out.toString();
        }
    }
}
