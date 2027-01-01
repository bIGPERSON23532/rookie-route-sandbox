package rookieroute.libs;

import ftcsim.RobotBridge;

/**
 * Robot time for code that reads Java's own clock, such as Pedro Pathing. Robot time stands still while code works, but two
 * reads of a clock are never at the same moment, so each read moves it on a little.
 */
public final class Clock {
    private static final long READ_NS = 2000;
    /** After this many reads without waiting, a program is in a loop that waits for the clock itself. */
    private static final int MOST_READS = 1000;

    private static RobotBridge bridge;
    private static int reads;
    private static long last;

    private Clock() {}

    public static void use(RobotBridge host) {
        bridge = host;
        reads = 0;
        last = 0;
    }

    public static void waited() { reads = 0; }

    public static long nanoTime() {
        if (bridge == null) return java.lang.System.nanoTime();
        if (++reads > MOST_READS) bridge.pause(0);
        // A read after a wait is later than every read before it, because a wait is longer than all of them together.
        return last = Math.max(last, bridge.getTimeMillis() * 1000000L + reads * READ_NS);
    }

    /** Milliseconds since 1970 on a real robot. Programs only look at how much it grows. */
    public static long currentTimeMillis() { return 1700000000000L + nanoTime() / 1000000; }

    public static void sleep(long milliseconds) throws InterruptedException {
        if (bridge == null) { java.lang.Thread.sleep(milliseconds); return; }
        for (long left = milliseconds; left > 0 && !bridge.isStopRequested(); left -= 1000) bridge.pause((int) Math.min(left, 1000));
    }
}
