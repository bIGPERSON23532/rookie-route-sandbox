package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface HardwareDeviceHealth {
    void setHealthStatus(com.qualcomm.robotcore.hardware.HardwareDeviceHealth.HealthStatus arg0);
    com.qualcomm.robotcore.hardware.HardwareDeviceHealth.HealthStatus getHealthStatus();
    public enum HealthStatus {
        UNKNOWN, HEALTHY, UNHEALTHY, CLOSED;
    }
}
