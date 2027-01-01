package com.qualcomm.hardware.kauailabs;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class NavxMicroNavigationSensor extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDeviceWithParameters<com.qualcomm.robotcore.hardware.I2cDeviceSynch,com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Parameters> implements com.qualcomm.robotcore.hardware.Gyroscope, com.qualcomm.robotcore.hardware.IntegratingGyroscope, com.qualcomm.robotcore.hardware.I2cAddrConfig {
    public final int NAVX_WRITE_COMMAND_BIT;
    protected static final com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadMode readMode = null;
    protected static final com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow lowerWindow = null;
    protected static final com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow upperWindow = null;
    protected float gyroScaleFactor;
    public static final com.qualcomm.robotcore.hardware.I2cAddr ADDRESS_I2C_DEFAULT = null;
    protected NavxMicroNavigationSensor(Placeholder none) { super((Placeholder) null); NAVX_WRITE_COMMAND_BIT = 0; }
    public NavxMicroNavigationSensor(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0, boolean arg1) { super((Placeholder) null); throw new NotInSimulatorException("NavxMicroNavigationSensor"); }
    protected static com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow newWindow(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0, com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg1) { throw new NotInSimulatorException("NavxMicroNavigationSensor.newWindow()"); }
    protected void setReadWindow() { throw new NotInSimulatorException("NavxMicroNavigationSensor.setReadWindow()"); }
    protected boolean internalInitialize(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Parameters arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.internalInitialize()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("NavxMicroNavigationSensor.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("NavxMicroNavigationSensor.getDeviceName()"); }
    protected void ensureReadWindow(com.qualcomm.robotcore.hardware.I2cDeviceSynch.ReadWindow arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.ensureReadWindow()"); }
    public byte read8(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.read8()"); }
    public short readShort(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.readShort()"); }
    public float readSignedHundredthsFloat(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.readSignedHundredthsFloat()"); }
    protected float shortToSignedHundredths(short arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.shortToSignedHundredths()"); }
    public void write8(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0, byte arg1) { throw new NotInSimulatorException("NavxMicroNavigationSensor.write8()"); }
    public void writeShort(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register arg0, short arg1) { throw new NotInSimulatorException("NavxMicroNavigationSensor.writeShort()"); }
    public boolean isCalibrating() { throw new NotInSimulatorException("NavxMicroNavigationSensor.isCalibrating()"); }
    public java.util.Set<org.firstinspires.ftc.robotcore.external.navigation.Axis> getAngularVelocityAxes() { throw new NotInSimulatorException("NavxMicroNavigationSensor.getAngularVelocityAxes()"); }
    public java.util.Set<org.firstinspires.ftc.robotcore.external.navigation.Axis> getAngularOrientationAxes() { throw new NotInSimulatorException("NavxMicroNavigationSensor.getAngularOrientationAxes()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Orientation getAngularOrientation(org.firstinspires.ftc.robotcore.external.navigation.AxesReference arg0, org.firstinspires.ftc.robotcore.external.navigation.AxesOrder arg1, org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg2) { throw new NotInSimulatorException("NavxMicroNavigationSensor.getAngularOrientation()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity getAngularVelocity(org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.getAngularVelocity()"); }
    public void setI2cAddress(com.qualcomm.robotcore.hardware.I2cAddr arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.setI2cAddress()"); }
    public com.qualcomm.robotcore.hardware.I2cAddr getI2cAddress() { throw new NotInSimulatorException("NavxMicroNavigationSensor.getI2cAddress()"); }
    public enum Register {
        FIRST, WHOAMI, HW_REV, FW_VER_MAJOR, FW_VER_MINOR, UPDATE_RATE_HZ, ACCEL_FSR_G, GYRO_FSR_DPS_L, GYRO_FSR_DPS_H, OP_STATUS, CAL_STATUS, SELFTEST_STATUS, CAPABILITY_FLAGS_L, CAPABILITY_FLAGS_H, SENSOR_STATUS_L, SENSOR_STATUS_H, TIMESTAMP_L_L, TIMESTAMP_L_H, TIMESTAMP_H_L, TIMESTAMP_H_H, YAW_L, YAW_H, ROLL_L, ROLL_H, PITCH_L, PITCH_H, HEADING_L, HEADING_H, FUSED_HEADING_L, FUSED_HEADING_H, ALTITUDE_I_L, ALTITUDE_I_H, ALTITUDE_D_L, ALTITUDE_D_H, LINEAR_ACC_X_L, LINEAR_ACC_X_H, LINEAR_ACC_Y_L, LINEAR_ACC_Y_H, LINEAR_ACC_Z_L, LINEAR_ACC_Z_H, QUAT_W_L, QUAT_W_H, QUAT_X_L, QUAT_X_H, QUAT_Y_L, QUAT_Y_H, QUAT_Z_L, QUAT_Z_H, MPU_TEMP_C_L, MPU_TEMP_C_H, GYRO_X_L, GYRO_X_H, GYRO_Y_L, GYRO_Y_H, GYRO_Z_L, GYRO_Z_H, ACC_X_L, ACC_X_H, ACC_Y_L, ACC_Y_H, ACC_Z_L, ACC_Z_H, MAG_X_L, MAG_X_H, MAG_Y_L, MAG_Y_H, MAG_Z_L, MAG_Z_H, PRESSURE_IL, PRESSURE_IH, PRESSURE_DL, PRESSURE_DH, PRESSURE_TEMP_L, PRESSURE_TEMP_H, YAW_OFFSET_L, YAW_OFFSET_H, QUAT_OFFSET_W_L, QUAT_OFFSET_W_H, QUAT_OFFSET_X_L, QUAT_OFFSET_X_H, QUAT_OFFSET_Y_L, QUAT_OFFSET_Y_H, QUAT_OFFSET_Z_L, QUAT_OFFSET_Z_H, INTEGRATION_CTL, PAD_UNUSED, VEL_X_I_L, VEL_X_I_H, VEL_X_D_L, VEL_X_D_H, VEL_Y_I_L, VEL_Y_I_H, VEL_Y_D_L, VEL_Y_D_H, VEL_Z_I_L, VEL_Z_I_H, VEL_Z_D_L, VEL_Z_D_H, DISP_X_I_L, DISP_X_I_H, DISP_X_D_L, DISP_X_D_H, DISP_Y_I_L, DISP_Y_I_H, DISP_Y_D_L, DISP_Y_D_H, DISP_Z_I_L, DISP_Z_I_H, DISP_Z_D_L, DISP_Z_D_H, LAST, UNKNOWN;
        public static com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Register fromByte(byte arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.Register.fromByte()"); }
    }
    public static class Parameters implements java.lang.Cloneable {
        public int updateRate;
        protected Parameters(Placeholder none) { }
        public Parameters() { throw new NotInSimulatorException("NavxMicroNavigationSensor.Parameters"); }
        public int realizedUpdateRate() { throw new NotInSimulatorException("NavxMicroNavigationSensor.Parameters.realizedUpdateRate()"); }
        public com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.Parameters clone() { throw new NotInSimulatorException("NavxMicroNavigationSensor.Parameters.clone()"); }
    }
    public enum IntegrationControl {
        RESET_VEL_X, RESET_VEL_Y, RESET_VEL_Z, RESET_DISP_X, RESET_DISP_Y, RESET_DISP_Z, RESET_YAW, RESET_ALL;
        public byte bitor(com.qualcomm.hardware.kauailabs.NavxMicroNavigationSensor.IntegrationControl arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.IntegrationControl.bitor()"); }
        public byte bitor(byte arg0) { throw new NotInSimulatorException("NavxMicroNavigationSensor.IntegrationControl.bitor()"); }
    }
    public enum CalibrationStatus {
        IMU_CAL_INPROGRESS, IMU_CAL_ACCUMULATE, IMU_CAL_COMPLETE, IMU_CAL_MASK, MAG_CAL_COMPLETE, BARO_CAL_COMPLETE;
    }
    public enum SelfTestStatus {
        COMPLETE, RESULT_GYRO_PASSED, RESULT_ACCEL_PASSED, RESULT_MAG_PASSED, RESULT_BARO_PASSED;
    }
    public enum SensorStatus {
        MOVING, YAW_STABLE, MAG_DISTURBANCE, ALTITUDE_VALID, SEALEVEL_PRESS_SET, FUSED_HEADING_VALID;
    }
    public enum OpStatus {
        INITIALIZING, SELFTEST_IN_PROGRESS, ERROR, IMU_AUTOCAL_IN_PROGRESS, NORMAL;
    }
}
