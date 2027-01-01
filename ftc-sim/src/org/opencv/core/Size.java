package org.opencv.core;

/** How wide and high something is, in pixels. */
public class Size {
    public double width;
    public double height;

    public Size(double width, double height) { this.width = width; this.height = height; }
    public Size() { this(0, 0); }
    public Size(Point p) { this(p.x, p.y); }
    public Size(double[] vals) { set(vals); }

    public void set(double[] vals) { width = vals != null && vals.length > 0 ? vals[0] : 0; height = vals != null && vals.length > 1 ? vals[1] : 0; }
    public double area() { return width * height; }
    public boolean empty() { return width <= 0 || height <= 0; }
    @Override public Size clone() { return new Size(width, height); }

    @Override public boolean equals(Object other) { return other instanceof Size && ((Size) other).width == width && ((Size) other).height == height; }
    @Override public int hashCode() { return 31 * Double.valueOf(height).hashCode() + Double.valueOf(width).hashCode(); }
    @Override public String toString() { return (int) width + "x" + (int) height; }
}
