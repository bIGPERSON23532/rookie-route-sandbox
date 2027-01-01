package android.graphics;

import ftcsim.CameraMarks;
import java.util.ArrayDeque;
import java.util.Deque;
import org.opencv.core.Point;

/** What onDrawFrame draws on: lines over the camera's picture. Shapes are drawn as outlines. */
public class Canvas {
    private final CameraMarks marks;
    private final int width, height;
    /** x and y of a place: a x + b y + c, d x + e y + f. */
    private double[] turn = {1, 0, 0, 0, 1, 0};
    private final Deque<double[]> saved = new ArrayDeque<double[]>();

    /** Only for the simulator. */
    public Canvas(CameraMarks marks, int width, int height) { this.marks = marks; this.width = width; this.height = height; }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    private Point at(double x, double y) { return new Point(turn[0] * x + turn[1] * y + turn[2], turn[3] * x + turn[4] * y + turn[5]); }
    private void then(double a, double b, double c, double d, double e, double f) {
        double[] t = turn;
        turn = new double[] {t[0] * a + t[1] * d, t[0] * b + t[1] * e, t[0] * c + t[1] * f + t[2], t[3] * a + t[4] * d, t[3] * b + t[4] * e, t[3] * c + t[4] * f + t[5]};
    }

    public int save() { saved.push(turn); return saved.size(); }
    public void restore() { if (saved.isEmpty()) throw new IllegalStateException("Underflow in restore - more restores than saves"); turn = saved.pop(); }
    public void translate(float dx, float dy) { then(1, 0, dx, 0, 1, dy); }
    public void scale(float sx, float sy) { then(sx, 0, 0, 0, sy, 0); }
    public void rotate(float degrees) { double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees)); then(c, -s, 0, s, c, 0); }
    public void rotate(float degrees, float px, float py) { translate(px, py); rotate(degrees); translate(-px, -py); }

    public void drawLine(float startX, float startY, float stopX, float stopY, Paint paint) { marks.add(paint.getColor(), new Point[] {at(startX, startY), at(stopX, stopY)}, ""); }
    public void drawLines(float[] points, Paint paint) { for (int i = 0; i + 3 < points.length; i += 4) drawLine(points[i], points[i + 1], points[i + 2], points[i + 3], paint); }
    public void drawRect(float left, float top, float right, float bottom, Paint paint) { marks.add(paint.getColor(), new Point[] {at(left, top), at(right, top), at(right, bottom), at(left, bottom)}, ""); }
    public void drawRect(Rect r, Paint paint) { drawRect(r.left, r.top, r.right, r.bottom, paint); }
    public void drawRect(RectF r, Paint paint) { drawRect(r.left, r.top, r.right, r.bottom, paint); }
    public void drawCircle(float cx, float cy, float radius, Paint paint) { drawOval(cx - radius, cy - radius, cx + radius, cy + radius, paint); }
    public void drawOval(RectF r, Paint paint) { drawOval(r.left, r.top, r.right, r.bottom, paint); }
    public void drawOval(float left, float top, float right, float bottom, Paint paint) {
        Point[] around = new Point[24];
        for (int i = 0; i < around.length; i++) around[i] = at((left + right) / 2 + (right - left) / 2 * Math.cos(2 * Math.PI * i / around.length), (top + bottom) / 2 + (bottom - top) / 2 * Math.sin(2 * Math.PI * i / around.length));
        marks.add(paint.getColor(), around, "");
    }
    public void drawPoint(float x, float y, Paint paint) { drawCircle(x, y, Math.max(1, paint.getStrokeWidth() / 2), paint); }
    public void drawText(String text, float x, float y, Paint paint) {
        float back = paint.getTextAlign() == Paint.Align.LEFT ? 0 : paint.measureText(text) / (paint.getTextAlign() == Paint.Align.CENTER ? 2 : 1);
        marks.add(paint.getColor(), new Point[] {at(x - back, y)}, text.replace('\t', ' ').replace('\n', ' '));
    }
    public void drawColor(int color) {}
}
