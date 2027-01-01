package org.openftc.easyopencv;

import org.firstinspires.ftc.robotcore.internal.camera.calibration.CameraCalibration;

public interface OpenCvWebcam extends OpenCvCamera {
    enum StreamFormat { YUY2, MJPEG }
    void setMillisecondsPermissionTimeout(int ms);
    void startStreaming(int width, int height, OpenCvCameraRotation rotation, StreamFormat streamFormat);
    CameraCalibration getCalibrationIdentity();
}
