package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** How fast something turns around each axis, per second. */
public class AngularVelocity {
    public UnnormalizedAngleUnit angleUnit;
    public float xRotationRate;
    public float yRotationRate;
    public float zRotationRate;
    public long acquisitionTime;

    public AngularVelocity() { this(AngleUnit.DEGREES, 0, 0, 0, 0); }

    public AngularVelocity(AngleUnit angleUnit, float xRotationRate, float yRotationRate, float zRotationRate, long acquisitionTime) {
        this(angleUnit.getUnnormalized(), xRotationRate, yRotationRate, zRotationRate, acquisitionTime);
    }

    public AngularVelocity(UnnormalizedAngleUnit angleUnit, float xRotationRate, float yRotationRate, float zRotationRate, long acquisitionTime) {
        this.angleUnit = angleUnit;
        this.xRotationRate = xRotationRate;
        this.yRotationRate = yRotationRate;
        this.zRotationRate = zRotationRate;
        this.acquisitionTime = acquisitionTime;
    }

    public AngularVelocity toAngleUnit(AngleUnit angleUnit) {
        UnnormalizedAngleUnit unit = angleUnit.getUnnormalized();
        if (unit == this.angleUnit) return this;
        return new AngularVelocity(unit, unit.fromUnit(this.angleUnit, xRotationRate), unit.fromUnit(this.angleUnit, yRotationRate),
                unit.fromUnit(this.angleUnit, zRotationRate), acquisitionTime);
    }

    @Override public String toString() {
        return String.format(Locale.US, "{x=%.3f, y=%.3f, z=%.3f (%s)}", xRotationRate, yRotationRate, zRotationRate, angleUnit);
    }
}
