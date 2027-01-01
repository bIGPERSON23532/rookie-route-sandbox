package org.firstinspires.ftc.vision.opencv;

import java.util.HashMap;
import java.util.Map;
import org.firstinspires.ftc.vision.VisionProcessor;

/** Uses a part of the picture as a color sensor. */
public abstract class PredominantColorProcessor implements VisionProcessor {
    /** Colors to choose the closest from, with their hue from 0 to 360. */
    public enum Swatch {
        RED(0), ORANGE(30), YELLOW(46), GREEN(120), ARTIFACT_GREEN(168), CYAN(180), BLUE(240), ARTIFACT_PURPLE(260), PURPLE(270), MAGENTA(300), BLACK(-1), WHITE(-2);

        private static final Map<Integer, Swatch> BY_HUE = new HashMap<Integer, Swatch>();
        static { for (Swatch swatch : values()) BY_HUE.put(swatch.hue, swatch); }

        final int hue;
        Swatch(int hue) { this.hue = hue; }

        public static Swatch valueOf(int hue) { return BY_HUE.get(hue); }
    }

    public static class Result {
        public final Swatch closestSwatch;
        public final int rgb;
        public final int[] RGB;
        public final int[] HSV;
        public final int[] YCrCb;

        public Result() { this(Swatch.BLACK, 0); }
        public Result(Swatch closestSwatch, int rgb) { this(closestSwatch, rgb, new int[3], new int[3], new int[3]); }
        public Result(Swatch closestSwatch, int rgb, int[] RGB, int[] HSV, int[] YCrCb) {
            this.closestSwatch = closestSwatch;
            this.rgb = rgb;
            this.RGB = RGB;
            this.HSV = HSV;
            this.YCrCb = YCrCb;
        }
    }

    public static class Builder {
        ImageRegion roi;
        Swatch[] swatches;

        public Builder setRoi(ImageRegion roi) { this.roi = roi; return this; }
        public Builder setSwatches(Swatch... swatches) { this.swatches = swatches; return this; }

        public PredominantColorProcessor build() {
            if (roi == null) throw new IllegalArgumentException("You must call setRoi()!");
            if (swatches == null) throw new IllegalArgumentException("You must call setSwatches()!");
            return new PredominantColorProcessorImpl(roi, swatches);
        }
    }

    /** The color that fills the most of the region. Black until the camera has a picture. */
    public abstract Result getAnalysis();
}
