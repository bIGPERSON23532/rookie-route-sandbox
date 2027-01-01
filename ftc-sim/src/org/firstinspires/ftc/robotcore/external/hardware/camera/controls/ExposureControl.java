package org.firstinspires.ftc.robotcore.external.hardware.camera.controls;

import java.util.concurrent.TimeUnit;

/** How long the camera takes for each picture. */
public interface ExposureControl extends CameraControl {
    enum Mode { Unknown, Auto, ContinuousAuto, Manual, ShutterPriority, AperturePriority }

    long unknownExposure = 0;

    Mode getMode();

    boolean setMode(Mode mode);

    boolean isModeSupported(Mode mode);

    long getMinExposure(TimeUnit resultUnit);

    long getMaxExposure(TimeUnit resultUnit);

    long getExposure(TimeUnit resultUnit);

    boolean setExposure(long duration, TimeUnit durationUnit);

    boolean isExposureSupported();

    boolean getAePriority();

    boolean setAePriority(boolean priority);
}
