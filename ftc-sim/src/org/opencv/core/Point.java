package org.opencv.core;

/** A place in a picture, in pixels from the top left corner. */
public class Point {
    public double x;
    public double y;

    public Point() { this(0, 0); }
    public Point(double x, double y) { this.x = x; this.y = y; }

    @Override public Point clone() { return new Point(x, y); }
    public double dot(Point p) { return x * p.x + y * p.y; }

    @Override public boolean equals(Object other) { return other instanceof Point && ((Point) other).x == x && ((Point) other).y == y; }
    @Override public int hashCode() { return 31 * Double.valueOf(x).hashCode() + Double.valueOf(y).hashCode(); }
    @Override public String toString() { return "{" + x + ", " + y + "}"; }
}
