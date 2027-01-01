package org.firstinspires.ftc.vision.apriltag;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;

/** A few tags seen as one. Its place is the cluster's own middle. */
public class AprilTagClusterDetection extends AprilTagDetection {
    /** How many of its tags were found, from 0 to 100. */
    public final int percentClusterFound;
    public final AprilTagClusterMetadata metadata;

    AprilTagClusterDetection(int percentClusterFound, AprilTagClusterMetadata metadata, DistanceUnit distanceUnit, AprilTagPoseFtc ftcPose, Pose3D robotPose, long frameAcquisitionNanoTime) {
        super(ftcPose, robotPose, frameAcquisitionNanoTime, distanceUnit);
        this.percentClusterFound = percentClusterFound;
        this.metadata = metadata;
    }
}
