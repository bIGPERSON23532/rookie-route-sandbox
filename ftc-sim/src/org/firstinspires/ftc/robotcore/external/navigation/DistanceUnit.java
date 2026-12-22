package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** Changes distances from one unit to another. */
public enum DistanceUnit {
    METER(0), CM(1), MM(2), INCH(3);

    public static final double infinity = Double.MAX_VALUE;
    public static final double mmPerInch = 25.4;
    public static final double mPerInch = mmPerInch * 0.001;

    public final byte bVal;

    DistanceUnit(int i) { bVal = (byte) i; }

    /** How many of this unit fit in one metre. */
    private double perMeter() {
        switch (this) {
            case CM: return 100;
            case MM: return 1000;
            case INCH: return 1 / mPerInch;
            default: return 1;
        }
    }

    public double fromMeters(double meters) { return meters == infinity ? infinity : meters * perMeter(); }
    public double fromInches(double inches) { return fromUnit(INCH, inches); }
    public double fromCm(double cm) { return fromUnit(CM, cm); }
    public double fromMm(double mm) { return fromUnit(MM, mm); }

    /** A distance in his unit, written in this one. */
    public double fromUnit(DistanceUnit him, double his) {
        return him == this || his == infinity ? his : his * perMeter() / him.perMeter();
    }

    public double toMeters(double inOurUnits) { return METER.fromUnit(this, inOurUnits); }
    public double toInches(double inOurUnits) { return INCH.fromUnit(this, inOurUnits); }
    public double toCm(double inOurUnits) { return CM.fromUnit(this, inOurUnits); }
    public double toMm(double inOurUnits) { return MM.fromUnit(this, inOurUnits); }

    public String toString(double inOurUnits) {
        switch (this) {
            case CM: return String.format(Locale.getDefault(), "%.1fcm", inOurUnits);
            case MM: return String.format(Locale.getDefault(), "%.0fmm", inOurUnits);
            case INCH: return String.format(Locale.getDefault(), "%.2fin", inOurUnits);
            default: return String.format(Locale.getDefault(), "%.3fm", inOurUnits);
        }
    }

    @Override public String toString() {
        switch (this) {
            case CM: return "cm";
            case MM: return "mm";
            case INCH: return "in";
            default: return "m";
        }
    }
}
