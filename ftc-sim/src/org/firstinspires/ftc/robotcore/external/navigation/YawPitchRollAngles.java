package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

public class YawPitchRollAngles {
    private final AngleUnit angleUnit;
    private final double yaw;
    private final double pitch;
    private final double roll;
    private final long acquisitionTime;

    public YawPitchRollAngles(AngleUnit angleUnit, double yaw, double pitch, double roll, long acquisitionTime) {
        this.angleUnit = angleUnit;
        this.yaw = yaw;
        this.pitch = pitch;
        this.roll = roll;
        this.acquisitionTime = acquisitionTime;
    }

    public double getYaw() { return yaw; }
    public double getYaw(AngleUnit angleUnit) { return angleUnit.fromUnit(this.angleUnit, yaw); }
    public double getPitch() { return pitch; }
    public double getPitch(AngleUnit angleUnit) { return angleUnit.fromUnit(this.angleUnit, pitch); }
    public double getRoll() { return roll; }
    public double getRoll(AngleUnit angleUnit) { return angleUnit.fromUnit(this.angleUnit, roll); }
    public long getAcquisitionTime() { return acquisitionTime; }

    @Override
    public String toString() {
        return String.format(Locale.US, "{yaw=%.3f, pitch=%.3f, roll=%.3f}",
                angleUnit.toDegrees(yaw), angleUnit.toDegrees(pitch), angleUnit.toDegrees(roll));
    }
}
