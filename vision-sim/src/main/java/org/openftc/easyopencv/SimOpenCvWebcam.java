package org.openftc.easyopencv;

import ftcsim.CameraMarks;
import ftcsim.CameraWork;
import ftcsim.SimWebcam;
import org.firstinspires.ftc.robotcore.internal.camera.calibration.CameraCalibration;
import org.opencv.core.Core;
import org.opencv.core.Mat;
import rookieroute.vision.Eye;

/** Opens after a moment of the robot's time, and then runs the pipeline on each picture while the program waits. */
final class SimOpenCvWebcam implements OpenCvWebcam {
    private static final int OPENING = 400, STARTING = 300;
    private static final float FPS = 30;

    private final SimWebcam camera;
    private final Runnable work = this::catchUp;
    private AsyncCameraOpenListener listener;
    private boolean opened, streaming;
    /** When it is open, or sends its first picture. */
    private int opensAt, from;
    private int width, height, frames, took;
    private OpenCvCameraRotation rotation = OpenCvCameraRotation.UPRIGHT;
    private volatile OpenCvPipeline pipeline;
    private Mat seen;

    SimOpenCvWebcam(SimWebcam camera) { this.camera = camera; }

    private void catchUp() {
        int now = camera.bridge.getTimeMillis();
        if (listener != null && now >= opensAt) {
            AsyncCameraOpenListener waiting = listener;
            listener = null;
            opened = true;
            waiting.onOpened();
        }
        if (!streaming || now < from) return;
        double[] picture = camera.bridge.readCamera(camera.name);
        if (picture[0] < from) return;
        from = (int) picture[0] + 1;
        long start = System.nanoTime();
        if (seen == null) seen = new Mat();
        Eye.picture(picture, width, height).copyTo(seen);
        if (rotation == OpenCvCameraRotation.UPSIDE_DOWN) Core.rotate(seen, seen, Core.ROTATE_180);
        Mat shown = pipeline == null ? seen : pipeline.processFrameInternal(seen);
        if (shown == null || shown.empty()) throw new OpenCvCameraException("User pipeline returned null or an empty picture");
        took = (int) ((System.nanoTime() - start) / 1000000);
        frames++;
        Eye.show(camera.bridge, camera.name, (int) picture[0], shown);
        camera.bridge.showPicture(camera.name, (int) picture[0], new CameraMarks(width, height).toString());
    }

    @Override public int openCameraDevice() { opened = true; camera.bridge.pause(OPENING); return 0; }
    @Override public void openCameraDeviceAsync(AsyncCameraOpenListener cameraOpenListener) { listener = cameraOpenListener; opensAt = camera.bridge.getTimeMillis() + OPENING; CameraWork.add(work); }
    @Override public void closeCameraDevice() { stopStreaming(); opened = false; listener = null; CameraWork.remove(work); }
    @Override public void closeCameraDeviceAsync(AsyncCameraCloseListener cameraCloseListener) { closeCameraDevice(); cameraCloseListener.onClose(); }

    @Override public void startStreaming(int width, int height) { startStreaming(width, height, OpenCvCameraRotation.UPRIGHT); }
    @Override public void startStreaming(int width, int height, OpenCvCameraRotation rotation, StreamFormat streamFormat) { startStreaming(width, height, rotation); }
    @Override public void startStreaming(int width, int height, OpenCvCameraRotation rotation) {
        if (!opened) throw new OpenCvCameraException("startStreaming() called, but camera is not opened!");
        this.width = width;
        this.height = height;
        this.rotation = rotation;
        from = camera.bridge.getTimeMillis() + STARTING;
        streaming = true;
        CameraWork.remove(work);
        CameraWork.add(work);
    }
    @Override public void stopStreaming() { if (streaming) camera.bridge.showPicture(camera.name, -1, ""); streaming = false; }
    @Override public void setPipeline(OpenCvPipeline pipeline) { this.pipeline = pipeline; }

    @Override public int getFrameCount() { return frames; }
    @Override public float getFps() { return streaming && frames > 0 ? FPS : 0; }
    @Override public int getPipelineTimeMs() { return took; }
    @Override public int getOverheadTimeMs() { return 0; }
    @Override public int getTotalFrameTimeMs() { return took; }
    @Override public int getCurrentPipelineMaxFps() { return 1000 / Math.max(1, took); }

    @Override public void setMillisecondsPermissionTimeout(int ms) {}
    @Override public CameraCalibration getCalibrationIdentity() { return Eye.lens(width == 0 ? 640 : width, height == 0 ? 480 : height); }
    @Override public void showFpsMeterOnViewport(boolean show) {}
    @Override public void pauseViewport() {}
    @Override public void resumeViewport() {}
    @Override public void setViewportRenderer(ViewportRenderer renderer) {}
    @Override public void setViewportRenderingPolicy(ViewportRenderingPolicy policy) {}
}
