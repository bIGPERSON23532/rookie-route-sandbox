package org.firstinspires.ftc.robotcore.external.hardware.camera;

import org.firstinspires.ftc.robotcore.internal.system.Deadline;

/** One camera, or a few that take turns. */
public interface CameraName {
    boolean isWebcam();

    boolean isCameraDirection();

    boolean isSwitchable();

    boolean isUnknown();

    boolean requestCameraPermission(Deadline deadline);
}
