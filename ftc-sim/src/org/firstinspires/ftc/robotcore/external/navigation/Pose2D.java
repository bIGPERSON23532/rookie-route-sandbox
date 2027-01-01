package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** A place on the field and the way something there is facing. */
public class Pose2D {
    protected final double x;
    protected final double y;
    protected final DistanceUnit distanceUnit;
    protected final double heading;
    protected final AngleUnit headingUnit;

    public Pose2D(DistanceUnit distanceUnit, double x, double y, AngleUnit headingUnit, double heading) {
        this.x = x;
        this.y = y;
        this.distanceUnit = distanceUnit;
        this.heading = heading;
        this.headingUnit = headingUnit;
    }

    public double getX(DistanceUnit unit) { return unit.fromUnit(distanceUnit, x); }
    public double getY(DistanceUnit unit) { return unit.fromUnit(distanceUnit, y); }
    public double getHeading(AngleUnit unit) { return unit.fromUnit(headingUnit, heading); }

    @Override
    public String toString() {
        return String.format(Locale.US, "(Pose2D) x=%.3f %s, y=%.3f %s, heading=%.3f %s", x, distanceUnit, y, distanceUnit, heading, headingUnit);
    }
}
