package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public abstract class I2cDeviceSynchDevice<DEVICE_CLIENT extends com.qualcomm.robotcore.hardware.I2cDeviceSynchSimple> implements com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback, com.qualcomm.robotcore.hardware.HardwareDevice {
    protected DEVICE_CLIENT deviceClient;
    protected boolean deviceClientIsOwned;
    protected boolean isInitialized;
    protected I2cDeviceSynchDevice(Placeholder none) { }
    protected I2cDeviceSynchDevice(DEVICE_CLIENT arg0, boolean arg1) { throw new NotInSimulatorException("I2cDeviceSynchDevice"); }
    protected void registerArmingStateCallback(boolean arg0) { throw new NotInSimulatorException("I2cDeviceSynchDevice.registerArmingStateCallback()"); }
    protected void engage() { throw new NotInSimulatorException("I2cDeviceSynchDevice.engage()"); }
    protected void disengage() { throw new NotInSimulatorException("I2cDeviceSynchDevice.disengage()"); }
    public DEVICE_CLIENT getDeviceClient() { throw new NotInSimulatorException("I2cDeviceSynchDevice.getDeviceClient()"); }
    public void onModuleStateChange(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier arg0, com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.ARMINGSTATE arg1) { throw new NotInSimulatorException("I2cDeviceSynchDevice.onModuleStateChange()"); }
    protected void initializeIfNecessary() { throw new NotInSimulatorException("I2cDeviceSynchDevice.initializeIfNecessary()"); }
    public boolean initialize() { throw new NotInSimulatorException("I2cDeviceSynchDevice.initialize()"); }
    protected abstract boolean doInitialize();
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("I2cDeviceSynchDevice.resetDeviceConfigurationForOpMode()"); }
    public void close() { throw new NotInSimulatorException("I2cDeviceSynchDevice.close()"); }
    public int getVersion() { throw new NotInSimulatorException("I2cDeviceSynchDevice.getVersion()"); }
    public java.lang.String getConnectionInfo() { throw new NotInSimulatorException("I2cDeviceSynchDevice.getConnectionInfo()"); }
}
