package com.qualcomm.robotcore.hardware;

public interface TouchSensor extends HardwareDevice {
    /** 1 when it is pressed and 0 when it isn't. */
    double getValue();

    boolean isPressed();
}
