package rookieroute.app;

/** Counts the frames that were drawn against the frames a 60 Hz screen could have shown. */
final class FrameTimes {
    private static final double FREEZE_MS = 50;

    private double total, longest;
    private int count, freezes;

    void add(double milliseconds) {
        total += milliseconds;
        count++;
        longest = Math.max(longest, milliseconds);
        if (milliseconds > FREEZE_MS) freezes++;
    }

    double perSecond() { return total == 0 ? 0 : 1000 * count / total; }
    /** Out of every 100 times the screen was redrawn, how many had a new frame. */
    double shownPercent() { return Math.min(100, perSecond() / 60 * 100); }
    /** Times when nothing new came for three frames or more, which is long enough to see. */
    int freezes() { return freezes; }
    double longest() { return longest; }
}
