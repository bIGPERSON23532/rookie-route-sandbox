package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class LED implements com.qualcomm.robotcore.hardware.HardwareDevice, com.qualcomm.robotcore.hardware.SwitchableLight {
    protected LED(Placeholder none) { }
    public void enable(boolean arg0) { throw new NotInSimulatorException("LED.enable()"); }
    public boolean isLightOn() { throw new NotInSimulatorException("LED.isLightOn()"); }
    public void enableLight(boolean arg0) { throw new NotInSimulatorException("LED.enableLight()"); }
    public com.qualcomm.robotcore.hardware.HardwareDevice.Manufacturer getManufacturer() { throw new NotInSimulatorException("LED.getManufacturer()"); }
    public java.lang.String getDeviceName() { throw new NotInSimulatorException("LED.getDeviceName()"); }
    public java.lang.String getConnectionInfo() { throw new NotInSimulatorException("LED.getConnectionInfo()"); }
    public int getVersion() { throw new NotInSimulatorException("LED.getVersion()"); }
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("LED.resetDeviceConfigurationForOpMode()"); }
    public void close() { throw new NotInSimulatorException("LED.close()"); }
    public void on() { throw new NotInSimulatorException("LED.on()"); }
    public void off() { throw new NotInSimulatorException("LED.off()"); }
}
