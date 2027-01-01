package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface DigitalChannel extends com.qualcomm.robotcore.hardware.HardwareDevice {
    com.qualcomm.robotcore.hardware.DigitalChannel.Mode getMode();
    void setMode(com.qualcomm.robotcore.hardware.DigitalChannel.Mode arg0);
    boolean getState();
    void setState(boolean arg0);
    public enum Mode {
        INPUT, OUTPUT;
    }
}
