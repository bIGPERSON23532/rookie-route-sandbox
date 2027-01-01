package org.firstinspires.ftc.robotcore.external.navigation;

/** Angles come out from -180 up to 180 degrees, or the same in radians. */
public enum AngleUnit {
    DEGREES(0), RADIANS(1);

    public final byte bVal;

    AngleUnit(int i) { bVal = (byte) i; }

    public double fromDegrees(double degrees) { return normalize(this == DEGREES ? degrees : degrees / 180.0 * Math.PI); }
    public float fromDegrees(float degrees) { return (float) fromDegrees((double) degrees); }

    public double fromRadians(double radians) { return normalize(this == RADIANS ? radians : radians / Math.PI * 180.0); }
    public float fromRadians(float radians) { return (float) fromRadians((double) radians); }

    public double fromUnit(AngleUnit them, double theirs) { return them == DEGREES ? fromDegrees(theirs) : fromRadians(theirs); }
    public float fromUnit(AngleUnit them, float theirs) { return (float) fromUnit(them, (double) theirs); }

    public double toDegrees(double inOurUnits) { return DEGREES.fromUnit(this, inOurUnits); }
    public float toDegrees(float inOurUnits) { return DEGREES.fromUnit(this, inOurUnits); }

    public double toRadians(double inOurUnits) { return RADIANS.fromUnit(this, inOurUnits); }
    public float toRadians(float inOurUnits) { return RADIANS.fromUnit(this, inOurUnits); }

    public UnnormalizedAngleUnit getUnnormalized() { return this == DEGREES ? UnnormalizedAngleUnit.DEGREES : UnnormalizedAngleUnit.RADIANS; }

    public double normalize(double mine) { return this == DEGREES ? normalizeDegrees(mine) : normalizeRadians(mine); }
    public float normalize(float mine) { return (float) normalize((double) mine); }

    public static double normalizeDegrees(double degrees) { return wrap(degrees, 180.0); }
    public static float normalizeDegrees(float degrees) { return (float) normalizeDegrees((double) degrees); }

    public static double normalizeRadians(double radians) { return wrap(radians, Math.PI); }
    public static float normalizeRadians(float radians) { return (float) normalizeRadians((double) radians); }

    /** Takes off whole turns until the angle is at least -half and less than half. */
    private static double wrap(double angle, double half) {
        double turn = 2 * half;
        if (Math.abs(angle) > 2 * turn) angle %= turn;
        while (angle >= half) angle -= turn;
        while (angle < -half) angle += turn;
        return angle;
    }
}
