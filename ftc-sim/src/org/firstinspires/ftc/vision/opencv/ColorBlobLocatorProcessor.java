package org.firstinspires.ftc.vision.opencv;

import android.graphics.Color;
import com.qualcomm.robotcore.util.SortOrder;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import org.firstinspires.ftc.vision.VisionProcessor;
import org.opencv.core.Point;
import org.opencv.core.RotatedRect;

/** Finds blobs of one color in what a camera sees. */
public abstract class ColorBlobLocatorProcessor implements VisionProcessor {
    /** What blobs can be filtered and sorted by. */
    public enum BlobCriteria {
        BY_CONTOUR_AREA { @Override double of(Blob blob) { return blob.getContourArea(); } },
        BY_DENSITY { @Override double of(Blob blob) { return blob.getDensity(); } },
        BY_ASPECT_RATIO { @Override double of(Blob blob) { return blob.getAspectRatio(); } },
        BY_ARC_LENGTH { @Override double of(Blob blob) { return blob.getArcLength(); } },
        BY_CIRCULARITY { @Override double of(Blob blob) { return blob.getCircularity(); } };

        abstract double of(Blob blob);
    }

    /** Opening removes specks, and closing fills small gaps. */
    public enum MorphOperationType { OPENING, CLOSING }

    /** Only the outsides of blobs, or the edges of holes in them too. */
    public enum ContourMode { EXTERNAL_ONLY, ALL_FLATTENED_HIERARCHY }

    public static class BlobFilter {
        public final BlobCriteria criteria;
        public final double minValue;
        public final double maxValue;

        public BlobFilter(BlobCriteria criteria, double minValue, double maxValue) { this.criteria = criteria; this.minValue = minValue; this.maxValue = maxValue; }
    }

    public static class BlobSort {
        public final BlobCriteria criteria;
        public final SortOrder sortOrder;

        public BlobSort(BlobCriteria criteria, SortOrder sortOrder) { this.criteria = criteria; this.sortOrder = sortOrder; }
    }

    /** One blob. Everything is in pixels. */
    public static abstract class Blob {
        /** The corners of the line around it. */
        public abstract Point[] getContourPoints();
        public abstract int getContourArea();
        /** Its area as a part of the smallest shape without dents that fits around it. */
        public abstract double getDensity();
        /** The long side of its box divided by the short side. */
        public abstract double getAspectRatio();
        /** The smallest box around it, which can be tilted. */
        public abstract RotatedRect getBoxFit();
        /** How long the line around it is. */
        public abstract double getArcLength();
        /** 1 for a perfect circle, and less for other shapes. */
        public abstract double getCircularity();
        /** The smallest circle around it. */
        public abstract Circle getCircle();
    }

    /** These change the list they are given. */
    public static class Util {
        public static void filterByCriteria(BlobCriteria criteria, double minValue, double maxValue, List<Blob> blobs) {
            for (Iterator<Blob> all = blobs.iterator(); all.hasNext();) {
                double value = criteria.of(all.next());
                if (value > maxValue || value < minValue) all.remove();
            }
        }

        public static void sortByCriteria(final BlobCriteria criteria, final SortOrder sortOrder, List<Blob> blobs) {
            Collections.sort(blobs, new Comparator<Blob>() {
                @Override public int compare(Blob a, Blob b) {
                    int order = Double.compare(criteria.of(a), criteria.of(b));
                    return sortOrder == SortOrder.ASCENDING ? order : -order;
                }
            });
        }

        public static void filterByArea(double minArea, double maxArea, List<Blob> blobs) { filterByCriteria(BlobCriteria.BY_CONTOUR_AREA, minArea, maxArea, blobs); }
        public static void sortByArea(SortOrder sortOrder, List<Blob> blobs) { sortByCriteria(BlobCriteria.BY_CONTOUR_AREA, sortOrder, blobs); }
        public static void filterByDensity(double minDensity, double maxDensity, List<Blob> blobs) { filterByCriteria(BlobCriteria.BY_DENSITY, minDensity, maxDensity, blobs); }
        public static void sortByDensity(SortOrder sortOrder, List<Blob> blobs) { sortByCriteria(BlobCriteria.BY_DENSITY, sortOrder, blobs); }
        public static void filterByAspectRatio(double minAspectRatio, double maxAspectRatio, List<Blob> blobs) { filterByCriteria(BlobCriteria.BY_ASPECT_RATIO, minAspectRatio, maxAspectRatio, blobs); }
        public static void sortByAspectRatio(SortOrder sortOrder, List<Blob> blobs) { sortByCriteria(BlobCriteria.BY_ASPECT_RATIO, sortOrder, blobs); }
    }

    public static class Builder {
        ColorRange colorRange;
        ContourMode contourMode;
        ImageRegion imageRegion = ImageRegion.entireFrame();
        MorphOperationType morphOperationType = MorphOperationType.OPENING;
        int erodeSize = -1, dilateSize = -1;
        boolean drawContours;
        /** A color of 0 isn't drawn. */
        int boundingBoxColor = Color.rgb(255, 120, 31), circleFitColor, roiColor = Color.rgb(255, 255, 255), contourColor = Color.rgb(3, 227, 252);

        public Builder setDrawContours(boolean drawContours) { this.drawContours = drawContours; return this; }
        public Builder setBoxFitColor(int color) { boundingBoxColor = color; return this; }
        public Builder setCircleFitColor(int color) { circleFitColor = color; return this; }
        public Builder setRoiColor(int color) { roiColor = color; return this; }
        public Builder setContourColor(int color) { contourColor = color; return this; }
        public Builder setTargetColorRange(ColorRange colorRange) { this.colorRange = colorRange; return this; }
        public Builder setContourMode(ContourMode contourMode) { this.contourMode = contourMode; return this; }
        public Builder setRoi(ImageRegion roi) { imageRegion = roi; return this; }
        /** Does nothing here, because this camera's picture has no specks to smooth away. */
        public Builder setBlurSize(int blurSize) { return this; }
        public Builder setMorphOperationType(MorphOperationType morphOperationType) { this.morphOperationType = morphOperationType; return this; }
        public Builder setErodeSize(int erodeSize) { this.erodeSize = erodeSize; return this; }
        public Builder setDilateSize(int dilateSize) { this.dilateSize = dilateSize; return this; }

        public ColorBlobLocatorProcessor build() {
            if (imageRegion == null) throw new IllegalArgumentException("You must set a region of interest!");
            if (colorRange == null) throw new IllegalArgumentException("You must set a color range!");
            if (contourMode == null) throw new IllegalArgumentException("You must set a contour mode!");
            return new ColorBlobLocatorProcessorImpl(this);
        }
    }

    /** Leaves out blobs from now on, before you get them. */
    public abstract void addFilter(BlobFilter filter);
    public abstract void removeFilter(BlobFilter filter);
    public abstract void removeAllFilters();
    /** The order of the blobs. The biggest is first if you don't call this. */
    public abstract void setSort(BlobSort sort);
    /** The blobs in the newest picture. */
    public abstract List<Blob> getBlobs();
}
