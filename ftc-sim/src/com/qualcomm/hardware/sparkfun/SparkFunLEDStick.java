package com.qualcomm.hardware.sparkfun;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class SparkFunLEDStick extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<com.qualcomm.robotcore.hardware.I2cDeviceSynchSimple> {
    protected SparkFunLEDStick(Placeholder none) { super((Placeholder) null); }
    public SparkFunLEDStick(com.qualcomm.robotcore.hardware.I2cDeviceSynchSimple arg0, boolean arg1) { super((Placeholder) null); throw new NotInSimulatorException("SparkFunLEDStick"); }
    public void setColor(int arg0, int arg1) { throw new NotInSimulatorException("SparkFunLEDStick.setColor()"); }
    public void setColor(int arg0) { throw new NotInSimulatorException("SparkFunLEDStick.setColor()"); }
    public void setColors(int[] arg0) { throw new NotInSimulatorException("SparkFunLEDStick.setColors()"); }
    public void setBrightness(int arg0, int arg1) { throw new NotInSimulatorException("SparkFunLEDStick.setBrightness()"); }
    public void setBrightness(int arg0) { throw new NotInSimulatorException("SparkFunLEDStick.setBrightness()"); }
    public void turnAllOff() { throw new NotInSimulatorException("SparkFunLEDStick.turnAllOff()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("SparkFunLEDStick.getManufacturer()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("SparkFunLEDStick.doInitialize()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("SparkFunLEDStick.getDeviceName()"); }
}
