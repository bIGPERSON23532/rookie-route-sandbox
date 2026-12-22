package com.qualcomm.hardware.rev;

import com.qualcomm.robotcore.hardware.ImuOrientationOnRobot;
import ftcsim.NotInSimulatorException;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

public class RevHubOrientationOnRobot implements ImuOrientationOnRobot {
    public enum LogoFacingDirection { UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT }

    public enum UsbFacingDirection { UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT }

    private final LogoFacingDirection logo;

    public RevHubOrientationOnRobot(LogoFacingDirection logoFacingDirection, UsbFacingDirection usbFacingDirection) {
        // The logo and the USB ports are on different sides of the hub, so they can't face along the same line.
        if (logoFacingDirection.ordinal() / 2 == usbFacingDirection.ordinal() / 2) {
            throw new IllegalArgumentException("The specified REV Hub orientation is physically impossible");
        }
        logo = logoFacingDirection;
    }

    public RevHubOrientationOnRobot(Orientation rotation) { throw missing("made from an Orientation"); }

    public RevHubOrientationOnRobot(Quaternion rotation) { throw missing("made from a Quaternion"); }

    /**
     * For the simulated IMU, whose hub lies flat with its logo up: 1 if this is how it is mounted, -1 if
     * this says it is upside down, and 0 if this says it stands on its side, where turning isn't yaw.
     */
    public int simYawSign() {
        return logo == LogoFacingDirection.UP ? 1 : logo == LogoFacingDirection.DOWN ? -1 : 0;
    }

    @Override public Quaternion imuCoordinateSystemOrientationFromPerspectiveOfRobot() { throw missing("as a Quaternion"); }
    @Override public Quaternion imuRotationOffset() { throw missing("as a Quaternion"); }
    @Override public Quaternion angularVelocityTransform() { throw missing("as a Quaternion"); }

    private static NotInSimulatorException missing(String what) {
        return new NotInSimulatorException("RevHubOrientationOnRobot " + what);
    }
}
