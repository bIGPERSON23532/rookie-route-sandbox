package org.firstinspires.ftc.vision.apriltag;

import java.util.ArrayList;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.firstinspires.ftc.vision.VisionProcessor;

/** Finds AprilTags in what a camera sees. Settings for drawing, threads and the lens do nothing here. */
public abstract class AprilTagProcessor implements VisionProcessor {
    public static final int THREADS_DEFAULT = 3;

    public enum TagFamily { TAG_36h11, TAG_25h9, TAG_16h5, TAG_standard41h12 }

    public enum PoseSolver { APRILTAG_BUILTIN, OPENCV_ITERATIVE, OPENCV_SOLVEPNP_EPNP, OPENCV_IPPE, OPENCV_IPPE_SQUARE, OPENCV_SQPNP }

    public static AprilTagProcessor easyCreateWithDefaults() { return new Builder().build(); }

    public static class Builder {
        private boolean drawOutline = true, drawTagId = true;
        private Position cameraPosition = new Position(DistanceUnit.INCH, 0, 0, 0, 0);
        private YawPitchRollAngles cameraOrientation = new YawPitchRollAngles(AngleUnit.DEGREES, 0, 0, 0, 0);
        private AprilTagLibrary tagLibrary = AprilTagGameDatabase.getCurrentGameTagLibrary();
        private TagFamily tagFamily = TagFamily.TAG_36h11;
        private DistanceUnit distanceUnit = DistanceUnit.INCH;
        private AngleUnit angleUnit = AngleUnit.DEGREES;

        /** Where the camera is on the robot: x to the right of its middle, y forward, z up. For robotPose. */
        public Builder setCameraPose(Position position, YawPitchRollAngles orientation) {
            cameraPosition = position;
            cameraOrientation = orientation;
            return this;
        }

        public Builder setLensIntrinsics(double fx, double fy, double cx, double cy) { return this; }
        public Builder setSuppressCalibrationWarnings(boolean suppressCalibrationWarnings) { return this; }
        public Builder setTagFamily(TagFamily tagFamily) { this.tagFamily = tagFamily; return this; }
        public Builder setTagLibrary(AprilTagLibrary tagLibrary) { this.tagLibrary = tagLibrary; return this; }
        public Builder setOutputUnits(DistanceUnit distanceUnit, AngleUnit angleUnit) {
            this.distanceUnit = distanceUnit;
            this.angleUnit = angleUnit;
            return this;
        }
        public Builder setDrawAxes(boolean drawAxes) { return this; }
        public Builder setDrawCubeProjection(boolean drawCube) { return this; }
        public Builder setDrawTagOutline(boolean drawOutline) { this.drawOutline = drawOutline; return this; }
        public Builder setDrawTagID(boolean drawTagId) { this.drawTagId = drawTagId; return this; }
        public Builder setNumThreads(int threads) { return this; }

        public AprilTagProcessor build() {
            if (tagLibrary == null) throw new RuntimeException("Cannot create AprilTagProcessor without setting tag library!");
            if (tagFamily == null) throw new RuntimeException("Cannot create AprilTagProcessor without setting tag family!");
            return new AprilTagProcessorImpl(cameraPosition, cameraOrientation, tagLibrary, tagFamily, distanceUnit, angleUnit, drawOutline, drawTagId);
        }
    }

    /** More makes it faster on a real robot, and finds only bigger or nearer tags. */
    public abstract void setDecimation(float decimation);

    public abstract void setPoseSolver(PoseSolver poseSolver);

    public abstract int getPerTagAvgPoseSolveTime();

    /** The tags in the newest picture. */
    public abstract ArrayList<AprilTagDetection> getDetections();

    /** The same, or null if there was no new picture since the last time. */
    public abstract ArrayList<AprilTagDetection> getFreshDetections();
}
