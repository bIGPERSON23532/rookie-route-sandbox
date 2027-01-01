package com.qualcomm.hardware.sparkfun;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class SparkFunOTOS extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynch> {
    public static final byte DEFAULT_ADDRESS = (byte)0x17;
    public static final double MIN_SCALAR = 0.872;
    public static final double MAX_SCALAR = 1.127;
    protected static final byte REG_PRODUCT_ID = (byte)0x00;
    protected static final byte REG_HW_VERSION = (byte)0x01;
    protected static final byte REG_FW_VERSION = (byte)0x02;
    protected static final byte REG_SCALAR_LINEAR = (byte)0x04;
    protected static final byte REG_SCALAR_ANGULAR = (byte)0x05;
    protected static final byte REG_IMU_CALIB = (byte)0x06;
    protected static final byte REG_RESET = (byte)0x07;
    protected static final byte REG_SIGNAL_PROCESS = (byte)0x0e;
    protected static final byte REG_SELF_TEST = (byte)0x0f;
    protected static final byte REG_OFF_XL = (byte)0x10;
    protected static final byte REG_OFF_XH = (byte)0x11;
    protected static final byte REG_OFF_YL = (byte)0x12;
    protected static final byte REG_OFF_YH = (byte)0x13;
    protected static final byte REG_OFF_HL = (byte)0x14;
    protected static final byte REG_OFF_HH = (byte)0x15;
    protected static final byte REG_STATUS = (byte)0x1f;
    protected static final byte REG_POS_XL = (byte)0x20;
    protected static final byte REG_POS_XH = (byte)0x21;
    protected static final byte REG_POS_YL = (byte)0x22;
    protected static final byte REG_POS_YH = (byte)0x23;
    protected static final byte REG_POS_HL = (byte)0x24;
    protected static final byte REG_POS_HH = (byte)0x25;
    protected static final byte REG_VEL_XL = (byte)0x26;
    protected static final byte REG_VEL_XH = (byte)0x27;
    protected static final byte REG_VEL_YL = (byte)0x28;
    protected static final byte REG_VEL_YH = (byte)0x29;
    protected static final byte REG_VEL_HL = (byte)0x2a;
    protected static final byte REG_VEL_HH = (byte)0x2b;
    protected static final byte REG_ACC_XL = (byte)0x2c;
    protected static final byte REG_ACC_XH = (byte)0x2d;
    protected static final byte REG_ACC_YL = (byte)0x2e;
    protected static final byte REG_ACC_YH = (byte)0x2f;
    protected static final byte REG_ACC_HL = (byte)0x30;
    protected static final byte REG_ACC_HH = (byte)0x31;
    protected static final byte REG_POS_STD_XL = (byte)0x32;
    protected static final byte REG_POS_STD_XH = (byte)0x33;
    protected static final byte REG_POS_STD_YL = (byte)0x34;
    protected static final byte REG_POS_STD_YH = (byte)0x35;
    protected static final byte REG_POS_STD_HL = (byte)0x36;
    protected static final byte REG_POS_STD_HH = (byte)0x37;
    protected static final byte REG_VEL_STD_XL = (byte)0x38;
    protected static final byte REG_VEL_STD_XH = (byte)0x39;
    protected static final byte REG_VEL_STD_YL = (byte)0x3a;
    protected static final byte REG_VEL_STD_YH = (byte)0x3b;
    protected static final byte REG_VEL_STD_HL = (byte)0x3c;
    protected static final byte REG_VEL_STD_HH = (byte)0x3d;
    protected static final byte REG_ACC_STD_XL = (byte)0x3e;
    protected static final byte REG_ACC_STD_XH = (byte)0x3f;
    protected static final byte REG_ACC_STD_YL = (byte)0x40;
    protected static final byte REG_ACC_STD_YH = (byte)0x41;
    protected static final byte REG_ACC_STD_HL = (byte)0x42;
    protected static final byte REG_ACC_STD_HH = (byte)0x43;
    protected static final byte PRODUCT_ID = (byte)0x5f;
    protected static final double RADIAN_TO_DEGREE = 57.29577951308232;
    protected static final double DEGREE_TO_RADIAN = 0.017453292519943295;
    protected static final double METER_TO_INT16 = 3276.8;
    protected static final double INT16_TO_METER = 3.0517578125E-4;
    protected static final double MPS_TO_INT16 = 6553.6;
    protected static final double INT16_TO_MPS = 1.52587890625E-4;
    protected static final double MPSS_TO_INT16 = 208.83788041787972;
    protected static final double INT16_TO_MPSS = 0.0047884033203125;
    protected static final double RAD_TO_INT16 = 10430.378350470453;
    protected static final double INT16_TO_RAD = 9.587379924285257E-5;
    protected static final double RPS_TO_INT16 = 938.7340515423407;
    protected static final double INT16_TO_RPS = 0.0010652644360316954;
    protected static final double RPSS_TO_INT16 = 10.430378350470454;
    protected static final double INT16_TO_RPSS = 0.09587379924285257;
    protected org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit _distanceUnit;
    protected org.firstinspires.ftc.robotcore.external.navigation.AngleUnit _angularUnit;
    protected SparkFunOTOS(Placeholder none) { super((Placeholder) null); }
    public SparkFunOTOS(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0) { super((Placeholder) null); throw new NotInSimulatorException("SparkFunOTOS"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("SparkFunOTOS.doInitialize()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("SparkFunOTOS.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("SparkFunOTOS.getDeviceName()"); }
    public boolean begin() { throw new NotInSimulatorException("SparkFunOTOS.begin()"); }
    public boolean isConnected() { throw new NotInSimulatorException("SparkFunOTOS.isConnected()"); }
    public void getVersionInfo(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Version arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Version arg1) { throw new NotInSimulatorException("SparkFunOTOS.getVersionInfo()"); }
    public boolean selfTest() { throw new NotInSimulatorException("SparkFunOTOS.selfTest()"); }
    public boolean calibrateImu() { throw new NotInSimulatorException("SparkFunOTOS.calibrateImu()"); }
    public boolean calibrateImu(int arg0, boolean arg1) { throw new NotInSimulatorException("SparkFunOTOS.calibrateImu()"); }
    public int getImuCalibrationProgress() { throw new NotInSimulatorException("SparkFunOTOS.getImuCalibrationProgress()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit getLinearUnit() { throw new NotInSimulatorException("SparkFunOTOS.getLinearUnit()"); }
    public void setLinearUnit(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0) { throw new NotInSimulatorException("SparkFunOTOS.setLinearUnit()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.AngleUnit getAngularUnit() { throw new NotInSimulatorException("SparkFunOTOS.getAngularUnit()"); }
    public void setAngularUnit(org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg0) { throw new NotInSimulatorException("SparkFunOTOS.setAngularUnit()"); }
    public double getLinearScalar() { throw new NotInSimulatorException("SparkFunOTOS.getLinearScalar()"); }
    public boolean setLinearScalar(double arg0) { throw new NotInSimulatorException("SparkFunOTOS.setLinearScalar()"); }
    public double getAngularScalar() { throw new NotInSimulatorException("SparkFunOTOS.getAngularScalar()"); }
    public boolean setAngularScalar(double arg0) { throw new NotInSimulatorException("SparkFunOTOS.setAngularScalar()"); }
    public void resetTracking() { throw new NotInSimulatorException("SparkFunOTOS.resetTracking()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.SignalProcessConfig getSignalProcessConfig() { throw new NotInSimulatorException("SparkFunOTOS.getSignalProcessConfig()"); }
    public void setSignalProcessConfig(com.qualcomm.hardware.sparkfun.SparkFunOTOS.SignalProcessConfig arg0) { throw new NotInSimulatorException("SparkFunOTOS.setSignalProcessConfig()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Status getStatus() { throw new NotInSimulatorException("SparkFunOTOS.getStatus()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getOffset() { throw new NotInSimulatorException("SparkFunOTOS.getOffset()"); }
    public void setOffset(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0) { throw new NotInSimulatorException("SparkFunOTOS.setOffset()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getPosition() { throw new NotInSimulatorException("SparkFunOTOS.getPosition()"); }
    public void setPosition(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0) { throw new NotInSimulatorException("SparkFunOTOS.setPosition()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getVelocity() { throw new NotInSimulatorException("SparkFunOTOS.getVelocity()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getAcceleration() { throw new NotInSimulatorException("SparkFunOTOS.getAcceleration()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getPositionStdDev() { throw new NotInSimulatorException("SparkFunOTOS.getPositionStdDev()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getVelocityStdDev() { throw new NotInSimulatorException("SparkFunOTOS.getVelocityStdDev()"); }
    public com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D getAccelerationStdDev() { throw new NotInSimulatorException("SparkFunOTOS.getAccelerationStdDev()"); }
    public void getPosVelAcc(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg1, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg2) { throw new NotInSimulatorException("SparkFunOTOS.getPosVelAcc()"); }
    public void getPosVelAccStdDev(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg1, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg2) { throw new NotInSimulatorException("SparkFunOTOS.getPosVelAccStdDev()"); }
    public void getPosVelAccAndStdDev(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg1, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg2, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg3, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg4, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg5) { throw new NotInSimulatorException("SparkFunOTOS.getPosVelAccAndStdDev()"); }
    protected com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D readPoseRegs(byte arg0, double arg1, double arg2) { throw new NotInSimulatorException("SparkFunOTOS.readPoseRegs()"); }
    protected void writePoseRegs(byte arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg1, double arg2, double arg3) { throw new NotInSimulatorException("SparkFunOTOS.writePoseRegs()"); }
    protected com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D regsToPose(byte[] arg0, double arg1, double arg2) { throw new NotInSimulatorException("SparkFunOTOS.regsToPose()"); }
    protected void poseToRegs(byte[] arg0, com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg1, double arg2, double arg3) { throw new NotInSimulatorException("SparkFunOTOS.poseToRegs()"); }
    public static class Version {
        public byte minor;
        public byte major;
        protected Version(Placeholder none) { }
        public Version() { throw new NotInSimulatorException("SparkFunOTOS.Version"); }
        public Version(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.Version"); }
        public void set(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.Version.set()"); }
        public byte get() { throw new NotInSimulatorException("SparkFunOTOS.Version.get()"); }
    }
    public static class SelfTestConfig {
        public boolean start;
        public boolean inProgress;
        public boolean pass;
        public boolean fail;
        protected SelfTestConfig(Placeholder none) { }
        public SelfTestConfig() { throw new NotInSimulatorException("SparkFunOTOS.SelfTestConfig"); }
        public SelfTestConfig(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.SelfTestConfig"); }
        public void set(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.SelfTestConfig.set()"); }
        public byte get() { throw new NotInSimulatorException("SparkFunOTOS.SelfTestConfig.get()"); }
    }
    public static class SignalProcessConfig {
        public boolean enLut;
        public boolean enAcc;
        public boolean enRot;
        public boolean enVar;
        protected SignalProcessConfig(Placeholder none) { }
        public SignalProcessConfig() { throw new NotInSimulatorException("SparkFunOTOS.SignalProcessConfig"); }
        public SignalProcessConfig(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.SignalProcessConfig"); }
        public void set(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.SignalProcessConfig.set()"); }
        public byte get() { throw new NotInSimulatorException("SparkFunOTOS.SignalProcessConfig.get()"); }
    }
    public static class Status {
        public boolean warnTiltAngle;
        public boolean warnOpticalTracking;
        public boolean errorPaa;
        public boolean errorLsm;
        protected Status(Placeholder none) { }
        public Status() { throw new NotInSimulatorException("SparkFunOTOS.Status"); }
        public Status(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.Status"); }
        public void set(byte arg0) { throw new NotInSimulatorException("SparkFunOTOS.Status.set()"); }
        public byte get() { throw new NotInSimulatorException("SparkFunOTOS.Status.get()"); }
    }
    public static class Pose2D {
        public double x;
        public double y;
        public double h;
        protected Pose2D(Placeholder none) { }
        public Pose2D() { throw new NotInSimulatorException("SparkFunOTOS.Pose2D"); }
        public Pose2D(double arg0, double arg1, double arg2) { throw new NotInSimulatorException("SparkFunOTOS.Pose2D"); }
        public void set(com.qualcomm.hardware.sparkfun.SparkFunOTOS.Pose2D arg0) { throw new NotInSimulatorException("SparkFunOTOS.Pose2D.set()"); }
    }
}
