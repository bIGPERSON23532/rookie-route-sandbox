package org.opencv.core;

/** A box in a picture that can be tilted. The angle is in degrees, and turns the side that size.width measures from right to down. */
public class RotatedRect {
    public Point center;
    public Size size;
    public double angle;

    public RotatedRect() { this(new Point(), new Size(), 0); }
    public RotatedRect(Point c, Size s, double a) { center = c.clone(); size = s.clone(); angle = a; }
    public RotatedRect(double[] vals) { this(); set(vals); }

    public void set(double[] vals) {
        center = new Point(at(vals, 0), at(vals, 1));
        size = new Size(at(vals, 2), at(vals, 3));
        angle = at(vals, 4);
    }
    private static double at(double[] vals, int i) { return vals != null && vals.length > i ? vals[i] : 0; }

    /** Fills in the four corners. */
    public void points(Point[] pt) {
        double b = Math.cos(Math.toRadians(angle)) * 0.5, a = Math.sin(Math.toRadians(angle)) * 0.5;
        pt[0] = new Point(center.x - a * size.height - b * size.width, center.y + b * size.height - a * size.width);
        pt[1] = new Point(center.x + a * size.height - b * size.width, center.y - b * size.height - a * size.width);
        pt[2] = new Point(2 * center.x - pt[0].x, 2 * center.y - pt[0].y);
        pt[3] = new Point(2 * center.x - pt[1].x, 2 * center.y - pt[1].y);
    }

    /** The straight box around it. */
    public Rect boundingRect() {
        Point[] pt = new Point[4];
        points(pt);
        int left = (int) Math.floor(Math.min(Math.min(pt[0].x, pt[1].x), Math.min(pt[2].x, pt[3].x))), top = (int) Math.floor(Math.min(Math.min(pt[0].y, pt[1].y), Math.min(pt[2].y, pt[3].y)));
        int right = (int) Math.ceil(Math.max(Math.max(pt[0].x, pt[1].x), Math.max(pt[2].x, pt[3].x))), bottom = (int) Math.ceil(Math.max(Math.max(pt[0].y, pt[1].y), Math.max(pt[2].y, pt[3].y)));
        return new Rect(left, top, right - left + 1, bottom - top + 1);
    }

    @Override public RotatedRect clone() { return new RotatedRect(center, size, angle); }
    @Override public boolean equals(Object other) { return other instanceof RotatedRect && center.equals(((RotatedRect) other).center) && size.equals(((RotatedRect) other).size) && angle == ((RotatedRect) other).angle; }
    @Override public int hashCode() { return 31 * (31 * center.hashCode() + size.hashCode()) + Double.valueOf(angle).hashCode(); }
    @Override public String toString() { return "{ " + center + " " + size + " * " + angle + " }"; }
}
