package org.firstinspires.ftc.robotcore.external.hardware.camera;

import com.qualcomm.robotcore.hardware.HardwareDevice;

/** A webcam in the robot's configuration. */
public interface WebcamName extends CameraName, HardwareDevice {
    String getUsbDeviceNameIfAttached();

    boolean isAttached();
}
