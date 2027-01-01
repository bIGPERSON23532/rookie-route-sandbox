package org.firstinspires.ftc.robotcore.external.navigation;

/** Angles that may go past half a turn, such as turn rates. */
public enum UnnormalizedAngleUnit {
    DEGREES(0), RADIANS(1);

    public final byte bVal;

    UnnormalizedAngleUnit(int i) { bVal = (byte) i; }

    public double fromDegrees(double degrees) { return this == DEGREES ? degrees : degrees / 180.0 * Math.PI; }
    public float fromDegrees(float degrees) { return (float) fromDegrees((double) degrees); }

    public double fromRadians(double radians) { return this == RADIANS ? radians : radians / Math.PI * 180.0; }
    public float fromRadians(float radians) { return (float) fromRadians((double) radians); }

    public double fromUnit(UnnormalizedAngleUnit them, double theirs) { return them == DEGREES ? fromDegrees(theirs) : fromRadians(theirs); }
    public float fromUnit(UnnormalizedAngleUnit them, float theirs) { return (float) fromUnit(them, (double) theirs); }
    public double fromUnit(AngleUnit them, double theirs) { return fromUnit(them.getUnnormalized(), theirs); }
    public float fromUnit(AngleUnit them, float theirs) { return fromUnit(them.getUnnormalized(), theirs); }

    public double toDegrees(double inOurUnits) { return DEGREES.fromUnit(this, inOurUnits); }
    public float toDegrees(float inOurUnits) { return DEGREES.fromUnit(this, inOurUnits); }
    public double toRadians(double inOurUnits) { return RADIANS.fromUnit(this, inOurUnits); }
    public float toRadians(float inOurUnits) { return RADIANS.fromUnit(this, inOurUnits); }

    public AngleUnit getNormalized() { return this == DEGREES ? AngleUnit.DEGREES : AngleUnit.RADIANS; }
}
