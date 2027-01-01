package org.firstinspires.ftc.robotcore.external.navigation;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class Acceleration {
    public static final double earthGravity = 9.80665;
    public org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit unit;
    public double xAccel;
    public double yAccel;
    public double zAccel;
    public long acquisitionTime;
    protected Acceleration(Placeholder none) { }
    public Acceleration() { throw new NotInSimulatorException("Acceleration"); }
    public Acceleration(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0, double arg1, double arg2, double arg3, long arg4) { throw new NotInSimulatorException("Acceleration"); }
    public static org.firstinspires.ftc.robotcore.external.navigation.Acceleration fromGravity(double arg0, double arg1, double arg2, long arg3) { throw new NotInSimulatorException("Acceleration.fromGravity()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Acceleration toUnit(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0) { throw new NotInSimulatorException("Acceleration.toUnit()"); }
}
