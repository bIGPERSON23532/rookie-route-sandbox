package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface I2cDeviceSynchSimple extends com.qualcomm.robotcore.hardware.HardwareDevice, com.qualcomm.robotcore.hardware.HardwareDeviceHealth, com.qualcomm.robotcore.hardware.I2cAddrConfig, com.qualcomm.robotcore.hardware.RobotConfigNameable {
    byte read8();
    byte read8(int arg0);
    byte[] read(int arg0);
    byte[] read(int arg0, int arg1);
    void write8(int arg0);
    void write8(int arg0, int arg1);
    void write(byte[] arg0);
    void write(int arg0, byte[] arg1);
    void enableWriteCoalescing(boolean arg0);
    boolean isWriteCoalescingEnabled();
    boolean isArmed();
    void setI2cAddr(com.qualcomm.robotcore.hardware.I2cAddr arg0);
    com.qualcomm.robotcore.hardware.I2cAddr getI2cAddr();
    void setLogging(boolean arg0);
    boolean getLogging();
    void setLoggingTag(java.lang.String arg0);
    java.lang.String getLoggingTag();
}
