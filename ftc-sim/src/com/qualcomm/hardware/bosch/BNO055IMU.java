package com.qualcomm.hardware.bosch;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface BNO055IMU {
    com.qualcomm.robotcore.hardware.I2cAddr I2CADDR_UNSPECIFIED = null;
    com.qualcomm.robotcore.hardware.I2cAddr I2CADDR_DEFAULT = null;
    com.qualcomm.robotcore.hardware.I2cAddr I2CADDR_ALTERNATE = null;
    boolean initialize(com.qualcomm.hardware.bosch.BNO055IMU.Parameters arg0);
    com.qualcomm.hardware.bosch.BNO055IMU.Parameters getParameters();
    void close();
    org.firstinspires.ftc.robotcore.external.navigation.Orientation getAngularOrientation();
    org.firstinspires.ftc.robotcore.external.navigation.Orientation getAngularOrientation(org.firstinspires.ftc.robotcore.external.navigation.AxesReference arg0, org.firstinspires.ftc.robotcore.external.navigation.AxesOrder arg1, org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg2);
    org.firstinspires.ftc.robotcore.external.navigation.Acceleration getOverallAcceleration();
    org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity getAngularVelocity();
    org.firstinspires.ftc.robotcore.external.navigation.Acceleration getLinearAcceleration();
    org.firstinspires.ftc.robotcore.external.navigation.Acceleration getGravity();
    org.firstinspires.ftc.robotcore.external.navigation.Quaternion getQuaternionOrientation();
    org.firstinspires.ftc.robotcore.external.navigation.Position getPosition();
    org.firstinspires.ftc.robotcore.external.navigation.Velocity getVelocity();
    org.firstinspires.ftc.robotcore.external.navigation.Acceleration getAcceleration();
    void startAccelerationIntegration(org.firstinspires.ftc.robotcore.external.navigation.Position arg0, org.firstinspires.ftc.robotcore.external.navigation.Velocity arg1, int arg2);
    void stopAccelerationIntegration();
    com.qualcomm.hardware.bosch.BNO055IMU.SystemStatus getSystemStatus();
    com.qualcomm.hardware.bosch.BNO055IMU.SystemError getSystemError();
    com.qualcomm.hardware.bosch.BNO055IMU.CalibrationStatus getCalibrationStatus();
    boolean isSystemCalibrated();
    boolean isGyroCalibrated();
    boolean isAccelerometerCalibrated();
    boolean isMagnetometerCalibrated();
    com.qualcomm.hardware.bosch.BNO055IMU.CalibrationData readCalibrationData();
    void writeCalibrationData(com.qualcomm.hardware.bosch.BNO055IMU.CalibrationData arg0);
    byte read8(com.qualcomm.hardware.bosch.BNO055IMU.Register arg0);
    byte[] read(com.qualcomm.hardware.bosch.BNO055IMU.Register arg0, int arg1);
    void write8(com.qualcomm.hardware.bosch.BNO055IMU.Register arg0, int arg1);
    void write(com.qualcomm.hardware.bosch.BNO055IMU.Register arg0, byte[] arg1);
    public enum Register {
        PAGE_ID, CHIP_ID, ACC_ID, MAG_ID, GYR_ID, SW_REV_ID_LSB, SW_REV_ID_MSB, BL_REV_ID, ACC_DATA_X_LSB, ACC_DATA_X_MSB, ACC_DATA_Y_LSB, ACC_DATA_Y_MSB, ACC_DATA_Z_LSB, ACC_DATA_Z_MSB, MAG_DATA_X_LSB, MAG_DATA_X_MSB, MAG_DATA_Y_LSB, MAG_DATA_Y_MSB, MAG_DATA_Z_LSB, MAG_DATA_Z_MSB, GYR_DATA_X_LSB, GYR_DATA_X_MSB, GYR_DATA_Y_LSB, GYR_DATA_Y_MSB, GYR_DATA_Z_LSB, GYR_DATA_Z_MSB, EUL_H_LSB, EUL_H_MSB, EUL_R_LSB, EUL_R_MSB, EUL_P_LSB, EUL_P_MSB, QUA_DATA_W_LSB, QUA_DATA_W_MSB, QUA_DATA_X_LSB, QUA_DATA_X_MSB, QUA_DATA_Y_LSB, QUA_DATA_Y_MSB, QUA_DATA_Z_LSB, QUA_DATA_Z_MSB, LIA_DATA_X_LSB, LIA_DATA_X_MSB, LIA_DATA_Y_LSB, LIA_DATA_Y_MSB, LIA_DATA_Z_LSB, LIA_DATA_Z_MSB, GRV_DATA_X_LSB, GRV_DATA_X_MSB, GRV_DATA_Y_LSB, GRV_DATA_Y_MSB, GRV_DATA_Z_LSB, GRV_DATA_Z_MSB, TEMP, CALIB_STAT, SELFTEST_RESULT, INTR_STAT, SYS_CLK_STAT, SYS_STAT, SYS_ERR, UNIT_SEL, DATA_SELECT, OPR_MODE, PWR_MODE, SYS_TRIGGER, TEMP_SOURCE, AXIS_MAP_CONFIG, AXIS_MAP_SIGN, SIC_MATRIX_0_LSB, SIC_MATRIX_0_MSB, SIC_MATRIX_1_LSB, SIC_MATRIX_1_MSB, SIC_MATRIX_2_LSB, SIC_MATRIX_2_MSB, SIC_MATRIX_3_LSB, SIC_MATRIX_3_MSB, SIC_MATRIX_4_LSB, SIC_MATRIX_4_MSB, SIC_MATRIX_5_LSB, SIC_MATRIX_5_MSB, SIC_MATRIX_6_LSB, SIC_MATRIX_6_MSB, SIC_MATRIX_7_LSB, SIC_MATRIX_7_MSB, SIC_MATRIX_8_LSB, SIC_MATRIX_8_MSB, ACC_OFFSET_X_LSB, ACC_OFFSET_X_MSB, ACC_OFFSET_Y_LSB, ACC_OFFSET_Y_MSB, ACC_OFFSET_Z_LSB, ACC_OFFSET_Z_MSB, MAG_OFFSET_X_LSB, MAG_OFFSET_X_MSB, MAG_OFFSET_Y_LSB, MAG_OFFSET_Y_MSB, MAG_OFFSET_Z_LSB, MAG_OFFSET_Z_MSB, GYR_OFFSET_X_LSB, GYR_OFFSET_X_MSB, GYR_OFFSET_Y_LSB, GYR_OFFSET_Y_MSB, GYR_OFFSET_Z_LSB, GYR_OFFSET_Z_MSB, ACC_RADIUS_LSB, ACC_RADIUS_MSB, MAG_RADIUS_LSB, MAG_RADIUS_MSB, ACC_CONFIG, MAG_CONFIG, GYR_CONFIG_0, GYR_CONFIG_1, ACC_SLEEP_CONFIG, GYR_SLEEP_CONFIG, INT_MSK, INT_EN, ACC_AM_THRES, ACC_INT_SETTINGS, ACC_HG_DURATION, ACC_HG_THRES, ACC_NM_THRES, ACC_NM_SET, GRYO_INT_SETTING, GRYO_HR_X_SET, GRYO_DUR_X, GRYO_HR_Y_SET, GRYO_DUR_Y, GRYO_HR_Z_SET, GRYO_DUR_Z, GRYO_AM_THRES, GRYO_AM_SET, UNIQUE_ID_FIRST, UNIQUE_ID_LAST;
    }
    public enum SensorMode {
        CONFIG, ACCONLY, MAGONLY, GYRONLY, ACCMAG, ACCGYRO, MAGGYRO, AMG, IMU, COMPASS, M4G, NDOF_FMC_OFF, NDOF, DISABLED;
        public boolean isFusionMode() { throw new NotInSimulatorException("BNO055IMU.SensorMode.isFusionMode()"); }
        public static com.qualcomm.hardware.bosch.BNO055IMU.SensorMode fromByte(byte arg0) { throw new NotInSimulatorException("BNO055IMU.SensorMode.fromByte()"); }
    }
    public static class CalibrationStatus {
        public final byte calibrationStatus;
        protected CalibrationStatus(Placeholder none) { calibrationStatus = 0; }
        public CalibrationStatus(int arg0) { throw new NotInSimulatorException("BNO055IMU.CalibrationStatus"); }
    }
    public enum SystemError {
        UNKNOWN, NO_ERROR, PERIPHERAL_INITIALIZATION_ERROR, SYSTEM_INITIALIZATION_ERROR, SELF_TEST_FAILED, REGISTER_MAP_OUT_OF_RANGE, REGISTER_MAP_ADDRESS_OUT_OF_RANGE, REGISTER_MAP_WRITE_ERROR, LOW_POWER_MODE_NOT_AVAILABLE, ACCELEROMETER_POWER_MODE_NOT_AVAILABLE, FUSION_CONFIGURATION_ERROR, SENSOR_CONFIGURATION_ERROR;
        public static com.qualcomm.hardware.bosch.BNO055IMU.SystemError from(int arg0) { throw new NotInSimulatorException("BNO055IMU.SystemError.from()"); }
    }
    public enum SystemStatus {
        UNKNOWN, IDLE, SYSTEM_ERROR, INITIALIZING_PERIPHERALS, SYSTEM_INITIALIZATION, SELF_TEST, RUNNING_FUSION, RUNNING_NO_FUSION;
        public static com.qualcomm.hardware.bosch.BNO055IMU.SystemStatus from(int arg0) { throw new NotInSimulatorException("BNO055IMU.SystemStatus.from()"); }
        public java.lang.String toShortString() { throw new NotInSimulatorException("BNO055IMU.SystemStatus.toShortString()"); }
    }
    public enum MagPowerMode {
        NORMAL, SLEEP, SUSPEND, FORCE;
    }
    public enum MagOpMode {
        LOW, REGULAR, ENHANCED, HIGH;
    }
    public enum MagRate {
        HZ2, HZ6, HZ8, HZ10, HZ15, HZ20, HZ25, HZ30;
    }
    public enum AccelPowerMode {
        NORMAL, SUSPEND, LOW1, STANDBY, LOW2, DEEP;
    }
    public enum AccelBandwidth {
        HZ7_81, HZ15_63, HZ31_25, HZ62_5, HZ125, HZ250, HZ500, HZ1000;
    }
    public enum AccelRange {
        G2, G4, G8, G16;
    }
    public enum GyroPowerMode {
        NORMAL, FAST, DEEP, SUSPEND, ADVANCED;
    }
    public enum GyroBandwidth {
        HZ523, HZ230, HZ116, HZ47, HZ23, HZ12, HZ64, HZ32;
    }
    public enum GyroRange {
        DPS2000, DPS1000, DPS500, DPS250, DPS125;
    }
    public enum PitchMode {
        WINDOWS, ANDROID;
    }
    public enum AccelUnit {
        METERS_PERSEC_PERSEC, MILLI_EARTH_GRAVITY;
    }
    public enum AngleUnit {
        DEGREES, RADIANS;
        public org.firstinspires.ftc.robotcore.external.navigation.AngleUnit toAngleUnit() { throw new NotInSimulatorException("BNO055IMU.AngleUnit.toAngleUnit()"); }
        public static com.qualcomm.hardware.bosch.BNO055IMU.AngleUnit fromAngleUnit(org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg0) { throw new NotInSimulatorException("BNO055IMU.AngleUnit.fromAngleUnit()"); }
    }
    public enum TempUnit {
        CELSIUS, FARENHEIT;
    }
    public static class CalibrationData implements java.lang.Cloneable {
        public short dxAccel;
        public short dyAccel;
        public short dzAccel;
        public short dxMag;
        public short dyMag;
        public short dzMag;
        public short dxGyro;
        public short dyGyro;
        public short dzGyro;
        public short radiusAccel;
        public short radiusMag;
        protected CalibrationData(Placeholder none) { }
        public CalibrationData() { throw new NotInSimulatorException("BNO055IMU.CalibrationData"); }
        public java.lang.String serialize() { throw new NotInSimulatorException("BNO055IMU.CalibrationData.serialize()"); }
        public static com.qualcomm.hardware.bosch.BNO055IMU.CalibrationData deserialize(java.lang.String arg0) { throw new NotInSimulatorException("BNO055IMU.CalibrationData.deserialize()"); }
        public com.qualcomm.hardware.bosch.BNO055IMU.CalibrationData clone() { throw new NotInSimulatorException("BNO055IMU.CalibrationData.clone()"); }
    }
    public interface AccelerationIntegrator {
        void initialize(com.qualcomm.hardware.bosch.BNO055IMU.Parameters arg0, org.firstinspires.ftc.robotcore.external.navigation.Position arg1, org.firstinspires.ftc.robotcore.external.navigation.Velocity arg2);
        org.firstinspires.ftc.robotcore.external.navigation.Position getPosition();
        org.firstinspires.ftc.robotcore.external.navigation.Velocity getVelocity();
        org.firstinspires.ftc.robotcore.external.navigation.Acceleration getAcceleration();
        void update(org.firstinspires.ftc.robotcore.external.navigation.Acceleration arg0);
    }
    public static class Parameters implements java.lang.Cloneable {
        public com.qualcomm.robotcore.hardware.I2cAddr i2cAddr;
        public com.qualcomm.hardware.bosch.BNO055IMU.SensorMode mode;
        public boolean useExternalCrystal;
        public com.qualcomm.hardware.bosch.BNO055IMU.TempUnit temperatureUnit;
        public com.qualcomm.hardware.bosch.BNO055IMU.AngleUnit angleUnit;
        public com.qualcomm.hardware.bosch.BNO055IMU.AccelUnit accelUnit;
        public com.qualcomm.hardware.bosch.BNO055IMU.PitchMode pitchMode;
        public com.qualcomm.hardware.bosch.BNO055IMU.AccelRange accelRange;
        public com.qualcomm.hardware.bosch.BNO055IMU.AccelBandwidth accelBandwidth;
        public com.qualcomm.hardware.bosch.BNO055IMU.AccelPowerMode accelPowerMode;
        public com.qualcomm.hardware.bosch.BNO055IMU.GyroRange gyroRange;
        public com.qualcomm.hardware.bosch.BNO055IMU.GyroBandwidth gyroBandwidth;
        public com.qualcomm.hardware.bosch.BNO055IMU.GyroPowerMode gyroPowerMode;
        public com.qualcomm.hardware.bosch.BNO055IMU.MagRate magRate;
        public com.qualcomm.hardware.bosch.BNO055IMU.MagOpMode magOpMode;
        public com.qualcomm.hardware.bosch.BNO055IMU.MagPowerMode magPowerMode;
        public com.qualcomm.hardware.bosch.BNO055IMU.CalibrationData calibrationData;
        public java.lang.String calibrationDataFile;
        public com.qualcomm.hardware.bosch.BNO055IMU.AccelerationIntegrator accelerationIntegrationAlgorithm;
        public boolean loggingEnabled;
        public java.lang.String loggingTag;
        protected Parameters(Placeholder none) { }
        public Parameters() { throw new NotInSimulatorException("BNO055IMU.Parameters"); }
        public com.qualcomm.hardware.bosch.BNO055IMU.Parameters clone() { throw new NotInSimulatorException("BNO055IMU.Parameters.clone()"); }
    }
}
