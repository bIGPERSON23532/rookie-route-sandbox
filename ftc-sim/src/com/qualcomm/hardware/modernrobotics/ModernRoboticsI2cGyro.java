package com.qualcomm.hardware.modernrobotics;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class ModernRoboticsI2cGyro extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynch> implements com.qualcomm.robotcore.hardware.GyroSensor, com.qualcomm.robotcore.hardware.Gyroscope, com.qualcomm.robotcore.hardware.IntegratingGyroscope, com.qualcomm.robotcore.hardware.I2cAddrConfig {
    public static final com.qualcomm.robotcore.hardware.I2cAddr ADDRESS_I2C_DEFAULT = null;
    protected float degreesPerSecondPerDigit;
    protected com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.HeadingMode headingMode;
    protected float degreesPerZAxisTick;
    protected ModernRoboticsI2cGyro(Placeholder none) { super((Placeholder) null); }
    public ModernRoboticsI2cGyro(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0, boolean arg1) { super((Placeholder) null); throw new NotInSimulatorException("ModernRoboticsI2cGyro"); }
    protected void setOptimalReadWindow() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.setOptimalReadWindow()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.doInitialize()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getDeviceName()"); }
    public byte read8(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Register arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.read8()"); }
    public void write8(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Register arg0, byte arg1) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.write8()"); }
    public short readShort(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Register arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.readShort()"); }
    public void writeShort(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Register arg0, short arg1) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.writeShort()"); }
    public void writeCommand(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Command arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.writeCommand()"); }
    public com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Command readCommand() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.readCommand()"); }
    public java.util.Set<org.firstinspires.ftc.robotcore.external.navigation.Axis> getAngularVelocityAxes() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getAngularVelocityAxes()"); }
    public java.util.Set<org.firstinspires.ftc.robotcore.external.navigation.Axis> getAngularOrientationAxes() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getAngularOrientationAxes()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity getAngularVelocity(org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getAngularVelocity()"); }
    public org.firstinspires.ftc.robotcore.external.navigation.Orientation getAngularOrientation(org.firstinspires.ftc.robotcore.external.navigation.AxesReference arg0, org.firstinspires.ftc.robotcore.external.navigation.AxesOrder arg1, org.firstinspires.ftc.robotcore.external.navigation.AngleUnit arg2) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getAngularOrientation()"); }
    public void setHeadingMode(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.HeadingMode arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.setHeadingMode()"); }
    public com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.HeadingMode getHeadingMode() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getHeadingMode()"); }
    public int rawX() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.rawX()"); }
    public int rawY() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.rawY()"); }
    public int rawZ() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.rawZ()"); }
    public int getZAxisOffset() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getZAxisOffset()"); }
    public void setZAxisOffset(short arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.setZAxisOffset()"); }
    public int getZAxisScalingCoefficient() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getZAxisScalingCoefficient()"); }
    public void setZAxisScalingCoefficient(int arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.setZAxisScalingCoefficient()"); }
    public int getIntegratedZValue() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getIntegratedZValue()"); }
    public int getHeading() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getHeading()"); }
    protected int truncate(float arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.truncate()"); }
    protected float normalize0359(float arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.normalize0359()"); }
    protected float degreesZFromIntegratedZ(int arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.degreesZFromIntegratedZ()"); }
    public void resetZAxisIntegrator() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.resetZAxisIntegrator()"); }
    public java.lang.String status() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.status()"); }
    public void calibrate() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.calibrate()"); }
    public boolean isCalibrating() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.isCalibrating()"); }
    public void setI2cAddress(com.qualcomm.robotcore.hardware.I2cAddr arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.setI2cAddress()"); }
    public com.qualcomm.robotcore.hardware.I2cAddr getI2cAddress() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getI2cAddress()"); }
    public double getRotationFraction() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getRotationFraction()"); }
    public com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.MeasurementMode getMeasurementMode() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.getMeasurementMode()"); }
    protected void notSupported() { throw new NotInSimulatorException("ModernRoboticsI2cGyro.notSupported()"); }
    public enum HeadingMode {
        HEADING_CARTESIAN, HEADING_CARDINAL;
    }
    public enum Register {
        READ_WINDOW_FIRST, FIRMWARE_REV, MANUFACTURE_CODE, SENSOR_ID, COMMAND, HEADING_DATA, INTEGRATED_Z_VALUE, RAW_X_VAL, RAW_Y_VAL, RAW_Z_VAL, Z_AXIS_OFFSET, Z_AXIS_SCALE_COEF, READ_WINDOW_LAST, UNKNOWN;
        public static com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Register fromByte(byte arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.Register.fromByte()"); }
    }
    public enum Command {
        NORMAL, CALIBRATE, RESET_Z_AXIS, WRITE_EEPROM, UNKNOWN;
        public static com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cGyro.Command fromByte(byte arg0) { throw new NotInSimulatorException("ModernRoboticsI2cGyro.Command.fromByte()"); }
    }
    public enum MeasurementMode {
        GYRO_CALIBRATION_PENDING, GYRO_CALIBRATING, GYRO_NORMAL;
    }
}
