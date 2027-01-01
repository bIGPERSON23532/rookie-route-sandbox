package android.util;

/** Android's own log. Here it is System.out, with the level and the tag in front. */
public final class Log {
    private Log() {}

    public static int v(String tag, String message) { return write('V', tag, message); }
    public static int v(String tag, String message, Throwable error) { return write('V', tag, message + ": " + error); }
    public static int d(String tag, String message) { return write('D', tag, message); }
    public static int d(String tag, String message, Throwable error) { return write('D', tag, message + ": " + error); }
    public static int i(String tag, String message) { return write('I', tag, message); }
    public static int i(String tag, String message, Throwable error) { return write('I', tag, message + ": " + error); }
    public static int w(String tag, String message) { return write('W', tag, message); }
    public static int w(String tag, String message, Throwable error) { return write('W', tag, message + ": " + error); }
    public static int e(String tag, String message) { return write('E', tag, message); }
    public static int e(String tag, String message, Throwable error) { return write('E', tag, message + ": " + error); }

    private static int write(char level, String tag, String message) {
        String line = level + "/" + tag + ": " + message;
        System.out.println(line);
        return line.length();
    }
}
