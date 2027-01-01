package com.qualcomm.robotcore.hardware.usb;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public interface RobotArmingStateNotifier {
    com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.ARMINGSTATE getArmingState();
    void registerCallback(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback arg0, boolean arg1);
    void unregisterCallback(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.Callback arg0);
    public interface Callback {
        void onModuleStateChange(com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier arg0, com.qualcomm.robotcore.hardware.usb.RobotArmingStateNotifier.ARMINGSTATE arg1);
    }
    public enum ARMINGSTATE {
        ARMED, PRETENDING, DISARMED, CLOSED, TO_ARMED, TO_PRETENDING, TO_DISARMED;
    }
}
