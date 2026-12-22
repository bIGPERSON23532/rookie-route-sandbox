package org.firstinspires.ftc.robotcore.external.navigation;

public enum CurrentUnit {
    AMPS(1.0) {
        @Override public double convert(double value, CurrentUnit unit) { return unit.toAmps(value); }
    },
    MILLIAMPS(0.001) {
        @Override public double convert(double value, CurrentUnit unit) { return unit.toMilliAmps(value); }
    };

    private final double ampsPerUnit;

    CurrentUnit(double ampsPerUnit) { this.ampsPerUnit = ampsPerUnit; }

    public double toAmps(double value) { return value * ampsPerUnit; }
    public double toMilliAmps(double value) { return value * ampsPerUnit / 0.001; }
    public double convert(double value, CurrentUnit unit) { throw new AbstractMethodError(); }
}
