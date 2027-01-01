package org.firstinspires.ftc.vision.apriltag;

import ftcsim.FieldTag;
import ftcsim.NotInSimulatorException;
import java.util.ArrayList;
import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

/** The tag libraries. The simulated practice field has its own tags, and the BIOBUZZ field has the season's. */
public class AprilTagGameDatabase {
    /** The tags around the simulated field, with their places on it. */
    public static AprilTagLibrary getCurrentGameTagLibrary() {
        AprilTagLibrary.Builder all = new AprilTagLibrary.Builder();
        for (FieldTag tag : FieldTag.ALL) {
            double perMetre = 1 / DistanceUnit.mPerInch;
            all.addTag(tag.id, tag.name, tag.inches, new VectorF((float) (tag.x * perMetre), (float) (tag.y * perMetre), (float) (tag.z * perMetre)), DistanceUnit.INCH, turned(tag.facing));
        }
        return all.addClusters(getBioBuzzTagLibrary()).build();
    }

    /** The same tags. As in the SDK, this library doesn't say where they are. */
    public static AprilTagLibrary getSampleTagLibrary() {
        AprilTagLibrary.Builder all = new AprilTagLibrary.Builder();
        for (FieldTag tag : FieldTag.ALL) all.addTag(tag.id, tag.name, tag.inches, DistanceUnit.INCH);
        return all.build();
    }

    /** A tag's own axes point right, down and into the wall, for someone looking at it. */
    private static Quaternion turned(double facing) {
        double half = Math.toRadians(facing + 90) / 2, down = Math.toRadians(-90) / 2;
        return new Quaternion((float) Math.cos(half), 0, 0, (float) Math.sin(half), 0).multiply(new Quaternion((float) Math.cos(down), (float) Math.sin(down), 0, 0, 0), 0);
    }

    public static AprilTagLibrary getCenterStageTagLibrary() { throw missing("getCenterStageTagLibrary()"); }
    public static AprilTagLibrary getIntoTheDeepTagLibrary() { throw missing("getIntoTheDeepTagLibrary()"); }
    public static AprilTagLibrary getDecodeTagLibrary() { throw missing("getDecodeTagLibrary()"); }
    /** Four tags under each CELL. A HIVE swings, so the library doesn't say where on the field they are. */
    public static AprilTagLibrary getBioBuzzTagLibrary() {
        return new AprilTagLibrary.Builder().addCluster(underCell(30, "RED SCORING")).addCluster(underCell(34, "RED AUDIENCE")).addCluster(underCell(38, "BLUE AUDIENCE")).addCluster(underCell(42, "BLUE SCORING")).build();
    }
    /** From the middle of the CELL's opening: each tag's place to the right, down and behind, as the SDK has them. */
    private static AprilTagClusterMetadata underCell(int first, String name) {
        float[] right = {-6.5f, -2.75f, 2.75f, 6.5f};
        ArrayList<AprilTagClusterMemberMetadata> tags = new ArrayList<AprilTagClusterMemberMetadata>();
        for (int i = 0; i < right.length; i++) tags.add(new AprilTagClusterMemberMetadata(first + i, new VectorF(right[i], 7.1874f, -5.622f), FieldTag.inches(first)));
        return new AprilTagClusterMetadata(tags, name, name, new VectorF(0, 0, 0), DistanceUnit.INCH, Quaternion.identityQuaternion());
    }
    private static NotInSimulatorException missing(String method) { return new NotInSimulatorException("AprilTagGameDatabase." + method); }
}
