package org.openftc.easyopencv;

import org.firstinspires.ftc.robotcore.external.stream.CameraStreamSource;

/** A camera for an OpenCvPipeline. Settings for the robot's screen do nothing here. */
public interface OpenCvCamera extends CameraStreamSource {
    int CAMERA_OPEN_ERROR_FAILURE_TO_OPEN_CAMERA_DEVICE = -1;
    int CAMERA_OPEN_ERROR_POSTMORTEM_OPMODE = -2;

    interface AsyncCameraOpenListener { void onOpened(); void onError(int errorCode); }
    interface AsyncCameraCloseListener { void onClose(); }
    enum ViewportRenderer { SOFTWARE, GPU_ACCELERATED, NATIVE_VIEW }
    enum ViewportRenderingPolicy { MAXIMIZE_EFFICIENCY, OPTIMIZE_VIEW }

    @Deprecated int openCameraDevice();
    void openCameraDeviceAsync(AsyncCameraOpenListener cameraOpenListener);
    void closeCameraDevice();
    void closeCameraDeviceAsync(AsyncCameraCloseListener cameraCloseListener);
    void showFpsMeterOnViewport(boolean show);
    void pauseViewport();
    void resumeViewport();
    void setViewportRenderer(ViewportRenderer renderer);
    void setViewportRenderingPolicy(ViewportRenderingPolicy policy);
    void startStreaming(int width, int height);
    void startStreaming(int width, int height, OpenCvCameraRotation rotation);
    void stopStreaming();
    void setPipeline(OpenCvPipeline pipeline);
    int getFrameCount();
    float getFps();
    int getPipelineTimeMs();
    int getOverheadTimeMs();
    int getTotalFrameTimeMs();
    int getCurrentPipelineMaxFps();
}
