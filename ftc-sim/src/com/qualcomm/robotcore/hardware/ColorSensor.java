package com.qualcomm.robotcore.hardware;

public interface ColorSensor extends HardwareDevice {
    int red();

    int green();

    int blue();

    /** How much light comes back in all. */
    int alpha();

    /** All four in one number, for the methods of android.graphics.Color. */
    int argb();

    void enableLed(boolean enable);

    void setI2cAddress(I2cAddr newAddress);

    I2cAddr getI2cAddress();
}
