package org.firstinspires.ftc.robotcore.external.navigation;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class Velocity {
    public org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit unit;
    public double xVeloc;
    public double yVeloc;
    public double zVeloc;
    public long acquisitionTime;
    protected Velocity(Placeholder none) { }
    public Velocity() { throw new NotInSimulatorException("Velocity"); }
    public Velocity(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0, double arg1, double arg2, double arg3, long arg4) { throw new NotInSimulatorException("Velocity"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Velocity toUnit(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0) { throw new NotInSimulatorException("Velocity.toUnit()"); }
}
