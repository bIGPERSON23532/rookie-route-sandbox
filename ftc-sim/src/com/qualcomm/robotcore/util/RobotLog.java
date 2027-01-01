package com.qualcomm.robotcore.util;

/** Writes to the robot's log. Here that is System.out, with the level and the tag in front. */
public class RobotLog {
    public static final String TAG = "RobotCore";

    private RobotLog() {}

    public static void v(String format, Object... args) { v(String.format(format, args)); }
    public static void v(String message) { write('V', TAG, message); }
    public static void vv(String tag, String format, Object... args) { vv(tag, String.format(format, args)); }
    public static void vv(String tag, String message) { write('V', tag, message); }
    public static void vv(String tag, Throwable throwable, String format, Object... args) { vv(tag, throwable, String.format(format, args)); }
    public static void vv(String tag, Throwable throwable, String message) { write('V', tag, message + ": " + throwable); }

    public static void d(String format, Object... args) { d(String.format(format, args)); }
    public static void d(String message) { write('D', TAG, message); }
    public static void dd(String tag, String format, Object... args) { dd(tag, String.format(format, args)); }
    public static void dd(String tag, String message) { write('D', tag, message); }
    public static void dd(String tag, Throwable throwable, String format, Object... args) { dd(tag, throwable, String.format(format, args)); }
    public static void dd(String tag, Throwable throwable, String message) { write('D', tag, message + ": " + throwable); }

    public static void i(String format, Object... args) { i(String.format(format, args)); }
    public static void i(String message) { write('I', TAG, message); }
    public static void ii(String tag, String format, Object... args) { ii(tag, String.format(format, args)); }
    public static void ii(String tag, String message) { write('I', tag, message); }
    public static void ii(String tag, Throwable throwable, String format, Object... args) { ii(tag, throwable, String.format(format, args)); }
    public static void ii(String tag, Throwable throwable, String message) { write('I', tag, message + ": " + throwable); }

    public static void w(String format, Object... args) { w(String.format(format, args)); }
    public static void w(String message) { write('W', TAG, message); }
    public static void ww(String tag, String format, Object... args) { ww(tag, String.format(format, args)); }
    public static void ww(String tag, String message) { write('W', tag, message); }
    public static void ww(String tag, Throwable throwable, String format, Object... args) { ww(tag, throwable, String.format(format, args)); }
    public static void ww(String tag, Throwable throwable, String message) { write('W', tag, message + ": " + throwable); }

    public static void e(String format, Object... args) { e(String.format(format, args)); }
    public static void e(String message) { write('E', TAG, message); }
    public static void ee(String tag, String format, Object... args) { ee(tag, String.format(format, args)); }
    public static void ee(String tag, String message) { write('E', tag, message); }
    public static void ee(String tag, Throwable throwable, String format, Object... args) { ee(tag, throwable, String.format(format, args)); }
    public static void ee(String tag, Throwable throwable, String message) { write('E', tag, message + ": " + throwable); }

    public static void logStackTrace(Throwable e) { ee(TAG, e, "stack trace"); }

    private static void write(char level, String tag, String message) { System.out.println(level + "/" + tag + ": " + message); }
}
