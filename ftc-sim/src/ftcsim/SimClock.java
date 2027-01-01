package ftcsim;

/**
 * The time ElapsedTime and getRuntime() count: the host's time while a program runs, so timers stay
 * in step with the simulated robot on any computer. Plain Java time when nothing is running.
 */
public final class SimClock {
    /** Timer and sensor reads allowed in a row without waiting before reading counts as one loop of waiting. */
    private static final int READS_PER_LOOP = 20;

    private static RobotBridge bridge;
    private static int readsWithoutWaiting;

    private SimClock() {}

    /** Call before the OpMode is created, so timers made in its fields use the host's time too. */
    public static void use(RobotBridge host) {
        bridge = host;
        readsWithoutWaiting = 0;
    }

    /** The program waited, so its loops are moving the robot's time on. */
    public static void waited() {
        readsWithoutWaiting = 0;
    }

    public static long nanoTime() {
        if (bridge == null) return System.nanoTime();
        read(bridge);
        return bridge.getTimeMillis() * 1000000L;
    }

    /**
     * Call when code reads something that changes with time. Robot time only moves while code waits, so a
     * loop that only watches a timer or an encoder would never end. On a real robot every loop takes a
     * little time, so a run of reads counts as a short wait.
     */
    public static void read(RobotBridge host) {
        if (++readsWithoutWaiting > READS_PER_LOOP) {
            host.pause(0);
            readsWithoutWaiting = 0;
        }
    }
}
