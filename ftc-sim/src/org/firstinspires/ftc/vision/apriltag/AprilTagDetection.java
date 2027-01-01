package org.firstinspires.ftc.vision.apriltag;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;

/** A tag, or a cluster of them, that a camera saw. */
public abstract class AprilTagDetection {
    /** Null if the tag library doesn't have this tag, because its size isn't known then. */
    public final AprilTagPoseFtc ftcPose;
    /** Where the robot is on the field, worked out from the tag's place and setCameraPose(). */
    public final Pose3D robotPose;
    public final long frameAcquisitionNanoTime;
    public final DistanceUnit distanceUnit;

    AprilTagDetection(AprilTagPoseFtc ftcPose, Pose3D robotPose, long frameAcquisitionNanoTime, DistanceUnit distanceUnit) {
        this.ftcPose = ftcPose;
        this.robotPose = robotPose;
        this.frameAcquisitionNanoTime = frameAcquisitionNanoTime;
        this.distanceUnit = distanceUnit;
    }
}
