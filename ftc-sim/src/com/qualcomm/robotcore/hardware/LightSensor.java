package com.qualcomm.robotcore.hardware;

public interface LightSensor extends HardwareDevice {
    double getLightDetected();

    double getRawLightDetected();

    double getRawLightDetectedMax();

    void enableLed(boolean enable);

    String status();
}
