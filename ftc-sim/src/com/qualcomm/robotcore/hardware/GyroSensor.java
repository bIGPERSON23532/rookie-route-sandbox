package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface GyroSensor extends com.qualcomm.robotcore.hardware.HardwareDevice {
    void calibrate();
    boolean isCalibrating();
    int getHeading();
    double getRotationFraction();
    int rawX();
    int rawY();
    int rawZ();
    void resetZAxisIntegrator();
    java.lang.String status();
}
