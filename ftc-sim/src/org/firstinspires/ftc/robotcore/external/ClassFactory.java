package org.firstinspires.ftc.robotcore.external;

import com.qualcomm.robotcore.hardware.HardwareMap;
import ftcsim.SimCameraManager;
import java.util.List;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraManager;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;

public abstract class ClassFactory {
    private static final ClassFactory ONLY = new ClassFactory() {
        @Override public CameraManager getCameraManager() { return new SimCameraManager(); }
    };

    public static ClassFactory getInstance() { return ONLY; }

    public abstract CameraManager getCameraManager();

    public static CameraName createSwitchableCameraNameForAllWebcams(HardwareMap hardwareMap) {
        List<WebcamName> all = hardwareMap.getAll(WebcamName.class);
        return ONLY.getCameraManager().nameForSwitchableCamera(all.toArray(new CameraName[0]));
    }
}
