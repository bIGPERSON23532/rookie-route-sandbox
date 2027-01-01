package ftcsim;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot.LogoFacingDirection;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot.UsbFacingDirection;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.ImuOrientationOnRobot;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

/**
 * The IMU in a hub that lies flat with its logo up. As on a real robot, code that says it is mounted another way gets
 * wrong angles. The steps are the SDK's, from QuaternionBasedImuHelper.
 */
public class SimImu implements IMU {
    private final RobotBridge bridge;
    private ImuOrientationOnRobot mounted = new RevHubOrientationOnRobot(LogoFacingDirection.UP, UsbFacingDirection.FORWARD);
    /** The heading at the last resetYaw(). */
    private double zero = 0;
    private Quaternion yawOffset = Quaternion.identityQuaternion();

    public SimImu(RobotBridge bridge) { this.bridge = bridge; }

    @Override
    public boolean initialize(Parameters parameters) {
        mounted = parameters.imuOrientationOnRobot;
        return true;
    }

    @Override
    public void resetYaw() {
        zero = bridge.getHeading();
        Quaternion now = turned();
        // With code that says the hub is upside down, there is no yaw to take out. A real robot then gets a random one.
        boolean upsideDown = Math.abs(now.w) < 1e-4 && Math.abs(now.z) < 1e-4;
        yawOffset = upsideDown ? Quaternion.identityQuaternion() : new Quaternion(now.w, 0, 0, -now.z, 0).normalized();
    }

    private long now() { return bridge.getTimeMillis() * 1000000L; }

    /** True if the code says the hub lies flat, as it does. Then yaw is simply the heading, without rounding. */
    private boolean isFlat() {
        Quaternion offset = mounted.imuRotationOffset();
        return Math.abs(offset.x) < 1e-4 && Math.abs(offset.y) < 1e-4;
    }

    private Quaternion turned() {
        double half = Math.toRadians(bridge.getHeading()) / 2;
        Quaternion hub = new Quaternion((float) Math.cos(half), 0, 0, (float) Math.sin(half), 0);
        Quaternion axes = mounted.imuCoordinateSystemOrientationFromPerspectiveOfRobot();
        // The hub's own frame, seen from the robot the way the code says it is mounted.
        return axes.multiply(hub.multiply(axes.inverse(), 0).normalized(), 0).normalized().multiply(mounted.imuRotationOffset(), now()).normalized();
    }

    @Override
    public YawPitchRollAngles getRobotYawPitchRollAngles() {
        SimClock.read(bridge);
        if (isFlat()) return new YawPitchRollAngles(AngleUnit.DEGREES, AngleUnit.normalizeDegrees(bridge.getHeading() - zero), 0, 0, now());
        Orientation all = orientation(AxesReference.INTRINSIC, AxesOrder.ZXY, AngleUnit.DEGREES);
        return new YawPitchRollAngles(AngleUnit.DEGREES, all.firstAngle, all.secondAngle, all.thirdAngle, now());
    }

    private Orientation orientation(AxesReference reference, AxesOrder order, AngleUnit angleUnit) {
        return yawOffset.multiply(turned(), now()).toOrientation(reference, order, angleUnit);
    }

    @Override
    public Orientation getRobotOrientation(AxesReference reference, AxesOrder order, AngleUnit angleUnit) {
        SimClock.read(bridge);
        return orientation(reference, order, angleUnit);
    }

    @Override
    public Quaternion getRobotOrientationAsQuaternion() {
        SimClock.read(bridge);
        return yawOffset.multiply(turned(), now());
    }

    @Override
    public AngularVelocity getRobotAngularVelocity(AngleUnit angleUnit) {
        SimClock.read(bridge);
        float rate = angleUnit.getUnnormalized().fromDegrees((float) bridge.getTurnRate());
        Quaternion way = mounted.angularVelocityTransform();
        Quaternion rates = way.multiply(new Quaternion(0, 0, 0, rate, 0), 0).multiply(way.inverse(), 0);
        return new AngularVelocity(angleUnit, rates.x, rates.y, rates.z, now());
    }

    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Simulated IMU"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}
}
