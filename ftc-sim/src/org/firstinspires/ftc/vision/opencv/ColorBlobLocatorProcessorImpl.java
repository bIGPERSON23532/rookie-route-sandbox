package org.firstinspires.ftc.vision.opencv;

import com.qualcomm.robotcore.util.SortOrder;
import ftcsim.CameraMarks;
import ftcsim.CameraReader;
import ftcsim.ColorPicture;
import ftcsim.Outline;
import java.util.ArrayList;
import java.util.List;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.RotatedRect;

/** Finds blobs in the flat shapes a simulated camera sees, and measures them the way OpenCV does. */
final class ColorBlobLocatorProcessorImpl extends ColorBlobLocatorProcessor implements CameraReader {
    private static final class BlobImpl extends Blob {
        private final Point[] points;
        private RotatedRect box;
        private Circle circle;

        BlobImpl(Point[] points) { this.points = points; }

        @Override public Point[] getContourPoints() { return points; }
        @Override public int getContourArea() { return Math.max(1, (int) Outline.area(points)); }
        @Override public double getDensity() { return getContourArea() / Math.max(1, Outline.area(Outline.around(points))); }
        @Override public double getAspectRatio() {
            double a = getBoxFit().size.width, b = box.size.height;
            return Math.max(1, Math.max(a, b)) / Math.max(1, Math.min(a, b));
        }
        @Override public RotatedRect getBoxFit() { if (box == null) box = Outline.box(points); return box; }
        @Override public double getArcLength() { return Outline.length(points); }
        @Override public double getCircularity() { return 4 * Math.PI * (getContourArea() / Math.pow(getArcLength(), 2)); }
        @Override public Circle getCircle() {
            if (circle == null) { double[] found = Outline.circle(points); circle = new Circle((float) found[0], (float) found[1], (float) found[2]); }
            return circle;
        }
    }

    private final Builder settings;
    private final List<BlobFilter> filters = new ArrayList<BlobFilter>();
    private BlobSort sort;
    private Runnable newest;
    private Rect roi;
    private int width, height;
    private List<Blob> blobs = new ArrayList<Blob>();
    /** The same blobs, for drawing. The program may take some out of its own list. */
    private List<Blob> drawn = new ArrayList<Blob>();

    ColorBlobLocatorProcessorImpl(Builder from) {
        settings = new Builder(); // a copy, because the builder can be used again
        settings.colorRange = from.colorRange;
        settings.contourMode = from.contourMode;
        settings.imageRegion = from.imageRegion;
        settings.morphOperationType = from.morphOperationType;
        settings.erodeSize = from.erodeSize;
        settings.dilateSize = from.dilateSize;
        settings.drawContours = from.drawContours;
        settings.boundingBoxColor = from.boundingBoxColor;
        settings.circleFitColor = from.circleFitColor;
        settings.roiColor = from.roiColor;
        settings.contourColor = from.contourColor;
    }

    @Override public void attach(Runnable newest, int width, int height) {
        this.newest = newest;
        this.width = width;
        this.height = height;
        roi = settings.imageRegion.asOpenCvRect(width, height);
    }

    @Override public synchronized void see(double[] picture) {
        ColorPicture part = new ColorPicture(picture, width, height, roi);
        int[] colors = part.colors();
        boolean[] wanted = new boolean[colors.length];
        for (int i = 0; i < wanted.length; i++) wanted[i] = settings.colorRange.contains(colors[i]);
        boolean[] match = part.where(wanted);
        if (settings.morphOperationType == MorphOperationType.OPENING) match = grow(shrink(match)); else match = shrink(grow(match));

        List<Blob> found = new ArrayList<Blob>();
        for (Point[] points : Outline.find(match, roi, settings.contourMode == ContourMode.ALL_FLATTENED_HIERARCHY)) found.add(new BlobImpl(points));
        for (BlobFilter filter : filters) Util.filterByCriteria(filter.criteria, filter.minValue, filter.maxValue, found);
        if (sort == null) Util.sortByArea(SortOrder.DESCENDING, found); else Util.sortByCriteria(sort.criteria, sort.sortOrder, found);
        blobs = found;
        drawn = new ArrayList<Blob>(found);
    }

    private boolean[] grow(boolean[] match) { return settings.dilateSize > 0 ? Outline.spread(match, roi.width, settings.dilateSize, true) : match; }
    private boolean[] shrink(boolean[] match) { return settings.erodeSize > 0 ? Outline.spread(match, roi.width, settings.erodeSize, false) : match; }

    @Override public synchronized void draw(CameraMarks marks) {
        String label = settings.colorRange.label();
        for (Blob blob : drawn) {
            if (settings.drawContours) marks.add(settings.contourColor, blob.getContourPoints(), "");
            Point[] corners = new Point[4];
            blob.getBoxFit().points(corners);
            boolean boxed = settings.boundingBoxColor != 0, big = blob.getContourArea() * 1000L > (long) width * height; // no labels on specks
            if (boxed) marks.add(settings.boundingBoxColor, corners, big ? label : "");
            if (settings.circleFitColor != 0) marks.circle(settings.circleFitColor, blob.getCircle().getX(), blob.getCircle().getY(), blob.getCircle().getRadius(), big && !boxed ? label : "");
        }
        marks.box(settings.roiColor, roi, "");
    }

    @Override public synchronized void addFilter(BlobFilter filter) { filters.add(filter); }
    @Override public synchronized void removeFilter(BlobFilter filter) { filters.remove(filter); }
    @Override public synchronized void removeAllFilters() { filters.clear(); }
    @Override public synchronized void setSort(BlobSort sort) { this.sort = sort; }
    @Override public List<Blob> getBlobs() {
        if (newest != null) newest.run();
        return blobs;
    }
}
