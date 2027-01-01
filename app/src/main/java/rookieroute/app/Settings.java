package rookieroute.app;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import javafx.scene.input.KeyCode;

/** What the app remembers on this computer: everything in the settings panel, and which projects may run without asking. */
final class Settings {
    enum Theme { DARK("Dark"), LIGHT("Light"), WINDOWS("Same as Windows"); final String label; Theme(String label) { this.label = label; } }
    /** Where the list of motors is: beside the code, folded away, or in a window of its own. */
    enum Hardware { OPEN, CLOSED, WINDOW }
    static final int SMALLEST = 11, LARGEST = 26, USUAL_SIZE = 14;
    static final int USUAL_VOLUME = 70, USUAL_DEAD_ZONE = 8, LARGEST_DEAD_ZONE = 30;

    private final Path file;
    private final Properties values = new Properties();

    /** Without a file, nothing is remembered. */
    Settings(Path file) {
        this.file = file;
        if (file == null || !Files.exists(file)) return;
        try (Reader in = Files.newBufferedReader(file)) { values.load(in); } catch (IOException | IllegalArgumentException damaged) { values.clear(); }
    }

    static Path defaultFile() {
        String folder = System.getenv("APPDATA");
        return Path.of(folder == null ? System.getProperty("user.home") : folder, "Rookie Route Sandbox", "settings.properties");
    }

    Theme theme() { return oneOf(Theme.class, "theme", Theme.DARK); }
    void setTheme(Theme next) { set("theme", next.name().toLowerCase(java.util.Locale.ROOT)); }
    /** The theme to draw now. */
    Look look() { return switch (theme()) { case DARK -> Look.DARK; case LIGHT -> Look.LIGHT; case WINDOWS -> windowsIsLight() ? Look.LIGHT : Look.DARK; }; }

    boolean sound() { return isOn("sound", false); }
    void setSound(boolean on) { setOn("sound", on); }
    /** In percent. */
    int volume() { return number("volume", USUAL_VOLUME, 0, 100); }
    void setVolume(int percent) { set("volume", String.valueOf(percent)); }

    int codeSize() { return number("code-size", USUAL_SIZE, SMALLEST, LARGEST); }
    void setCodeSize(int size) { set("code-size", String.valueOf(Math.max(SMALLEST, Math.min(LARGEST, size)))); }
    boolean suggests() { return isOn("suggest", true); }
    void setSuggests(boolean on) { setOn("suggest", on); }
    boolean closesBrackets() { return isOn("close-brackets", true); }
    void setClosesBrackets(boolean on) { setOn("close-brackets", on); }
    boolean wraps() { return isOn("wrap", false); }
    void setWraps(boolean on) { setOn("wrap", on); }

    FieldView.Camera camera() { return oneOf(FieldView.Camera.class, "camera", FieldView.Camera.FREE); }
    void setCamera(FieldView.Camera next) { set("camera", next.name()); }
    boolean glides() { return isOn("glide", true); }
    void setGlides(boolean on) { setOn("glide", on); }
    boolean showsTrail() { return isOn("trail", true); }
    void setShowsTrail(boolean on) { setOn("trail", on); }
    /** Whether the picture of the robot's camera is on the field. */
    boolean showsCamera() { return isOn("camera-picture", true); }
    void setShowsCamera(boolean on) { setOn("camera-picture", on); }
    /** Whether a program may look through this computer's own camera. */
    boolean laptopCamera() { return isOn("laptop-camera", false); }
    void setLaptopCamera(boolean on) { setOn("laptop-camera", on); }
    /** In percent. */
    int deadZone() { return number("dead-zone", USUAL_DEAD_ZONE, 0, LARGEST_DEAD_ZONE); }
    void setDeadZone(int percent) { set("dead-zone", String.valueOf(percent)); }

    Hardware hardware() { return oneOf(Hardware.class, "hardware", Hardware.OPEN); }
    void setHardware(Hardware next) { set("hardware", next.name()); }

    Map<Pad.Input, KeyCode> keys() {
        Map<Pad.Input, KeyCode> keys = new EnumMap<>(Pad.Input.class);
        for (Pad.Input input : Pad.Input.values()) keys.put(input, oneOf(KeyCode.class, "key." + input, input.usual));
        return keys;
    }

    /** Gives something a key. If another one has it, they swap, so no key does two things. */
    void setKey(Pad.Input input, KeyCode key) {
        Map<Pad.Input, KeyCode> now = keys();
        now.forEach((other, its) -> { if (other != input && its == key) values.setProperty("key." + other, now.get(input).name()); });
        set("key." + input, key.name());
    }

    /** Puts everything in the panel back. Trusted projects stay trusted, and the hardware list stays where it is. */
    void reset() {
        values.keySet().removeIf(key -> !key.toString().startsWith("trusted.") && !key.equals("hardware"));
        save();
    }

    /**
     * Whether a project's code may run without asking. This is kept here and not in the project, or a project could say
     * itself that it is safe. When the folder was made is checked too, so one put in the place of another is asked about again.
     */
    boolean trusts(Path folder) { String made = made(folder); return !made.isEmpty() && made.equals(values.getProperty(key(folder))); }
    void trust(Path folder) { set(key(folder), made(folder)); }
    void forget(Path folder) { if (values.containsKey(key(folder))) set(key(folder), null); }

    private static String key(Path folder) { return "trusted." + folder.toAbsolutePath().normalize(); }
    private static String made(Path folder) {
        try { return Files.readAttributes(folder, BasicFileAttributes.class).creationTime().toString(); } catch (IOException e) { return ""; }
    }

    /* ---- Reading and writing. A value that makes no sense counts as missing. ---- */

    private boolean isOn(String key, boolean usual) { String value = values.getProperty(key); return "on".equals(value) || usual && !"off".equals(value); }
    private void setOn(String key, boolean on) { set(key, on ? "on" : "off"); }

    private int number(String key, int usual, int least, int most) {
        try { return Math.max(least, Math.min(most, Integer.parseInt(values.getProperty(key, "").strip()))); } catch (NumberFormatException e) { return usual; }
    }

    private <T extends Enum<T>> T oneOf(Class<T> type, String key, T usual) {
        try { return Enum.valueOf(type, values.getProperty(key, "").toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException e) { return usual; }
    }

    private void set(String key, String value) {
        if (value == null) values.remove(key); else values.setProperty(key, value);
        save();
    }

    private void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            StringWriter text = new StringWriter();
            values.store(text, null);
            Projects.write(file, text.toString());
        } catch (IOException e) { /* only the choice is lost */ }
    }

    /** What Windows is set to for apps. JavaFX 21 can't tell. */
    private static boolean windowsIsLight() {
        try {
            Process ask = new ProcessBuilder(List.of("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize", "/v", "AppsUseLightTheme")).redirectErrorStream(true).start();
            if (!ask.waitFor(2, TimeUnit.SECONDS)) { ask.destroy(); return false; }
            return new String(ask.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.US_ASCII).contains("0x1");
        } catch (IOException e) { return false; } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
    }
}
