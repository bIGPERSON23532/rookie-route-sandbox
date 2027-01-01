package org.firstinspires.ftc.vision.apriltag;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.opencv.core.Point;

public class AprilTagSingleDetection extends AprilTagDetection {
    public final int id;
    /** How many of its squares were misread. */
    public final int hamming;
    /** How clearly it was seen. More is better. */
    public final float decisionMargin;
    /** In the picture, in pixels. */
    public final Point center;
    /** Bottom left, bottom right, top right, top left. */
    public final Point[] corners;
    /** Null if the tag library doesn't have this tag. */
    public final AprilTagMetadata metadata;

    AprilTagSingleDetection(int id, int hamming, float decisionMargin, Point center, Point[] corners, AprilTagMetadata metadata, AprilTagPoseFtc ftcPose, Pose3D robotPose, long frameAcquisitionNanoTime, DistanceUnit distanceUnit) {
        super(ftcPose, robotPose, frameAcquisitionNanoTime, distanceUnit);
        this.id = id;
        this.hamming = hamming;
        this.decisionMargin = decisionMargin;
        this.center = center;
        this.corners = corners;
        this.metadata = metadata;
    }
}
