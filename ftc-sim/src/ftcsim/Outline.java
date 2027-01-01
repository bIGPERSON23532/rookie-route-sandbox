package ftcsim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.RotatedRect;
import org.opencv.core.Size;

/** Finds the outlines of blobs of pixels and measures them. The results are the ones OpenCV gives. */
public final class Outline {
    /** The eight pixels around one, clockwise from the right. */
    private static final int[] X = {1, 1, 0, -1, -1, -1, 0, 1}, Y = {0, 1, 1, 1, 0, -1, -1, -1};

    private Outline() {}

    /** The line around each blob, through the middles of its outer pixels. The pixels are a part of the picture. */
    public static List<Point[]> find(boolean[] pixels, Rect part, boolean holesToo) {
        int wide = part.width, high = part.height;
        int[] blob = new int[pixels.length], waiting = new int[pixels.length];
        List<Point[]> found = new ArrayList<Point[]>();
        int number = 0;
        for (int start = 0; start < pixels.length; start++) {
            if (blob[start] != 0 || !pixels[start] && !holesToo) continue;
            // Everything that touches it. Corners touch in a blob, but not in a hole.
            boolean inside = pixels[start], open = false;
            int count = 0, step = inside ? 1 : 2;
            blob[start] = ++number;
            waiting[count++] = start;
            while (count > 0) {
                int at = waiting[--count], x = at % wide, y = at / wide;
                open |= x == 0 || y == 0 || x == wide - 1 || y == high - 1;
                for (int way = 0; way < 8; way += step) {
                    int nx = x + X[way], ny = y + Y[way], next = ny * wide + nx;
                    if (nx < 0 || ny < 0 || nx >= wide || ny >= high || blob[next] != 0 || pixels[next] != inside) continue;
                    blob[next] = number;
                    waiting[count++] = next;
                }
            }
            if (inside || !open) found.add(trace(blob, number, start, part));
        }
        return found;
    }

    /** Follows the edge from the first pixel, and keeps the points where it bends. */
    private static Point[] trace(int[] blob, int number, int start, Rect part) {
        List<Point> points = new ArrayList<Point>();
        int x = start % part.width, y = start / part.width, from = 0, first = -1, last = -1;
        int startX = x, startY = y;
        while (true) {
            int way = -1;
            for (int i = 0; i < 8 && way < 0; i++) {
                int next = (from + i) % 8, nx = x + X[next], ny = y + Y[next];
                if (nx >= 0 && ny >= 0 && nx < part.width && ny < part.height && blob[ny * part.width + nx] == number) way = next;
            }
            if (way < 0) return new Point[] {new Point(x + part.x, y + part.y)}; // only one pixel
            if (x == startX && y == startY && way == first) break;
            if (first < 0) first = way;
            if (way != last) points.add(new Point(x + part.x, y + part.y));
            last = way;
            x += X[way];
            y += Y[way];
            from = (way + 5) % 8;
        }
        if (points.size() > 1 && last == first) points.remove(0); // the line runs straight through the start
        Collections.reverse(points); // OpenCV goes the other way round
        return points.toArray(new Point[0]);
    }

    /** Makes blobs bigger or smaller with a square of this many pixels. The edge of the picture doesn't eat into them. */
    public static boolean[] spread(boolean[] pixels, int wide, int size, boolean grow) { return along(along(pixels, wide, size, grow, true), wide, size, grow, false); }

    private static boolean[] along(boolean[] pixels, int wide, int size, boolean grow, boolean rows) {
        boolean[] result = new boolean[pixels.length];
        int high = wide == 0 ? 0 : pixels.length / wide, lines = rows ? high : wide, length = rows ? wide : high, next = rows ? 1 : wide, before = size / 2, after = size - 1 - before;
        for (int line = 0; line < lines; line++) {
            int start = rows ? line * wide : line, hits = 0; // pixels in reach that decide
            for (int i = 0; i < Math.min(after, length); i++) if (pixels[start + i * next] == grow) hits++;
            for (int i = 0; i < length; i++) {
                if (i + after < length && pixels[start + (i + after) * next] == grow) hits++;
                if (i - before - 1 >= 0 && pixels[start + (i - before - 1) * next] == grow) hits--;
                result[start + i * next] = hits > 0 == grow;
            }
        }
        return result;
    }

    public static double area(Point[] points) {
        double twice = 0;
        for (int i = 0; i < points.length; i++) { Point a = points[i], b = points[(i + 1) % points.length]; twice += a.x * b.y - b.x * a.y; }
        return Math.abs(twice) / 2;
    }

    public static double length(Point[] points) {
        double all = 0;
        for (int i = 0; i < points.length; i++) { Point a = points[i], b = points[(i + 1) % points.length]; all += Math.hypot(b.x - a.x, b.y - a.y); }
        return all;
    }

    /** The smallest shape without dents that fits around all points. */
    public static Point[] around(Point[] points) {
        Point[] sorted = points.clone();
        Arrays.sort(sorted, new Comparator<Point>() {
            @Override public int compare(Point a, Point b) { return a.x != b.x ? Double.compare(a.x, b.x) : Double.compare(a.y, b.y); }
        });
        int n = sorted.length, count = 0;
        if (n < 3) return sorted;
        Point[] hull = new Point[2 * n];
        for (int i = 0; i < n; i++) {
            while (count > 1 && !bends(hull[count - 2], hull[count - 1], sorted[i])) count--;
            hull[count++] = sorted[i];
        }
        for (int i = n - 2, least = count + 1; i >= 0; i--) {
            while (count >= least && !bends(hull[count - 2], hull[count - 1], sorted[i])) count--;
            hull[count++] = sorted[i];
        }
        return Arrays.copyOf(hull, Math.max(1, count - 1)); // the last is the first again
    }

    private static boolean bends(Point a, Point b, Point c) { return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x) > 0; }

    /** The smallest box around the points. One of its sides always lies along a side of the shape around them. Its angle is above 0, up to 90. */
    public static RotatedRect box(Point[] points) {
        Point[] hull = around(points);
        RotatedRect best = null;
        for (int i = 0; i < hull.length; i++) {
            Point a = hull[i], b = hull[(i + 1) % hull.length];
            double angle = a.equals(b) ? 90 : Math.toDegrees(Math.atan2(b.y - a.y, b.x - a.x));
            while (angle <= 0) angle += 90;
            while (angle > 90) angle -= 90;
            double c = angle == 90 ? 0 : Math.cos(Math.toRadians(angle)), s = angle == 90 ? 1 : Math.sin(Math.toRadians(angle));
            double left = Double.MAX_VALUE, right = -Double.MAX_VALUE, top = Double.MAX_VALUE, bottom = -Double.MAX_VALUE;
            for (Point p : hull) {
                double along = p.x * c + p.y * s, across = p.y * c - p.x * s;
                left = Math.min(left, along);
                right = Math.max(right, along);
                top = Math.min(top, across);
                bottom = Math.max(bottom, across);
            }
            double x = (left + right) / 2, y = (top + bottom) / 2;
            if (best == null || (right - left) * (bottom - top) < best.size.area() - 1e-9) best = new RotatedRect(new Point(x * c - y * s, x * s + y * c), new Size(right - left, bottom - top), angle);
        }
        return best;
    }

    /** The smallest circle around the points: x, y and radius. */
    public static double[] circle(Point[] points) {
        Point[] hull = around(points);
        double[] circle = {hull[0].x, hull[0].y, 0};
        for (int i = 1; i < hull.length; i++) {
            if (isIn(hull[i], circle)) continue;
            circle = new double[] {hull[i].x, hull[i].y, 0};
            for (int j = 0; j < i; j++) {
                if (isIn(hull[j], circle)) continue;
                circle = through(hull[i], hull[j]);
                for (int k = 0; k < j; k++) if (!isIn(hull[k], circle)) circle = through(hull[i], hull[j], hull[k]);
            }
        }
        return circle;
    }

    private static boolean isIn(Point p, double[] circle) { return Math.hypot(p.x - circle[0], p.y - circle[1]) <= circle[2] + 1e-7; }
    private static double[] through(Point a, Point b) { return new double[] {(a.x + b.x) / 2, (a.y + b.y) / 2, Math.hypot(a.x - b.x, a.y - b.y) / 2}; }
    private static double[] through(Point a, Point b, Point c) {
        double bx = b.x - a.x, by = b.y - a.y, cx = c.x - a.x, cy = c.y - a.y, twice = 2 * (bx * cy - by * cx);
        double x = (cy * (bx * bx + by * by) - by * (cx * cx + cy * cy)) / twice, y = (bx * (cx * cx + cy * cy) - cx * (bx * bx + by * by)) / twice;
        return new double[] {a.x + x, a.y + y, Math.hypot(x, y)};
    }
}
