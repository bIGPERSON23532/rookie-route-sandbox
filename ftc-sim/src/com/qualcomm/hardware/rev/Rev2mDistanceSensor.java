package com.qualcomm.hardware.rev;

import com.qualcomm.robotcore.hardware.DistanceSensor;

/** The distance sensor the simulator has. The SDK's class also has settings for its I2C port, which are left out. */
public abstract class Rev2mDistanceSensor implements DistanceSensor {
    /** What the sensor's chip says it is. */
    public byte getModelID() { return (byte) 0xEE; }
    public boolean didTimeoutOccur() { return false; }
    @Override public String getDeviceName() { return "REV 2M ToF Distance Sensor"; }
}
