package org.firstinspires.ftc.vision.opencv;

import android.graphics.Color;
import org.opencv.core.Scalar;

/** The colors that count as a match: everything between two colors. */
public class ColorRange {
    public static final ColorRange BLUE = new ColorRange(ColorSpace.YCrCb, new Scalar(16, 0, 155), new Scalar(255, 127, 255));
    public static final ColorRange RED = new ColorRange(ColorSpace.YCrCb, new Scalar(32, 176, 0), new Scalar(255, 255, 132));
    public static final ColorRange YELLOW = new ColorRange(ColorSpace.YCrCb, new Scalar(32, 128, 0), new Scalar(255, 170, 120));
    public static final ColorRange GREEN = new ColorRange(ColorSpace.YCrCb, new Scalar(32, 0, 0), new Scalar(255, 120, 133));
    public static final ColorRange ARTIFACT_GREEN = new ColorRange(ColorSpace.YCrCb, new Scalar(32, 50, 118), new Scalar(255, 105, 145));
    public static final ColorRange ARTIFACT_PURPLE = new ColorRange(ColorSpace.YCrCb, new Scalar(32, 135, 135), new Scalar(255, 155, 169));

    protected final ColorSpace colorSpace;
    protected final Scalar min;
    protected final Scalar max;

    public ColorRange(ColorSpace colorSpace, Scalar min, Scalar max) { this.colorSpace = colorSpace; this.min = min; this.max = max; }

    boolean contains(int color) {
        int[] parts = colorSpace == ColorSpace.YCrCb ? yCrCb(color) : colorSpace == ColorSpace.HSV ? hsv(color) : new int[] {Color.red(color), Color.green(color), Color.blue(color)};
        for (int i = 0; i < 3; i++) if (parts[i] < min.val[i] || parts[i] > max.val[i]) return false;
        return true;
    }

    /** What the picture says next to what was found, or "" for a range of your own. */
    String label() {
        return this == BLUE ? "blue" : this == RED ? "red" : this == YELLOW ? "yellow" : this == GREEN || this == ARTIFACT_GREEN ? "green" : this == ARTIFACT_PURPLE ? "purple" : "";
    }

    static int[] yCrCb(int color) {
        double r = Color.red(color), g = Color.green(color), b = Color.blue(color), y = 0.299 * r + 0.587 * g + 0.114 * b;
        return new int[] {part(y), part((r - y) * 0.713 + 128), part((b - y) * 0.564 + 128)};
    }

    static int fromYCrCb(int[] parts) {
        double y = parts[0], cr = parts[1] - 128, cb = parts[2] - 128;
        return Color.rgb(part(y + 1.403 * cr), part(y - 0.714 * cr - 0.344 * cb), part(y + 1.773 * cb));
    }

    static int[] hsv(int color) {
        float[] parts = new float[3];
        Color.colorToHSV(color, parts);
        return new int[] {(int) (parts[0] / 2), (int) (parts[1] * 255), (int) (parts[2] * 255)};
    }

    private static int part(double value) { return (int) Math.max(0, Math.min(255, Math.round(value))); }
}
