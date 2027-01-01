package org.firstinspires.ftc.robotcore.internal.camera.calibration;

import android.util.Size;

/** The numbers of a camera's lens, in pixels. */
public class CameraCalibration {
    public Size size;
    public float focalLengthX, focalLengthY, principalPointX, principalPointY;
    public float[] distortionCoefficients = new float[8];

    public CameraCalibration(Size size, float focalLengthX, float focalLengthY, float principalPointX, float principalPointY) {
        this.size = size;
        this.focalLengthX = focalLengthX;
        this.focalLengthY = focalLengthY;
        this.principalPointX = principalPointX;
        this.principalPointY = principalPointY;
    }

    public Size getSize() { return size; }
    public boolean isFake() { return false; }
    public boolean isDegenerate() { return focalLengthX == 0 || focalLengthY == 0; }
    @Override public String toString() { return "CameraCalibration(" + size + " f=" + focalLengthX + "," + focalLengthY + " c=" + principalPointX + "," + principalPointY + ")"; }
}
