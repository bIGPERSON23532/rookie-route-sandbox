package org.opencv.core;

/** A box in a picture, in whole pixels. */
public class Rect {
    public int x;
    public int y;
    public int width;
    public int height;

    public Rect(int x, int y, int width, int height) { this.x = x; this.y = y; this.width = width; this.height = height; }
    public Rect() { this(0, 0, 0, 0); }
    public Rect(Point p1, Point p2) {
        x = (int) Math.min(p1.x, p2.x);
        y = (int) Math.min(p1.y, p2.y);
        width = (int) Math.max(p1.x, p2.x) - x;
        height = (int) Math.max(p1.y, p2.y) - y;
    }
    public Rect(Point p, Size s) { this((int) p.x, (int) p.y, (int) s.width, (int) s.height); }
    public Rect(double[] vals) { set(vals); }

    public void set(double[] vals) {
        x = at(vals, 0);
        y = at(vals, 1);
        width = at(vals, 2);
        height = at(vals, 3);
    }
    private static int at(double[] vals, int i) { return vals != null && vals.length > i ? (int) vals[i] : 0; }

    public Point tl() { return new Point(x, y); }
    public Point br() { return new Point(x + width, y + height); }
    public Size size() { return new Size(width, height); }
    public double area() { return width * height; }
    public boolean empty() { return width <= 0 || height <= 0; }
    public boolean contains(Point p) { return x <= p.x && p.x < x + width && y <= p.y && p.y < y + height; }
    @Override public Rect clone() { return new Rect(x, y, width, height); }

    @Override public boolean equals(Object other) { return other instanceof Rect && ((Rect) other).x == x && ((Rect) other).y == y && ((Rect) other).width == width && ((Rect) other).height == height; }
    @Override public int hashCode() { return 31 * (31 * (31 * height + width) + x) + y; }
    @Override public String toString() { return "{" + x + ", " + y + ", " + width + "x" + height + "}"; }
}
