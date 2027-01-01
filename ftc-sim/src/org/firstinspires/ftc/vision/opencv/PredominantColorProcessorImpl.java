package org.firstinspires.ftc.vision.opencv;

import android.graphics.Color;
import ftcsim.CameraMarks;
import ftcsim.CameraReader;
import ftcsim.ColorPicture;
import org.opencv.core.Point;
import org.opencv.core.Rect;

/** Works out the main color of a part of a simulated camera's picture, with the SDK's own rules for the closest swatch. */
final class PredominantColorProcessorImpl extends PredominantColorProcessor implements CameraReader {
    /** Colors that differ less than this count as one. */
    private static final int ALIKE = 6;

    private final ImageRegion region;
    private final Swatch[] swatches;
    private Runnable newest;
    private Rect roi;
    private int width, height;
    private Result result = new Result();

    PredominantColorProcessorImpl(ImageRegion region, Swatch[] swatches) { this.region = region; this.swatches = swatches; }

    @Override public void attach(Runnable newest, int width, int height) {
        this.newest = newest;
        this.width = width;
        this.height = height;
        roi = region.asOpenCvRect(width, height);
    }

    @Override public void see(double[] picture) {
        ColorPicture part = new ColorPicture(picture, width, height, roi);
        int[] colors = part.colors(), sizes = part.sizes();
        double light = 0;
        int most = 0, best = -1;
        for (int i = 0; i < colors.length; i++) {
            if (sizes[i] == 0) continue;
            int[] own = ColorRange.yCrCb(colors[i]);
            light += (double) own[0] * sizes[i] / (roi.width * roi.height);
            int alike = 0;
            for (int j = 0; j < colors.length; j++) {
                int[] other = ColorRange.yCrCb(colors[j]);
                if (Math.abs(own[1] - other[1]) < ALIKE && Math.abs(own[2] - other[2]) < ALIKE) alike += sizes[j];
            }
            if (alike > most) { most = alike; best = i; }
        }
        if (best < 0) return;
        // As in the SDK, how light it is comes from the whole region, and only the color from the biggest part of it.
        int[] main = ColorRange.yCrCb(colors[best]), yCrCb = {(int) light, main[1], main[2]};
        int rgb = ColorRange.fromYCrCb(yCrCb);
        result = new Result(closest(rgb), rgb, new int[] {Color.red(rgb), Color.green(rgb), Color.blue(rgb)}, ColorRange.hsv(rgb), yCrCb);
    }

    private Swatch closest(int rgb) {
        float[] hsv = new float[3];
        Color.colorToHSV(rgb, hsv);
        if (hsv[1] < 0.15 && hsv[2] > 0.55 && has(Swatch.WHITE)) return Swatch.WHITE;
        if ((hsv[2] < 0.1 || hsv[1] < 0.2 && hsv[2] < 0.2) && has(Swatch.BLACK)) return Swatch.BLACK;
        Swatch closest = null;
        int nearest = 360;
        for (Swatch swatch : swatches) {
            if (swatch.hue < 0) continue;
            int away = Math.abs((int) hsv[0] - swatch.hue);
            if (away > 180) away = 360 - away;
            if (away < nearest) { nearest = away; closest = swatch; }
        }
        return closest;
    }

    private boolean has(Swatch wanted) {
        for (Swatch swatch : swatches) if (swatch == wanted) return true;
        return false;
    }

    @Override public void draw(CameraMarks marks) {
        String label = result.closestSwatch == null ? "" : result.closestSwatch.name().replace("ARTIFACT_", "").toLowerCase(java.util.Locale.ROOT);
        marks.box(result.rgb, roi, label);
        double x = roi.x + roi.width / 2.0, y = roi.y + roi.height / 2.0, half = Math.min(roi.width, roi.height) / 4.0;
        marks.add(0xFFFFFF, new Point[] {new Point(x - half, y), new Point(x + half, y)}, "");
        marks.add(0xFFFFFF, new Point[] {new Point(x, y - half), new Point(x, y + half)}, "");
    }

    @Override public Result getAnalysis() {
        if (newest != null) newest.run();
        return result;
    }
}
