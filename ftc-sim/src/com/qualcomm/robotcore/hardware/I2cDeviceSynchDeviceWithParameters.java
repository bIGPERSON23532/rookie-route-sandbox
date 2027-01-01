package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public abstract class I2cDeviceSynchDeviceWithParameters<DEVICE_CLIENT extends com.qualcomm.robotcore.hardware.I2cDeviceSynchSimple, PARAMETERS> extends com.qualcomm.robotcore.hardware.I2cDeviceSynchDevice<DEVICE_CLIENT> {
    protected volatile PARAMETERS parameters;
    protected final PARAMETERS defaultParameters;
    protected I2cDeviceSynchDeviceWithParameters(Placeholder none) { super((Placeholder) null); defaultParameters = null; }
    protected I2cDeviceSynchDeviceWithParameters(DEVICE_CLIENT arg0, boolean arg1, PARAMETERS arg2) { super((Placeholder) null); throw new NotInSimulatorException("I2cDeviceSynchDeviceWithParameters"); }
    public PARAMETERS getParameters() { throw new NotInSimulatorException("I2cDeviceSynchDeviceWithParameters.getParameters()"); }
    protected boolean doInitialize() { throw new NotInSimulatorException("I2cDeviceSynchDeviceWithParameters.doInitialize()"); }
    public void resetDeviceConfigurationForOpMode() { throw new NotInSimulatorException("I2cDeviceSynchDeviceWithParameters.resetDeviceConfigurationForOpMode()"); }
    public boolean initialize(PARAMETERS arg0) { throw new NotInSimulatorException("I2cDeviceSynchDeviceWithParameters.initialize()"); }
    protected abstract boolean internalInitialize(PARAMETERS arg0);
}
