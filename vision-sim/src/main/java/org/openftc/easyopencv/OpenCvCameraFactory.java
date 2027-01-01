package org.openftc.easyopencv;

import ftcsim.NotInSimulatorException;
import ftcsim.SimWebcam;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;

public abstract class OpenCvCameraFactory {
    private static final OpenCvCameraFactory ONLY = new OpenCvCameraFactory() {
        @Override public OpenCvWebcam createWebcam(WebcamName name) { return new SimOpenCvWebcam((SimWebcam) name); }
    };
    public static OpenCvCameraFactory getInstance() { return ONLY; }

    public abstract OpenCvWebcam createWebcam(WebcamName cameraName);
    public OpenCvWebcam createWebcam(WebcamName cameraName, int viewportContainerId) { return createWebcam(cameraName); }
    public OpenCvCamera createInternalCamera(Object direction) { throw phone(); }
    public OpenCvCamera createInternalCamera(Object direction, int viewportContainerId) { throw phone(); }
    public int[] splitLayoutForMultipleViewports(int containerId, int numViewports, Object method) { int[] ids = new int[numViewports]; for (int i = 0; i < numViewports; i++) ids[i] = containerId + 1 + i; return ids; }
    private static NotInSimulatorException phone() { return new NotInSimulatorException("A phone's own camera"); }
}
