package com.qualcomm.hardware.lynx;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface LynxModuleIntf extends com.qualcomm.robotcore.hardware.RobotCoreLynxModule, com.qualcomm.robotcore.hardware.HardwareDevice, com.qualcomm.robotcore.hardware.Engagable {
    boolean isOpen();
    void setAttentionRequired(boolean arg0);
    void noteNotResponding();
    boolean isNotResponding();
}
