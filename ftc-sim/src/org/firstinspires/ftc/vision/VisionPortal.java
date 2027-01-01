package org.firstinspires.ftc.vision;

import android.util.Size;
import ftcsim.CameraReader;
import ftcsim.NotInSimulatorException;
import ftcsim.Pictures;
import ftcsim.SimCameraManager;
import ftcsim.SimWebcam;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.firstinspires.ftc.robotcore.external.hardware.camera.BuiltinCameraDirection;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.CameraControl;
import org.firstinspires.ftc.robotcore.external.stream.CameraStreamSource;

/** Turns a camera on and passes what it sees to processors. Settings for the picture on the robot's screen do nothing here. */
public abstract class VisionPortal implements CameraStreamSource {
    public static final int DEFAULT_VIEW_CONTAINER_ID = 1;

    public enum StreamFormat { YUY2, MJPEG }

    public enum MultiPortalLayout { VERTICAL, HORIZONTAL }

    public enum CameraState {
        OPENING_CAMERA_DEVICE, CAMERA_DEVICE_READY, STARTING_STREAM, STREAMING, STOPPING_STREAM, CLOSING_CAMERA_DEVICE, CAMERA_DEVICE_CLOSED, ERROR
    }

    /** Numbers for the parts of a divided screen, one for each portal. */
    public static int[] makeMultiPortalView(int numPortals, MultiPortalLayout layout) {
        int[] ids = new int[numPortals];
        for (int i = 0; i < numPortals; i++) ids[i] = DEFAULT_VIEW_CONTAINER_ID + 1 + i;
        return ids;
    }

    public static VisionPortal easyCreateWithDefaults(CameraName cameraName, VisionProcessor... processors) {
        return new Builder().setCamera(cameraName).addProcessors(processors).build();
    }

    public static VisionPortal easyCreateWithDefaults(BuiltinCameraDirection cameraDirection, VisionProcessor... processors) {
        return new Builder().setCamera(cameraDirection).addProcessors(processors).build();
    }

    public static class Builder {
        private CameraName camera;
        private int liveViewContainerId = DEFAULT_VIEW_CONTAINER_ID;
        private boolean autoStart = true;
        private Size resolution = new Size(640, 480);
        private StreamFormat streamFormat;
        private final List<VisionProcessor> processors = new ArrayList<VisionProcessor>();

        public Builder setCamera(CameraName camera) { this.camera = camera; return this; }

        public Builder setCamera(BuiltinCameraDirection cameraDirection) { throw new NotInSimulatorException("A phone's own camera"); }

        public Builder setStreamFormat(StreamFormat streamFormat) { this.streamFormat = streamFormat; return this; }

        public Builder enableLiveView(boolean enableLiveView) { return setLiveViewContainerId(enableLiveView ? DEFAULT_VIEW_CONTAINER_ID : 0); }

        public Builder setAutoStopLiveView(boolean autoStopLiveView) { return this; }

        public Builder setLiveViewContainerId(int liveViewContainerId) { this.liveViewContainerId = liveViewContainerId; return this; }

        public Builder setCameraResolution(Size cameraResolution) { resolution = cameraResolution; return this; }

        public Builder addProcessor(VisionProcessor processor) { processors.add(processor); return this; }

        public Builder addProcessors(VisionProcessor... processors) { Collections.addAll(this.processors, processors); return this; }

        public Builder setAutoStartStreamOnBuild(boolean autoStartStreamOnBuild) { autoStart = autoStartStreamOnBuild; return this; }

        public Builder setShowStatsOverlay(boolean showStatsOverlay) { return this; }

        public VisionPortal build() {
            if (camera == null) throw new RuntimeException("You can't build a vision portal without setting a camera!");
            if (streamFormat != null && !camera.isWebcam() && !camera.isSwitchable()) throw new IllegalStateException("setStreamFormat() may only be used with a webcam");
            for (VisionProcessor processor : processors) if (!(processor instanceof CameraReader) && Pictures.get() == null) throw new NotInSimulatorException("A VisionProcessor of your own");
            SimWebcam[] cameras = camera instanceof SimCameraManager.Switchable ? ((SimCameraManager.Switchable) camera).members : new SimWebcam[] {(SimWebcam) camera};
            VisionPortal portal = new VisionPortalImpl(cameras, camera.isSwitchable(), autoStart, resolution, liveViewContainerId, new ArrayList<VisionProcessor>(processors));
            processors.clear();
            return portal;
        }
    }

    public abstract void setProcessorEnabled(VisionProcessor processor, boolean enabled);

    public abstract boolean getProcessorEnabled(VisionProcessor processor);

    public abstract CameraState getCameraState();

    public abstract void saveNextFrameRaw(String filename);

    public abstract void stopStreaming();

    public abstract void resumeStreaming();

    public abstract void stopLiveView();

    public abstract void resumeLiveView();

    public abstract float getFps();

    public abstract <T extends CameraControl> T getCameraControl(Class<T> controlType);

    public abstract void setActiveCamera(WebcamName webcamName);

    public abstract WebcamName getActiveCamera();

    public abstract void close();
}
