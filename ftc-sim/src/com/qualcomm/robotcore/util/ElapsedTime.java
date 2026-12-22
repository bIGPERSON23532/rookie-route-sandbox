package com.qualcomm.robotcore.util;

import ftcsim.SimClock;
import java.util.concurrent.TimeUnit;

/** Measures time since it was made or last reset. Counts the simulator's time, like a real robot's. */
public class ElapsedTime {
    public enum Resolution { SECONDS, MILLISECONDS }

    public static final long SECOND_IN_NANO = 1000000000;
    public static final long MILLIS_IN_NANO = 1000000;

    protected volatile long nsStartTime;
    protected final double resolution;

    public ElapsedTime() {
        reset();
        this.resolution = SECOND_IN_NANO;
    }

    public ElapsedTime(long startTime) {
        this.nsStartTime = startTime;
        this.resolution = SECOND_IN_NANO;
    }

    public ElapsedTime(Resolution resolution) {
        reset();
        this.resolution = resolution == Resolution.MILLISECONDS ? MILLIS_IN_NANO : SECOND_IN_NANO;
    }

    protected long nsNow() { return SimClock.nanoTime(); }

    public long now(TimeUnit unit) { return unit.convert(nsNow(), TimeUnit.NANOSECONDS); }

    public void reset() { nsStartTime = nsNow(); }

    public double startTime() { return nsStartTime / resolution; }

    public long startTimeNanoseconds() { return nsStartTime; }

    /** In this timer's resolution: seconds unless it was made with MILLISECONDS. */
    public double time() { return (nsNow() - nsStartTime) / resolution; }

    public long time(TimeUnit unit) { return unit.convert(nanoseconds(), TimeUnit.NANOSECONDS); }

    public double seconds() { return nanoseconds() / (double) SECOND_IN_NANO; }

    public double milliseconds() { return seconds() * 1000; }

    public long nanoseconds() { return nsNow() - nsStartTime; }

    public Resolution getResolution() {
        return resolution == MILLIS_IN_NANO ? Resolution.MILLISECONDS : Resolution.SECONDS;
    }

    private String resolutionText() { return resolution == MILLIS_IN_NANO ? "milliseconds" : "seconds"; }

    /** Writes to the robot log on a real robot. The simulator has no log, so this prints instead. */
    public void log(String label) {
        System.out.println(String.format("TIMER: %20s - %1.3f %s", label, time(), resolutionText()));
    }

    @Override
    public String toString() { return String.format("%1.4f %s", time(), resolutionText()); }
}
