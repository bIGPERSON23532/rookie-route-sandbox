package com.qualcomm.robotcore.hardware;

public interface NormalizedColorSensor extends HardwareDevice {
    NormalizedRGBA getNormalizedColors();

    float getGain();

    /** Multiplies the colors by this. Use more than 1 when they come out too low. */
    void setGain(float newGain);
}
