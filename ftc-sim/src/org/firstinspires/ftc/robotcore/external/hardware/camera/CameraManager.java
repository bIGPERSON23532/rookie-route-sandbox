package org.firstinspires.ftc.robotcore.external.hardware.camera;

import java.util.List;
import org.firstinspires.ftc.robotcore.internal.camera.delegating.SwitchableCameraName;

public interface CameraManager {
    List<WebcamName> getAllWebcams();

    CameraName nameFromCameraDirection(BuiltinCameraDirection cameraDirection);

    CameraName nameForUnknownCamera();

    /** One name for a few webcams, of which one is on at a time. */
    SwitchableCameraName nameForSwitchableCamera(CameraName... cameraNames);
}
