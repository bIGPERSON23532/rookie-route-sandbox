package com.qualcomm.robotcore.hardware;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface RobotCoreLynxModule extends com.qualcomm.robotcore.hardware.HardwareDevice {
    int getModuleAddress();
    java.lang.String getFirmwareVersionString();
    java.lang.String getNullableFirmwareVersionString();
    boolean isParent();
    void attemptFailSafeAndIgnoreErrors();
}
