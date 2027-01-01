package org.firstinspires.ftc.vision.opencv;

import org.opencv.core.Rect;

/** A part of the picture to look in. */
public class ImageRegion {
    final boolean imageCoords;
    final double left, top, right, bottom;

    private ImageRegion(boolean imageCoords, double left, double top, double right, double bottom) {
        boolean fits = imageCoords ? left < right && top < bottom && left >= 0 && top >= 0
                : left < right && top > bottom && Math.abs(left) <= 1 && Math.abs(top) <= 1 && Math.abs(right) <= 1 && Math.abs(bottom) <= 1;
        if (!fits) throw new IllegalArgumentException("Malformed ImageRegion boundaries!");
        this.imageCoords = imageCoords;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    /** In pixels from the top left corner. */
    public static ImageRegion asImageCoordinates(int left, int top, int right, int bottom) { return new ImageRegion(true, left, top, right, bottom); }

    /** From -1 to 1, with 0 in the middle. Up and right are positive. */
    public static ImageRegion asUnityCenterCoordinates(double left, double top, double right, double bottom) { return new ImageRegion(false, left, top, right, bottom); }

    public static ImageRegion entireFrame() { return asUnityCenterCoordinates(-1, 1, 1, -1); }

    protected Rect asOpenCvRect(int imageWidth, int imageHeight) {
        Rect box = imageCoords ? new Rect((int) left, (int) top, (int) (right - left), (int) (bottom - top))
                : new Rect((int) ((left + 1) / 2 * imageWidth), (int) (imageHeight - (top + 1) / 2 * imageHeight), (int) ((right - left) / 2 * imageWidth), (int) ((top - bottom) / 2 * imageHeight));
        box.x = Math.min(Math.max(box.x, 0), imageWidth - box.width);
        box.y = Math.min(Math.max(box.y, 0), imageHeight - box.height);
        if (box.x < 0 || box.y < 0) throw new IllegalArgumentException("The ImageRegion is bigger than the camera's picture, which is " + imageWidth + " by " + imageHeight);
        return box;
    }
}
