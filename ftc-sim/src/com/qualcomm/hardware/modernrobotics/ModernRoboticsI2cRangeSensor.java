package com.qualcomm.hardware.modernrobotics;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class ModernRoboticsI2cRangeSensor extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynch> implements com.qualcomm.robotcore.hardware.DistanceSensor, com.qualcomm.robotcore.hardware.OpticalDistanceSensor, com.qualcomm.robotcore.hardware.I2cAddrConfig {
    public static final com.qualcomm.robotcore.hardware.I2cAddr ADDRESS_I2C_DEFAULT = null;
    protected static final double apiLevelMin = 0.0;
    protected static final double apiLevelMax = 1.0;
    public double aParam;
    public double bParam;
    public double cParam;
    public double dParam;
    public int rawOpticalMinValid;
    protected static final int cmUltrasonicMax = 255;
    protected ModernRoboticsI2cRangeSensor(Placeholder none) { super((Placeholder) null); }
    public ModernRoboticsI2cRangeSensor(com.qualcomm.robotcore.hardware.I2cDeviceSynch arg0, boolean arg1) { super((Placeholder) null); throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor"); }
    protected void setOptimalReadWindow() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.setOptimalReadWindow()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.doInitialize()"); }
    public double getDistance(org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getDistance()"); }
    protected double cmFromOptical(int arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.cmFromOptical()"); }
    public double cmUltrasonic() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.cmUltrasonic()"); }
    public double cmOptical() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.cmOptical()"); }
    public double getLightDetected() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getLightDetected()"); }
    public double getRawLightDetected() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getRawLightDetected()"); }
    public double getRawLightDetectedMax() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getRawLightDetectedMax()"); }
    public void enableLed(boolean arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.enableLed()"); }
    public java.lang.String status() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.status()"); }
    public int rawUltrasonic() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.rawUltrasonic()"); }
    public int rawOptical() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.rawOptical()"); }
    public void setI2cAddress(com.qualcomm.robotcore.hardware.I2cAddr arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.setI2cAddress()"); }
    public com.qualcomm.robotcore.hardware.I2cAddr getI2cAddress() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getI2cAddress()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.getDeviceName()"); }
    public byte read8(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cRangeSensor.Register arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.read8()"); }
    public void write8(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cRangeSensor.Register arg0, byte arg1) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.write8()"); }
    protected int readUnsignedByte(com.qualcomm.hardware.modernrobotics.ModernRoboticsI2cRangeSensor.Register arg0) { throw new NotInSimulatorException("ModernRoboticsI2cRangeSensor.readUnsignedByte()"); }
    public enum Register {
        FIRST, FIRMWARE_REV, MANUFACTURE_CODE, SENSOR_ID, ULTRASONIC, OPTICAL, LAST, UNKNOWN;
    }
}
