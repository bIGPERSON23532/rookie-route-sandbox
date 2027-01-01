package com.acmerobotics.dashboard.canvas;

/** Drawings on the field, in inches from its middle: x points away from the audience and y to the left, as in FTC Dashboard. */
public class Canvas {
    private final StringBuilder operations = new StringBuilder();

    public Canvas() {}

    public Canvas strokeCircle(double x, double y, double radius) { return add("strokeCircle", x, y, radius); }
    public Canvas fillCircle(double x, double y, double radius) { return add("fillCircle", x, y, radius); }
    public Canvas strokeLine(double x1, double y1, double x2, double y2) { return add("strokeLine", x1, y1, x2, y2); }
    public Canvas strokeRect(double x, double y, double width, double height) { return add("strokeRect", x, y, width, height); }
    public Canvas fillRect(double x, double y, double width, double height) { return add("fillRect", x, y, width, height); }
    public Canvas setFill(String color) { return add("setFill", color); }
    public Canvas setStroke(String color) { return add("setStroke", color); }
    public Canvas setStrokeWidth(int width) { return add("setStrokeWidth", width); }
    public Canvas setAlpha(double alpha) { return add("setAlpha", alpha); }
    public Canvas setRotation(double radians) { return add("setRotation", radians); }
    public Canvas setTranslation(double x, double y) { return add("setTranslation", x, y); }
    public Canvas setScale(double scaleX, double scaleY) { return add("setScale", scaleX, scaleY); }
    public Canvas strokePolygon(double[] xPoints, double[] yPoints) { return add("strokePolygon", mixed(xPoints, yPoints)); }
    public Canvas fillPolygon(double[] xPoints, double[] yPoints) { return add("fillPolygon", mixed(xPoints, yPoints)); }
    public Canvas strokePolyline(double[] xPoints, double[] yPoints) { return add("strokePolyline", mixed(xPoints, yPoints)); }

    public void clear() { operations.setLength(0); }

    /** One on each line: what to draw, then numbers or a color. */
    public String operations() { return operations.toString(); }

    private static Object[] mixed(double[] x, double[] y) {
        if (x.length != y.length) throw new IllegalArgumentException("xPoints and yPoints must have the same length");
        Object[] all = new Object[x.length * 2];
        for (int i = 0; i < x.length; i++) { all[i * 2] = x[i]; all[i * 2 + 1] = y[i]; }
        return all;
    }

    private Canvas add(String name, Object... values) {
        operations.append(name);
        for (Object each : values) operations.append(' ').append(each);
        operations.append('\n');
        return this;
    }
}
