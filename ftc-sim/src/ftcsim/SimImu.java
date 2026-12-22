package ftcsim;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

public class SimImu implements IMU {
    private final RobotBridge bridge;
    private int sign = 1;
    /** The heading at the last resetYaw(). */
    private double zero = 0;

    public SimImu(RobotBridge bridge) { this.bridge = bridge; }

    @Override
    public boolean initialize(Parameters parameters) {
        if (parameters.imuOrientationOnRobot instanceof RevHubOrientationOnRobot) {
            sign = ((RevHubOrientationOnRobot) parameters.imuOrientationOnRobot).simYawSign();
        }
        return true;
    }

    @Override public void resetYaw() { zero = bridge.getHeading(); }

    @Override
    public YawPitchRollAngles getRobotYawPitchRollAngles() {
        SimClock.read(bridge);
        double yaw = AngleUnit.normalizeDegrees(sign * (bridge.getHeading() - zero));
        return new YawPitchRollAngles(AngleUnit.DEGREES, yaw, 0, 0, bridge.getTimeMillis() * 1000000L);
    }

    @Override
    public Orientation getRobotOrientation(AxesReference reference, AxesOrder order, AngleUnit angleUnit) {
        throw new NotInSimulatorException("IMU.getRobotOrientation()");
    }

    @Override public Quaternion getRobotOrientationAsQuaternion() { throw new NotInSimulatorException("IMU.getRobotOrientationAsQuaternion()"); }
    @Override public AngularVelocity getRobotAngularVelocity(AngleUnit angleUnit) { throw new NotInSimulatorException("IMU.getRobotAngularVelocity()"); }
    @Override public Manufacturer getManufacturer() { return Manufacturer.Other; }
    @Override public String getDeviceName() { return "Simulated IMU"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}
}
