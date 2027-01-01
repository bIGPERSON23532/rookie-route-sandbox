package org.firstinspires.ftc.vision;

import android.util.Size;
import ftcsim.CameraMarks;
import ftcsim.CameraReader;
import ftcsim.CameraWork;
import ftcsim.NotInSimulatorException;
import ftcsim.Pictures;
import ftcsim.RobotBridge;
import ftcsim.SimCameraControls;
import ftcsim.SimClock;
import ftcsim.SimWebcam;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.CameraControl;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

/**
 * A camera that needs a moment to open, start and stop, like a real one. There is no thread: whenever code asks
 * something, it first works out what has happened by now, in the robot's time.
 */
final class VisionPortalImpl extends VisionPortal {
    /** Milliseconds each change takes. */
    private static final int OPENING = 400, STARTING = 300, STOPPING = 100, CLOSING = 100;
    private static final float FPS = 30;
    /** The parts of the screen that portals of a program use. Each can show only one. */
    private static final Map<RobotBridge, Set<Integer>> VIEWS = new WeakHashMap<RobotBridge, Set<Integer>>();

    private final SimWebcam[] cameras;
    private final boolean switchable, autoStart;
    private final RobotBridge bridge;
    private final int view;
    private final Map<VisionProcessor, Boolean> processors = new LinkedHashMap<VisionProcessor, Boolean>();
    private final Map<VisionProcessor, CameraReader> readers = new LinkedHashMap<VisionProcessor, CameraReader>();
    private final Map<SimWebcam, SimCameraControls> controls = new LinkedHashMap<SimWebcam, SimCameraControls>();
    private final int width, height;
    private final Runnable work = new Runnable() { @Override public void run() { catchUp(); } };
    private SimWebcam active;
    private CameraState state = CameraState.OPENING_CAMERA_DEVICE;
    /** When the change that is going on is done. */
    private int until;
    /** Pictures from before this time don't count. */
    private double from;
    /** The camera whose picture is on the screen, or null. */
    private SimWebcam shown;

    VisionPortalImpl(SimWebcam[] cameras, boolean switchable, boolean autoStart, Size size, int view, List<VisionProcessor> all) {
        this.cameras = cameras;
        this.switchable = switchable;
        this.autoStart = autoStart;
        this.view = view;
        width = size.getWidth();
        height = size.getHeight();
        active = cameras[0];
        bridge = active.bridge;
        Set<Integer> views = VIEWS.get(bridge);
        if (views == null) VIEWS.put(bridge, views = new HashSet<Integer>());
        if (view != 0 && !views.add(view)) throw new IllegalStateException("When using multiple vision portals, you MUST use setLiveViewContainerId(int), NOT enableLiveView(bool)");
        for (SimWebcam camera : cameras) controls.put(camera, new SimCameraControls());
        Runnable newest = new Runnable() { @Override public void run() { look(); } };
        for (VisionProcessor processor : all) {
            CameraReader reader = processor instanceof CameraReader ? (CameraReader) processor : Pictures.get().reader(processor);
            reader.attach(newest, width, height);
            readers.put(processor, reader);
            processors.put(processor, true);
        }
        until = bridge.getTimeMillis() + OPENING;
        CameraWork.add(work);
    }

    private void change(CameraState next, int takes) {
        state = next;
        until = bridge.getTimeMillis() + takes;
    }

    /** For when code asks something. */
    private void look() {
        SimClock.read(bridge);
        catchUp();
    }

    private synchronized void catchUp() {
        int now = bridge.getTimeMillis();
        if (state == CameraState.OPENING_CAMERA_DEVICE && now >= until) {
            state = autoStart ? CameraState.STARTING_STREAM : CameraState.CAMERA_DEVICE_READY;
            until += STARTING;
        }
        if (state == CameraState.STARTING_STREAM && now >= until) { state = CameraState.STREAMING; from = until; }
        if (state == CameraState.STOPPING_STREAM && now >= until) state = CameraState.CAMERA_DEVICE_READY;
        if (state == CameraState.CLOSING_CAMERA_DEVICE && now >= until) { state = CameraState.CAMERA_DEVICE_CLOSED; CameraWork.remove(work); }
        if (shown != null && (shown != active || state != CameraState.STREAMING)) { bridge.showPicture(shown.name, -1, ""); shown = null; }
        if (state != CameraState.STREAMING) return;
        double[] picture = bridge.readCamera(active.name);
        if (picture[0] < from) return;
        from = picture[0] + 1;
        if (Pictures.get() != null) for (Map.Entry<VisionProcessor, Boolean> each : processors.entrySet()) if (each.getValue() && each.getKey() instanceof AprilTagProcessor) { picture = Pictures.get().withTags(picture, width, height); break; }
        for (Map.Entry<VisionProcessor, Boolean> each : processors.entrySet()) if (each.getValue()) readers.get(each.getKey()).see(picture);
        CameraMarks marks = new CameraMarks(width, height);
        for (Map.Entry<VisionProcessor, Boolean> each : processors.entrySet()) if (each.getValue()) readers.get(each.getKey()).draw(marks);
        if (Pictures.get() != null) Pictures.get().done(bridge, active.name, picture);
        shown = active;
        bridge.showPicture(active.name, (int) picture[0], marks.toString());
    }

    @Override public CameraState getCameraState() { look(); return state; }

    @Override public void setProcessorEnabled(VisionProcessor processor, boolean enabled) {
        look();
        if (!processors.containsKey(processor)) throw new IllegalArgumentException("Processor not attached to this helper!");
        processors.put(processor, enabled);
    }

    @Override public boolean getProcessorEnabled(VisionProcessor processor) {
        if (!processors.containsKey(processor)) throw new IllegalArgumentException("Processor not attached to this helper!");
        return processors.get(processor);
    }

    @Override public void stopStreaming() {
        look();
        if (state != CameraState.STREAMING && state != CameraState.STARTING_STREAM) {
            if (state == CameraState.STOPPING_STREAM || state == CameraState.CAMERA_DEVICE_READY || state == CameraState.CLOSING_CAMERA_DEVICE) return;
            throw new RuntimeException(String.format("Illegal CameraState %s when calling stopStreaming()", state));
        }
        change(CameraState.STOPPING_STREAM, STOPPING);
    }

    @Override public void resumeStreaming() {
        look();
        if (state != CameraState.CAMERA_DEVICE_READY && state != CameraState.STOPPING_STREAM) {
            if (state == CameraState.STREAMING || state == CameraState.STARTING_STREAM) return;
            throw new RuntimeException(String.format("Illegal CameraState %s when calling resumeStreaming()", state));
        }
        change(CameraState.STARTING_STREAM, STARTING);
    }

    @Override public void stopLiveView() {}
    @Override public void resumeLiveView() {}
    @Override public float getFps() { return getCameraState() == CameraState.STREAMING ? FPS : 0; }
    @Override public void saveNextFrameRaw(String filename) { throw new NotInSimulatorException("Saving a camera's picture"); }

    @Override public <T extends CameraControl> T getCameraControl(Class<T> controlType) {
        if (getCameraState() != CameraState.STREAMING) throw new IllegalStateException("You cannot use camera controls until the camera is streaming");
        SimCameraControls all = controls.get(active);
        if (!controlType.isInstance(all)) throw new NotInSimulatorException(controlType.getSimpleName());
        return controlType.cast(all);
    }

    @Override public void setActiveCamera(WebcamName webcamName) {
        if (!switchable) throw new UnsupportedOperationException("setActiveCamera is only supported for switchable webcams");
        look();
        for (SimWebcam camera : cameras) if (camera.equals(webcamName)) {
            active = camera;
            from = bridge.getTimeMillis();
            return;
        }
        throw new IllegalArgumentException("This webcam isn't one of the switchable camera's webcams");
    }

    @Override public WebcamName getActiveCamera() {
        if (!switchable) throw new UnsupportedOperationException("getActiveCamera is only supported for switchable webcams");
        return active;
    }

    @Override public void close() {
        look();
        if (state == CameraState.CLOSING_CAMERA_DEVICE || state == CameraState.CAMERA_DEVICE_CLOSED) return;
        change(CameraState.CLOSING_CAMERA_DEVICE, CLOSING);
        VIEWS.get(bridge).removeAll(Collections.singleton(view));
    }
}
