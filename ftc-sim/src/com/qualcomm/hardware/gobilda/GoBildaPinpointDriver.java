package com.qualcomm.hardware.gobilda;

import com.qualcomm.robotcore.hardware.HardwareDevice;
import ftcsim.NotInSimulatorException;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;
import org.firstinspires.ftc.robotcore.external.navigation.UnnormalizedAngleUnit;

/**
 * goBILDA's odometry computer. The host works out the position, as the real device does by itself, from two wheels and its
 * own IMU. Here are its settings and its latest answers. As on a robot, those stay the same until update().
 */
public class GoBildaPinpointDriver implements HardwareDevice {
    /* The device's own numbers for its settings, from the SDK's source. RobotBridge.writePinpoint() gets them. */
    private static final int CONTROL = 4, X_POSITION = 8, Y_POSITION = 9, H_ORIENTATION = 10, MM_PER_TICK = 14, X_POD_OFFSET = 15, Y_POD_OFFSET = 16, YAW_SCALAR = 17;
    private static final int RECALIBRATE_IMU = 1, RESET_POS_AND_IMU = 1 << 1, Y_REVERSED = 1 << 2, Y_FORWARD = 1 << 3, X_REVERSED = 1 << 4, X_FORWARD = 1 << 5;
    /** Ticks per mm. */
    private static final float SWINGARM_POD = 13.26291192f, FOUR_BAR_POD = 19.89436789f;

    private final String name;
    private final RobotBridge bridge;
    private final double[] state = new double[RobotBridge.PINPOINT_STATE_LENGTH];
    private float xOffset = 0, yOffset = 0, yawScalar = 1;

    /** Simulator only: a real one is made by the robot. */
    protected GoBildaPinpointDriver(String name, RobotBridge bridge) {
        this.name = name;
        this.bridge = bridge;
    }

    private void write(int register, double value) { bridge.writePinpoint(name, register, value); }

    public void update() {
        SimClock.read(bridge);
        bridge.readPinpoint(name, state);
    }

    public void update(ReadData data) {
        if (data != ReadData.ONLY_UPDATE_HEADING) return;
        SimClock.read(bridge);
        double[] all = new double[state.length];
        bridge.readPinpoint(name, all);
        state[5] = all[5];
    }

    /** Every update() here brings everything, so there is nothing to leave out. */
    public void setBulkReadScope(Register... registers) {}
    public void setErrorDetectionType(ErrorDetectionType type) {}

    public void setOffsets(double xOffset, double yOffset, DistanceUnit distanceUnit) {
        this.xOffset = (float) distanceUnit.toMm(xOffset);
        this.yOffset = (float) distanceUnit.toMm(yOffset);
        write(X_POD_OFFSET, this.xOffset);
        write(Y_POD_OFFSET, this.yOffset);
    }

    public void recalibrateIMU() { write(CONTROL, RECALIBRATE_IMU); }
    public void resetPosAndIMU() { write(CONTROL, RESET_POS_AND_IMU); }

    public void setEncoderDirections(EncoderDirection xEncoder, EncoderDirection yEncoder) {
        write(CONTROL, xEncoder == EncoderDirection.REVERSED ? X_REVERSED : X_FORWARD);
        write(CONTROL, yEncoder == EncoderDirection.REVERSED ? Y_REVERSED : Y_FORWARD);
    }

    public void setEncoderResolution(GoBildaOdometryPods pods) {
        setEncoderResolution(pods == GoBildaOdometryPods.goBILDA_SWINGARM_POD ? SWINGARM_POD : FOUR_BAR_POD, DistanceUnit.MM);
    }

    /** The setting is called MM_PER_TICK, but like the SDK this sends ticks per mm. */
    public void setEncoderResolution(double ticksPerUnit, DistanceUnit distanceUnit) { write(MM_PER_TICK, 1.0 / distanceUnit.toMm(1.0 / ticksPerUnit)); }

    public void setYawScalar(double yawScalar) {
        this.yawScalar = (float) yawScalar;
        write(YAW_SCALAR, yawScalar);
    }

    public void setPosition(Pose2D pos) {
        setPosX(pos.getX(DistanceUnit.MM), DistanceUnit.MM);
        setPosY(pos.getY(DistanceUnit.MM), DistanceUnit.MM);
        setHeading(pos.getHeading(AngleUnit.RADIANS), AngleUnit.RADIANS);
    }

    public void setPosX(double posX, DistanceUnit distanceUnit) { write(X_POSITION, distanceUnit.toMm(posX)); }
    public void setPosY(double posY, DistanceUnit distanceUnit) { write(Y_POSITION, distanceUnit.toMm(posY)); }
    public void setHeading(double heading, AngleUnit angleUnit) { write(H_ORIENTATION, angleUnit.toRadians(heading)); }

    public int getDeviceID() { return 1; }
    public int getDeviceVersion() { return 3; }
    public float getYawScalar() { return yawScalar; }

    public DeviceStatus getDeviceStatus() { return state[0] == 1 ? DeviceStatus.READY : state[0] == 2 ? DeviceStatus.CALIBRATING : DeviceStatus.NOT_READY; }

    /** In microseconds. */
    public int getLoopTime() { return state[0] == 0 ? 0 : 650; }
    public double getFrequency() { return getLoopTime() == 0 ? 0 : 1000000.0 / getLoopTime(); }
    public int getEncoderX() { return (int) state[1]; }
    public int getEncoderY() { return (int) state[2]; }
    public double getPosX(DistanceUnit distanceUnit) { return distanceUnit.fromMm(state[3]); }
    public double getPosY(DistanceUnit distanceUnit) { return distanceUnit.fromMm(state[4]); }
    public double getHeading(AngleUnit angleUnit) { return angleUnit.fromRadians(state[5]); }
    public double getHeading(UnnormalizedAngleUnit unnormalizedAngleUnit) { return unnormalizedAngleUnit.fromRadians(state[5]); }
    public double getVelX(DistanceUnit distanceUnit) { return distanceUnit.fromMm(state[6]); }
    public double getVelY(DistanceUnit distanceUnit) { return distanceUnit.fromMm(state[7]); }
    public double getHeadingVelocity(UnnormalizedAngleUnit unnormalizedAngleUnit) { return unnormalizedAngleUnit.fromRadians(state[8]); }
    public float getXOffset(DistanceUnit distanceUnit) { return (float) distanceUnit.fromMm(xOffset); }
    public float getYOffset(DistanceUnit distanceUnit) { return (float) distanceUnit.fromMm(yOffset); }

    public Pose2D getPosition() {
        return new Pose2D(DistanceUnit.MM, state[3], state[4], AngleUnit.RADIANS, AngleUnit.normalizeRadians(state[5]));
    }

    public Quaternion getQuaternion() { return new Quaternion((float) Math.cos(state[5] / 2), 0, 0, (float) Math.sin(state[5] / 2), 0); }
    /** The field is flat. */
    public double getPitch(AngleUnit angleUnit) { return 0; }
    public double getRoll(AngleUnit angleUnit) { return 0; }

    @Override public Manufacturer getManufacturer() { return Manufacturer.GoBilda; }
    @Override public String getDeviceName() { return "goBILDA® Pinpoint Odometry Computer"; }
    @Override public String getConnectionInfo() { return "simulator"; }
    @Override public int getVersion() { return 1; }
    @Override public void resetDeviceConfigurationForOpMode() {}
    @Override public void close() {}

    public Object getDeviceClient() { throw new NotInSimulatorException("GoBildaPinpointDriver.getDeviceClient()"); }

    public enum Register {
        DEVICE_ID, DEVICE_VERSION, DEVICE_STATUS, DEVICE_CONTROL, LOOP_TIME, X_ENCODER_VALUE, Y_ENCODER_VALUE, X_POSITION, Y_POSITION, H_ORIENTATION, X_VELOCITY, Y_VELOCITY, H_VELOCITY, MM_PER_TICK, X_POD_OFFSET, Y_POD_OFFSET, YAW_SCALAR, BULK_READ, QUATERNION_W, QUATERNION_X, QUATERNION_Y, QUATERNION_Z, PITCH, ROLL, SET_BULK_READ
    }
    public enum ErrorDetectionType { NONE, CRC, LOCAL_TEST }
    public enum DeviceStatus { NOT_READY, READY, CALIBRATING, FAULT_X_POD_NOT_DETECTED, FAULT_Y_POD_NOT_DETECTED, FAULT_NO_PODS_DETECTED, FAULT_IMU_RUNAWAY, FAULT_BAD_READ }
    public enum ReadData { ONLY_UPDATE_HEADING }
    public enum EncoderDirection { FORWARD, REVERSED }
    public enum GoBildaOdometryPods { goBILDA_SWINGARM_POD, goBILDA_4_BAR_POD }
}
