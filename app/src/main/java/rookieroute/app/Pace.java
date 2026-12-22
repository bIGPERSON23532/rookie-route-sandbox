package rookieroute.app;

/**
 * Turns the uneven times between frames into even steps. JavaFX starts a frame every 16 ms while most screens show one
 * every 16.7 ms, so it skips a beat a few times a second even with nothing to draw. Moving things by the measured
 * time would show that as small jerks.
 */
final class Pace {
    private static final double FRAME_MS = 1000.0 / 60, MOST_APART_MS = 25, CATCH_UP = 0.05;
    /** How far real time is ahead of the time shown. */
    private double ahead;

    /** How much time to show for a frame that came this long after the last one. */
    double step(double milliseconds) {
        ahead += milliseconds;
        double step = FRAME_MS + (ahead - FRAME_MS) * CATCH_UP;
        if (Math.abs(ahead - step) > MOST_APART_MS) step = Math.max(0, ahead); // a frame was really late: go straight to now
        ahead -= step;
        return step;
    }
}
