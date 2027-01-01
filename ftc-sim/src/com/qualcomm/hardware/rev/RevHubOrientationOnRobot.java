package com.qualcomm.hardware.rev;

import com.qualcomm.robotcore.hardware.ImuOrientationOnRobot;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

public class RevHubOrientationOnRobot implements ImuOrientationOnRobot {
    public enum LogoFacingDirection { UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT }

    public enum UsbFacingDirection { UP, DOWN, FORWARD, BACKWARD, LEFT, RIGHT }

    /** Right, forward and up for each of the directions above. */
    private static final int[][] WAYS = {{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}, {-1, 0, 0}, {1, 0, 0}};

    private final Quaternion coordinateSystem;
    private final Quaternion rotationOffset;
    private final Quaternion velocityTransform;

    public RevHubOrientationOnRobot(LogoFacingDirection logoFacingDirection, UsbFacingDirection usbFacingDirection) {
        this(facing(logoFacingDirection, usbFacingDirection));
    }

    public RevHubOrientationOnRobot(Orientation rotation) { this(Quaternion.of(rotation)); }

    /** The rotation is how the hub is turned from lying flat with its logo up and its USB ports forward. */
    public RevHubOrientationOnRobot(Quaternion rotation) {
        // The IMU inside the hub is mounted a quarter turn from the hub's own axes.
        double quarter = Math.toRadians(-90) / 2;
        Quaternion imu = rotation.multiply(new Quaternion((float) Math.cos(quarter), 0, 0, (float) Math.sin(quarter), 0), 0).normalized();
        velocityTransform = imu;
        // Upside down, there is no yaw in it to take out. This is what the SDK ends up with then, through rounding.
        boolean upsideDown = Math.abs(imu.w) < 1e-6 && Math.abs(imu.z) < 1e-6;
        coordinateSystem = (upsideDown ? new Quaternion(imu.x, 0, 0, imu.y, 0) : new Quaternion(imu.w, 0, 0, imu.z, 0)).normalized();
        rotationOffset = imu.multiply(coordinateSystem.inverse(), 0).normalized().inverse().normalized();
    }

    private static Quaternion facing(LogoFacingDirection logo, UsbFacingDirection usb) {
        // The logo and the USB ports are on different sides of the hub, so they can't face along the same line.
        if (logo.ordinal() / 2 == usb.ordinal() / 2) throw new IllegalArgumentException("The specified REV Hub orientation is physically impossible");
        int[] up = WAYS[logo.ordinal()], forward = WAYS[usb.ordinal()];
        int[] right = {forward[1] * up[2] - forward[2] * up[1], forward[2] * up[0] - forward[0] * up[2], forward[0] * up[1] - forward[1] * up[0]};
        int[][] r = {{right[0], forward[0], up[0]}, {right[1], forward[1], up[1]}, {right[2], forward[2], up[2]}};
        // The largest of the four numbers first, because the others are divided by it.
        double[] squares = {1 + r[0][0] + r[1][1] + r[2][2], 1 + r[0][0] - r[1][1] - r[2][2], 1 - r[0][0] + r[1][1] - r[2][2], 1 - r[0][0] - r[1][1] + r[2][2]};
        int most = 0;
        for (int i = 1; i < 4; i++) if (squares[i] > squares[most]) most = i;
        double s = 2 * Math.sqrt(squares[most]), a = r[2][1] - r[1][2], b = r[0][2] - r[2][0], c = r[1][0] - r[0][1];
        double d = r[0][1] + r[1][0], e = r[0][2] + r[2][0], f = r[1][2] + r[2][1];
        double[][] all = {{s * s / 4, a, b, c}, {a, s * s / 4, d, e}, {b, d, s * s / 4, f}, {c, e, f, s * s / 4}};
        double[] q = all[most];
        return new Quaternion((float) (q[0] / s), (float) (q[1] / s), (float) (q[2] / s), (float) (q[3] / s), 0);
    }

    public static Orientation zyxOrientation(double z, double y, double x) { return turned(AxesOrder.ZYX, z, y, x); }

    public static Orientation xyzOrientation(double x, double y, double z) { return turned(AxesOrder.XYZ, x, y, z); }

    private static Orientation turned(AxesOrder order, double first, double second, double third) {
        return new Orientation(AxesReference.INTRINSIC, order, AngleUnit.DEGREES, (float) first, (float) second, (float) third, 0);
    }

    @Override public Quaternion imuCoordinateSystemOrientationFromPerspectiveOfRobot() { return coordinateSystem; }
    @Override public Quaternion imuRotationOffset() { return rotationOffset; }
    @Override public Quaternion angularVelocityTransform() { return velocityTransform; }
}
