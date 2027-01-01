package ftcsim;

import org.opencv.core.Rect;

/** A part of a simulated camera's picture. Things in it are flat shapes of one color each, on a dark floor. */
public final class ColorPicture {
    /** The floor. */
    public static final int GROUND = 0xFF08090A;

    private final int[] colors;
    /** Which color each pixel has, row by row. */
    private final byte[] pixels;

    /** The state is laid out as RobotBridge.readCamera describes. The size is what the program asked the camera for. */
    public ColorPicture(double[] state, int width, int height, Rect part) {
        int count = 1;
        for (int at = RobotBridge.CAMERA_SHAPES; at < state.length && state[at] != RobotBridge.CAMERA_SCENE; at += 2 + 2 * (int) state[at + 1]) count++;
        colors = new int[count];
        colors[0] = GROUND;
        pixels = new byte[part.width * part.height];
        double wide = (double) width / RobotBridge.CAMERA_WIDTH, high = (double) height / RobotBridge.CAMERA_HEIGHT;
        int shape = 1;
        for (int at = RobotBridge.CAMERA_SHAPES; at < state.length && state[at] != RobotBridge.CAMERA_SCENE; at += 2 + 2 * (int) state[at + 1]) {
            colors[shape] = (int) state[at] | 0xFF000000;
            fill((byte) shape++, state, at + 2, (int) state[at + 1], part, wide, high);
        }
    }

    /** Colors every pixel whose middle is in the shape. */
    private void fill(byte color, double[] state, int from, int points, Rect part, double wide, double high) {
        double top = Double.MAX_VALUE, bottom = -Double.MAX_VALUE;
        for (int i = 0; i < points; i++) { double y = state[from + 2 * i + 1] * high; top = Math.min(top, y); bottom = Math.max(bottom, y); }
        int first = (int) Math.max(0, Math.ceil(top - part.y - 0.5)), last = (int) Math.min(part.height - 1, Math.floor(bottom - part.y - 0.5));
        for (int row = first; row <= last; row++) {
            double y = row + part.y + 0.5, left = Double.MAX_VALUE, right = -Double.MAX_VALUE;
            for (int i = 0; i < points; i++) {
                int a = from + 2 * i, b = from + 2 * ((i + 1) % points);
                double ax = state[a] * wide, ay = state[a + 1] * high, bx = state[b] * wide, by = state[b + 1] * high;
                if (ay <= y == by <= y) continue;
                double x = ax + (bx - ax) * (y - ay) / (by - ay);
                left = Math.min(left, x);
                right = Math.max(right, x);
            }
            int start = (int) Math.max(0, Math.ceil(left - part.x - 0.5)), end = (int) Math.min(part.width - 1, Math.floor(right - part.x - 0.5));
            for (int column = start; column <= end; column++) pixels[row * part.width + column] = color;
        }
    }

    /** The floor's color, and then each shape's. */
    public int[] colors() { return colors; }

    /** How many pixels show each of the colors. */
    public int[] sizes() {
        int[] sizes = new int[colors.length];
        for (byte pixel : pixels) sizes[pixel]++;
        return sizes;
    }

    /** The pixels that show one of these colors, row by row. */
    public boolean[] where(boolean[] wanted) {
        boolean[] match = new boolean[pixels.length];
        for (int i = 0; i < match.length; i++) match[i] = wanted[pixels[i]];
        return match;
    }
}
