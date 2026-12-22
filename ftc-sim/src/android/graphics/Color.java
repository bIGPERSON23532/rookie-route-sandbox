package android.graphics;

/** The part of Android's Color class that color sensor code uses. */
public class Color {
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
}
