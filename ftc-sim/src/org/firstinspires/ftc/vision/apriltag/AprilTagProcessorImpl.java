package org.firstinspires.ftc.vision.apriltag;

import ftcsim.CameraMarks;
import ftcsim.CameraReader;
import ftcsim.FieldTag;
import ftcsim.Pictures;
import ftcsim.RobotBridge;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AxesOrder;
import org.firstinspires.ftc.robotcore.external.navigation.AxesReference;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Orientation;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.opencv.core.Point;

/** Turns the tags a simulated camera sees into the numbers the SDK gives for them. */
final class AprilTagProcessorImpl extends AprilTagProcessor implements CameraReader {
    /** The lens of a Logitech C920, in pixels, for a picture 640 wide. */
    private static final double FOCAL = 622, FOCAL_WIDTH = 640;
    /** A tag has to be this many pixels wide for each step of decimation. From the ranges in FIRST's RobotAutoDriveToAprilTagOmni. */
    private static final double LEAST_PIXELS = 8.7;

    /** To the corners of a tag, in the order detections have them. */
    private static final double[][] WAYS = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};
    private static final int OUTLINE = 0x34C759;

    /** A place and a turn together, in inches. */
    private static final class Pose {
        final Quaternion turn;
        final double x, y, z;
        Pose(Quaternion turn, double x, double y, double z) { this.turn = turn; this.x = x; this.y = y; this.z = z; }

        private double[] turned(double a, double b, double c) {
            double w = turn.w, i = turn.x, j = turn.y, k = turn.z;
            double tx = 2 * (j * c - k * b), ty = 2 * (k * a - i * c), tz = 2 * (i * b - j * a);
            return new double[] {a + w * tx + j * tz - k * ty, b + w * ty + k * tx - i * tz, c + w * tz + i * ty - j * tx};
        }
        /** First this one, then the other from there. */
        Pose then(Pose next) {
            double[] at = turned(next.x, next.y, next.z);
            return new Pose(turn.multiply(next.turn, 0).normalized(), x + at[0], y + at[1], z + at[2]);
        }
        Pose inverse() {
            double[] back = new Pose(turn.inverse(), 0, 0, 0).turned(-x, -y, -z);
            return new Pose(turn.inverse(), back[0], back[1], back[2]);
        }
    }

    private final Pose robotFromCamera;
    private final AprilTagLibrary library;
    private final TagFamily family;
    private final DistanceUnit distanceUnit;
    private final AngleUnit angleUnit;
    private Runnable newest;
    private int width, height;
    private float decimation = 3;
    private ArrayList<AprilTagDetection> detections = new ArrayList<AprilTagDetection>();
    private final List<AprilTagSingleDetection> inClusters = new ArrayList<AprilTagSingleDetection>();
    private boolean fresh;
    private final boolean drawsOutline, drawsId;

    AprilTagProcessorImpl(Position cameraPosition, YawPitchRollAngles cameraTurn, AprilTagLibrary library, TagFamily family, DistanceUnit distanceUnit, AngleUnit angleUnit, boolean drawsOutline, boolean drawsId) {
        this.drawsOutline = drawsOutline;
        this.drawsId = drawsId;
        Position at = cameraPosition.toUnit(DistanceUnit.INCH);
        Orientation turn = new Orientation(AxesReference.INTRINSIC, AxesOrder.ZXZ, AngleUnit.DEGREES, (float) cameraTurn.getYaw(AngleUnit.DEGREES), (float) cameraTurn.getPitch(AngleUnit.DEGREES), (float) cameraTurn.getRoll(AngleUnit.DEGREES), 0);
        robotFromCamera = new Pose(Quaternion.of(turn), at.x, at.y, at.z).inverse();
        this.library = library;
        this.family = family;
        this.distanceUnit = distanceUnit;
        this.angleUnit = angleUnit;
    }

    @Override public void attach(Runnable newest, int width, int height) {
        if (this.newest != null) throw new RuntimeException("This VisionProcessor has already been attached to a VisionPortal, either a different one or perhaps even this same portal.");
        this.newest = newest;
        this.width = width;
        this.height = height;
    }

    @Override public void see(double[] picture) {
        ArrayList<AprilTagDetection> found = new ArrayList<AprilTagDetection>();
        Map<AprilTagClusterMetadata, List<AprilTagSingleDetection>> clusters = new LinkedHashMap<AprilTagClusterMetadata, List<AprilTagSingleDetection>>();
        inClusters.clear();
        for (int i = 0; i < RobotBridge.CAMERA_TAGS; i++) {
            int at = 1 + i * RobotBridge.CAMERA_TAG_LENGTH, id = (int) picture[at];
            if (id == 0) break;
            AprilTagSingleDetection tag = family == TagFamily.TAG_36h11 ? find(id, picture, at + 1) : null;
            if (tag == null) continue;
            AprilTagClusterMetadata cluster = Pictures.get() == null ? null : library.lookupCluster(id);
            if (cluster == null) { found.add(tag); continue; }
            if (!clusters.containsKey(cluster)) clusters.put(cluster, new ArrayList<AprilTagSingleDetection>());
            clusters.get(cluster).add(tag);
        }
        for (Map.Entry<AprilTagClusterMetadata, List<AprilTagSingleDetection>> each : clusters.entrySet()) found.add(whole(each.getKey(), each.getValue()));
        detections = found;
        fresh = true;
    }

    @Override public void draw(CameraMarks marks) {
        if (!drawsOutline && !drawsId) return;
        for (AprilTagDetection each : detections) {
            if (each instanceof AprilTagSingleDetection) mark(marks, (AprilTagSingleDetection) each);
        }
        for (AprilTagSingleDetection tag : inClusters) mark(marks, tag);
    }

    private void mark(CameraMarks marks, AprilTagSingleDetection tag) { marks.add(OUTLINE, drawsOutline ? tag.corners : new Point[] {tag.center}, drawsId ? "tag " + tag.id : ""); }

    /** All the corners of a cluster's tags together say where its middle is. */
    private AprilTagClusterDetection whole(AprilTagClusterMetadata cluster, List<AprilTagSingleDetection> tags) {
        inClusters.addAll(tags);
        double[] on = new double[12 * tags.size()], inPicture = new double[8 * tags.size()];
        for (int t = 0; t < tags.size(); t++) {
            AprilTagClusterMemberMetadata member = cluster.member(tags.get(t).id);
            for (int i = 0; i < 4; i++) {
                int a = 12 * t + 3 * i, b = 8 * t + 2 * i;
                on[a] = member.positionInClusterPlane.get(0) + WAYS[i][0] * member.tagsize / 2;
                on[a + 1] = member.positionInClusterPlane.get(1) + WAYS[i][1] * member.tagsize / 2;
                on[a + 2] = member.positionInClusterPlane.get(2);
                for (int axis = 0; axis < 3; axis++) on[a + axis] = DistanceUnit.INCH.fromUnit(cluster.distanceUnit, on[a + axis]);
                inPicture[b] = tags.get(t).corners[i].x;
                inPicture[b + 1] = tags.get(t).corners[i].y;
            }
        }
        double[] at = Pictures.get().solve(on, inPicture, width, height);
        Orientation turn = turned(at, 0);
        Pose raw = new Pose(Quaternion.of(turn), at[0], at[1], at[2]);
        long time = tags.get(0).frameAcquisitionNanoTime;
        return new AprilTagClusterDetection(Math.round(100f * tags.size() / cluster.clusterMembers.size()), cluster, distanceUnit, ftcPose(raw, turn), robotPose(raw, cluster.fieldPosition, cluster.fieldOrientation, cluster.distanceUnit, time), time);
    }

    private static Orientation turned(double[] numbers, int at) { return new Orientation(AxesReference.INTRINSIC, AxesOrder.YXZ, AngleUnit.RADIANS, (float) numbers[at + 3], (float) numbers[at + 4], (float) numbers[at + 5], 0); }

    /** The tag, or null if it is too small to read or partly outside the picture. */
    private AprilTagSingleDetection find(int id, double[] picture, int at) {
        double inches = FieldTag.inches(id);
        if (inches == 0) return null;
        double perInch = DistanceUnit.mPerInch, focal = FOCAL * width / FOCAL_WIDTH, half = inches / 2;
        Orientation turn = turned(picture, at);
        Pose raw = new Pose(Quaternion.of(turn), picture[at] / perInch, picture[at + 1] / perInch, picture[at + 2] / perInch);

        Point[] corners = new Point[4];
        for (int i = 0; i < 4; i++) {
            double[] corner = raw.turned(WAYS[i][0] * half, WAYS[i][1] * half, 0);
            corners[i] = inPicture(focal, raw.x + corner[0], raw.y + corner[1], raw.z + corner[2]);
            if (corners[i].x < 0 || corners[i].y < 0 || corners[i].x > width || corners[i].y > height) return null;
        }
        double across = Math.min(Math.hypot(corners[1].x - corners[0].x, corners[1].y - corners[0].y), Math.hypot(corners[2].x - corners[1].x, corners[2].y - corners[1].y));
        if (across < LEAST_PIXELS * Math.max(1, decimation)) return null;

        float margin = (float) Math.min(150, 2 * across);
        Point center = inPicture(focal, raw.x, raw.y, raw.z);
        long time = (long) picture[0] * 1000000L;
        AprilTagMetadata known = library.lookupTag(id);
        if (known == null) return new AprilTagSingleDetection(id, 0, margin, center, corners, null, null, null, time, distanceUnit);
        // Distances are worked out from the size the library gives, so a wrong size gives wrong distances.
        double scale = DistanceUnit.INCH.fromUnit(known.distanceUnit, known.tagsize) / inches;
        Pose seen = new Pose(raw.turn, raw.x * scale, raw.y * scale, raw.z * scale);
        return new AprilTagSingleDetection(id, 0, margin, center, corners, known, ftcPose(seen, turn), robotPose(seen, known.fieldPosition, known.fieldOrientation, known.distanceUnit, time), time, distanceUnit);
    }

    private Point inPicture(double focal, double x, double y, double z) { return new Point(width / 2.0 + focal * x / z, height / 2.0 + focal * y / z); }

    private AprilTagPoseFtc ftcPose(Pose raw, Orientation turn) {
        return new AprilTagPoseFtc(length(raw.x), length(raw.z), length(-raw.y), angle(-turn.firstAngle), angle(turn.secondAngle), angle(turn.thirdAngle),
                length(Math.hypot(raw.x, raw.z)), angle(Math.atan2(-raw.x, raw.z)), angle(Math.atan2(-raw.y, raw.z)));
    }

    private Pose3D robotPose(Pose raw, VectorF at, Quaternion turned, DistanceUnit unit, long time) {
        double x = DistanceUnit.INCH.fromUnit(unit, at.get(0)), y = DistanceUnit.INCH.fromUnit(unit, at.get(1)), z = DistanceUnit.INCH.fromUnit(unit, at.get(2));
        Pose robot = new Pose(turned, x, y, z).then(raw.inverse()).then(robotFromCamera);
        Orientation turn = robot.turn.toOrientation(AxesReference.INTRINSIC, AxesOrder.ZXY, AngleUnit.RADIANS);
        return new Pose3D(new Position(distanceUnit, length(robot.x), length(robot.y), length(robot.z), time),
                new YawPitchRollAngles(angleUnit, angle(turn.firstAngle), angle(turn.secondAngle), angle(turn.thirdAngle), time));
    }

    private double length(double inches) { return distanceUnit.fromUnit(DistanceUnit.INCH, inches); }
    private double angle(double radians) { return angleUnit.fromRadians(radians); }

    private void look() { if (newest != null) newest.run(); }

    @Override public ArrayList<AprilTagDetection> getDetections() { look(); return detections; }

    @Override public ArrayList<AprilTagDetection> getFreshDetections() {
        look();
        if (!fresh) return null;
        fresh = false;
        return detections;
    }

    @Override public void setDecimation(float decimation) { this.decimation = decimation; }
    @Override public void setPoseSolver(PoseSolver poseSolver) {}
    @Override public int getPerTagAvgPoseSolveTime() { return detections.isEmpty() ? 0 : 1; }
}
