package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. */
@Placeholder
public class AnalogInput implements HardwareDevice {
    protected AnalogInput() { throw missing(); }

    public double getVoltage() { throw missing(); }
    public double getMaxVoltage() { throw missing(); }
    @Override public Manufacturer getManufacturer() { throw missing(); }
    @Override public String getDeviceName() { throw missing(); }
    @Override public String getConnectionInfo() { throw missing(); }
    @Override public int getVersion() { throw missing(); }
    @Override public void resetDeviceConfigurationForOpMode() { throw missing(); }
    @Override public void close() { throw missing(); }

    private static NotInSimulatorException missing() { return new NotInSimulatorException("AnalogInput"); }
}
