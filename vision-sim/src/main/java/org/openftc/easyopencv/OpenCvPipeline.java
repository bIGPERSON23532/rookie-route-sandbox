package org.openftc.easyopencv;

import org.opencv.core.Mat;

/** Extend this to work on each picture of a camera with OpenCV. */
public abstract class OpenCvPipeline {
    private boolean first = true;
    private Object context;

    /** Gets the picture as RGBA, and gives back what the screen shows. */
    public abstract Mat processFrame(Mat input);
    public void onViewportTapped() {}
    /** Runs once, with the first picture. */
    public void init(Mat mat) {}

    public Object getUserContextForDrawHook() { return context; }
    public void requestViewportDrawHook(Object userContext) { context = userContext; }

    Mat processFrameInternal(Mat input) {
        if (first) { init(input); first = false; }
        return processFrame(input);
    }
}
