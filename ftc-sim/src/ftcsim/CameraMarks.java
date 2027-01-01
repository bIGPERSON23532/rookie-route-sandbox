package ftcsim;

import org.opencv.core.Point;
import org.opencv.core.Rect;

/**
 * What processors draw over a camera's picture, as text for RobotBridge.showPicture: a line for each closed shape, with
 * its color (six hexadecimal digits), a space, a label (or nothing) and a tab before each corner. Corners are x,y in a
 * picture of RobotBridge.CAMERA_WIDTH by CAMERA_HEIGHT.
 */
public final class CameraMarks {
    private static final int CIRCLE = 24, MOST_CORNERS = 100;

    private final StringBuilder text = new StringBuilder();
    private final double wide, high;

    /** The size is what the program asked the camera for. */
    public CameraMarks(int width, int height) { wide = (double) RobotBridge.CAMERA_WIDTH / width; high = (double) RobotBridge.CAMERA_HEIGHT / height; }

    public void add(int color, Point[] corners, String label) {
        text.append(String.format("%06x", color & 0xFFFFFF)).append(' ').append(label);
        int step = 1 + corners.length / MOST_CORNERS;
        for (int i = 0; i < corners.length; i += step) text.append('\t').append(Math.round(corners[i].x * wide)).append(',').append(Math.round(corners[i].y * high));
        text.append('\n');
    }

    public void box(int color, Rect box, String label) {
        add(color, new Point[] {new Point(box.x, box.y), new Point(box.x + box.width, box.y), new Point(box.x + box.width, box.y + box.height), new Point(box.x, box.y + box.height)}, label);
    }

    public void circle(int color, double x, double y, double radius, String label) {
        Point[] around = new Point[CIRCLE];
        for (int i = 0; i < CIRCLE; i++) around[i] = new Point(x + radius * Math.cos(2 * Math.PI * i / CIRCLE), y + radius * Math.sin(2 * Math.PI * i / CIRCLE));
        add(color, around, label);
    }

    @Override public String toString() { return text.toString(); }
}
