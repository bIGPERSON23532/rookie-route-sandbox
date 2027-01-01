package org.firstinspires.ftc.vision.apriltag;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

/** A few tags that belong together, such as the four under a CELL. */
public class AprilTagClusterMetadata {
    public final String name;
    public final String shortName;
    public final DistanceUnit distanceUnit;
    public final VectorF fieldPosition;
    public final Quaternion fieldOrientation;
    final ArrayList<AprilTagClusterMemberMetadata> clusterMembers;

    public AprilTagClusterMetadata(ArrayList<AprilTagClusterMemberMetadata> clusterMembers, String name, String shortName, VectorF fieldPosition, DistanceUnit distanceUnit, Quaternion fieldOrientation) {
        if (clusterMembers.size() < 2) throw new IllegalArgumentException("Cannot make a cluster with less than 2 tags");
        Set<Integer> ids = new HashSet<Integer>();
        for (AprilTagClusterMemberMetadata member : clusterMembers) if (!ids.add(member.id)) throw new IllegalArgumentException("Cannot create cluster with duplicate tag IDs");
        this.clusterMembers = clusterMembers;
        this.name = name;
        this.shortName = shortName;
        this.fieldPosition = fieldPosition;
        this.distanceUnit = distanceUnit;
        this.fieldOrientation = fieldOrientation;
    }

    /** The member with this number, or null. */
    AprilTagClusterMemberMetadata member(int id) {
        for (AprilTagClusterMemberMetadata member : clusterMembers) if (member.id == id) return member;
        return null;
    }
}
