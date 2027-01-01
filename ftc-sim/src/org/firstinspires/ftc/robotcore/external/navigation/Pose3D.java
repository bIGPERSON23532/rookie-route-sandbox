package org.firstinspires.ftc.robotcore.external.navigation;

import java.util.Locale;

/** Where something is in space, and how it is turned. */
public class Pose3D {
    protected final Position position;
    protected final YawPitchRollAngles orientation;

    public Pose3D(Position position, YawPitchRollAngles orientation) {
        this.position = position;
        this.orientation = orientation;
    }

    public Position getPosition() { return position; }
    public YawPitchRollAngles getOrientation() { return orientation; }

    @Override public String toString() { return String.format(Locale.getDefault(), "position=%s, orientation=%s", position.toString(), orientation.toString()); }
}
