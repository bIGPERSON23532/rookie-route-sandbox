package org.firstinspires.ftc.robotcore.external.hardware.camera.controls;

/** How much the camera brightens each picture. */
public interface GainControl extends CameraControl {
    int getMinGain();

    int getMaxGain();

    int getGain();

    boolean setGain(int gain);
}
