package android.graphics;

/** The part of Android's Color class that color sensor code uses. */
public class Color {
    public static final int BLACK = 0xFF000000, DKGRAY = 0xFF444444, GRAY = 0xFF888888, LTGRAY = 0xFFCCCCCC, WHITE = 0xFFFFFFFF;
    public static final int RED = 0xFFFF0000, GREEN = 0xFF00FF00, BLUE = 0xFF0000FF, YELLOW = 0xFFFFFF00, CYAN = 0xFF00FFFF, MAGENTA = 0xFFFF00FF;
    public static final int TRANSPARENT = 0;

    public static int alpha(int color) { return color >>> 24; }
    public static int red(int color) { return color >> 16 & 0xFF; }
    public static int green(int color) { return color >> 8 & 0xFF; }
    public static int blue(int color) { return color & 0xFF; }

    public static int rgb(int red, int green, int blue) { return argb(255, red, green, blue); }
    public static int argb(int alpha, int red, int green, int blue) { return alpha << 24 | red << 16 | green << 8 | blue; }

    /** Fills in hue (0 to 360), saturation and value (0 to 1). */
    public static void colorToHSV(int color, float[] hsv) { RGBToHSV(red(color), green(color), blue(color), hsv); }

    /** Fills in hue (0 to 360), saturation and value (0 to 1), from parts that go from 0 to 255. */
    public static void RGBToHSV(int red, int green, int blue, float[] hsv) {
        if (hsv.length < 3) throw new RuntimeException("3 components required for hsv");
        int most = Math.max(red, Math.max(green, blue)), range = most - Math.min(red, Math.min(green, blue));
        float hue = 0;
        if (range > 0) {
            if (most == red) hue = (float) (green - blue) / range;
            else if (most == green) hue = 2 + (float) (blue - red) / range;
            else hue = 4 + (float) (red - green) / range;
            hue *= 60;
            if (hue < 0) hue += 360;
        }
        hsv[0] = hue;
        hsv[1] = most == 0 ? 0 : (float) range / most;
        hsv[2] = most / 255f;
    }

    public static int HSVToColor(float[] hsv) { return HSVToColor(255, hsv); }

    /** The color with this hue (0 to 360), saturation and value (0 to 1). */
    public static int HSVToColor(int alpha, float[] hsv) {
        if (hsv.length < 3) throw new RuntimeException("3 components required for hsv");
        float hue = Math.max(0, Math.min(360, hsv[0])) % 360 / 60, saturation = Math.max(0, Math.min(1, hsv[1])), value = Math.max(0, Math.min(1, hsv[2]));
        int[] parts = new int[3];
        for (int i = 0; i < 3; i++) {
            float at = (new int[] {5, 3, 1}[i] + hue) % 6;
            parts[i] = Math.round(255 * (value - value * saturation * Math.max(0, Math.min(1, Math.min(at, 4 - at)))));
        }
        return argb(alpha, parts[0], parts[1], parts[2]);
    }
}
