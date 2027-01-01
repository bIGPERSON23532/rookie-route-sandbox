package com.qualcomm.hardware.andymark;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class AndyMarkIMUOrientationOnRobot implements com.qualcomm.robotcore.hardware.ImuOrientationOnRobot {
    protected AndyMarkIMUOrientationOnRobot(Placeholder none) { }
    public AndyMarkIMUOrientationOnRobot(com.qualcomm.hardware.andymark.AndyMarkIMUOrientationOnRobot.LogoFacingDirection arg0, com.qualcomm.hardware.andymark.AndyMarkIMUOrientationOnRobot.I2cPortFacingDirection arg1) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot"); }
    public AndyMarkIMUOrientationOnRobot(org.firstinspires.ftc.robotcore.external.navigation.Orientation arg0) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot"); }
    public AndyMarkIMUOrientationOnRobot(org.firstinspires.ftc.robotcore.external.navigation.Quaternion arg0) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Quaternion imuCoordinateSystemOrientationFromPerspectiveOfRobot() { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.imuCoordinateSystemOrientationFromPerspectiveOfRobot()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Quaternion imuRotationOffset() { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.imuRotationOffset()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Quaternion angularVelocityTransform() { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.angularVelocityTransform()"); }
    protected static org.firstinspires.ftc.robotcore.external.navigation.Orientation friendlyApiToOrientation(com.qualcomm.hardware.andymark.AndyMarkIMUOrientationOnRobot.LogoFacingDirection arg0, com.qualcomm.hardware.andymark.AndyMarkIMUOrientationOnRobot.I2cPortFacingDirection arg1) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.friendlyApiToOrientation()"); }
    public static org.firstinspires.ftc.robotcore.external.navigation.Orientation zyxOrientation(double arg0, double arg1, double arg2) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.zyxOrientation()"); }
    public static org.firstinspires.ftc.robotcore.external.navigation.Orientation xyzOrientation(double arg0, double arg1, double arg2) { throw new NotInSimulatorException("AndyMarkIMUOrientationOnRobot.xyzOrientation()"); }
    public enum LogoFacingDirection {
        UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT;
    }
    public enum I2cPortFacingDirection {
        UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT;
    }
}
