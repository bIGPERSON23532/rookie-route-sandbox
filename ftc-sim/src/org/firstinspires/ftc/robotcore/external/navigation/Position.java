package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** A place in space. */
public class Position {
    public DistanceUnit unit;
    public double x;
    public double y;
    public double z;
    public long acquisitionTime;

    public Position() { this(DistanceUnit.MM, 0, 0, 0, 0); }

    public Position(DistanceUnit unit, double x, double y, double z, long acquisitionTime) {
        this.unit = unit;
        this.x = x;
        this.y = y;
        this.z = z;
        this.acquisitionTime = acquisitionTime;
    }

    public Position toUnit(DistanceUnit unit) {
        if (unit == this.unit) return this;
        return new Position(unit, unit.fromUnit(this.unit, x), unit.fromUnit(this.unit, y), unit.fromUnit(this.unit, z), acquisitionTime);
    }

    @Override public String toString() { return String.format(Locale.getDefault(), "(%.3f %.3f %.3f)%s", x, y, z, unit.toString()); }
}
