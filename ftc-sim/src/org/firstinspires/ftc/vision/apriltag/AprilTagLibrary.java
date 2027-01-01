package org.firstinspires.ftc.vision.apriltag;

import java.util.ArrayList;
import java.util.List;
import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

/** The tags a program knows, with their sizes and places. */
public class AprilTagLibrary {
    private final AprilTagMetadata[] tags;
    private final AprilTagClusterMetadata[] clusters;

    private AprilTagLibrary(AprilTagMetadata[] tags, AprilTagClusterMetadata[] clusters) { this.tags = tags; this.clusters = clusters; }

    public AprilTagMetadata[] getAllTags() { return tags; }
    public AprilTagClusterMetadata[] getAllClusters() { return clusters; }

    /** The tag with this number, or null. */
    public AprilTagMetadata lookupTag(int id) {
        for (AprilTagMetadata tag : tags) if (tag.id == id) return tag;
        return null;
    }

    /** The cluster this tag belongs to, or null. */
    public AprilTagClusterMetadata lookupCluster(int id) {
        for (AprilTagClusterMetadata cluster : clusters) if (cluster.member(id) != null) return cluster;
        return null;
    }

    public static class Builder {
        private final List<AprilTagMetadata> tags = new ArrayList<AprilTagMetadata>();
        private final List<AprilTagClusterMetadata> clusters = new ArrayList<AprilTagClusterMetadata>();
        private boolean allowOverwrite;

        /** Whether a tag may replace one with the same number that was added before. */
        public Builder setAllowOverwrite(boolean allowOverwrite) { this.allowOverwrite = allowOverwrite; return this; }

        public Builder addTag(AprilTagMetadata tag) {
            for (AprilTagMetadata old : tags) if (old.id == tag.id) {
                if (!allowOverwrite) throw new RuntimeException("You attempted to add a tag to the library when it already contains a tag with that ID. You can call .setAllowOverwrite(true) to allow overwriting the existing entry");
                tags.remove(old);
                break;
            }
            for (AprilTagClusterMetadata cluster : clusters) if (cluster.member(tag.id) != null) throw new RuntimeException("You attempted to add a tag to the library when it contains a tag cluster that has a member with the same tag id");
            tags.add(tag);
            return this;
        }

        public Builder addTag(int id, String name, double size, VectorF fieldPosition, DistanceUnit distanceUnit, Quaternion fieldOrientation) {
            return addTag(new AprilTagMetadata(id, name, size, fieldPosition, distanceUnit, fieldOrientation));
        }

        public Builder addTag(int id, String name, double size, DistanceUnit distanceUnit) { return addTag(new AprilTagMetadata(id, name, size, distanceUnit)); }

        public Builder addTags(AprilTagLibrary library) {
            for (AprilTagMetadata tag : library.getAllTags()) addTag(tag);
            return this;
        }

        public Builder addCluster(AprilTagClusterMetadata cluster) {
            for (AprilTagMetadata tag : tags) if (cluster.member(tag.id) != null) throw new RuntimeException("You attempted to add a tag cluster to the library when a tag ID in that cluster is already contained as a single tag in this library.");
            for (AprilTagClusterMetadata old : clusters) for (AprilTagClusterMemberMetadata member : old.clusterMembers) if (cluster.member(member.id) != null) {
                throw new RuntimeException("You attempted to add a tag cluster to the library that has clashing tag ids with another cluster in the library");
            }
            for (AprilTagClusterMetadata old : clusters) if (old.name.equals(cluster.name)) {
                if (!allowOverwrite) throw new RuntimeException("You attempted to add a tag cluster to the library when it already contains a tag cluster with the same name. You can call .setAllowOverwrite(true) to allow overwriting the existing entry");
                clusters.remove(old);
                break;
            }
            clusters.add(cluster);
            return this;
        }

        public Builder addClusters(AprilTagLibrary library) {
            for (AprilTagClusterMetadata cluster : library.getAllClusters()) addCluster(cluster);
            return this;
        }
        public Builder addLibrary(AprilTagLibrary library) { return addTags(library).addClusters(library); }

        public AprilTagLibrary build() { return new AprilTagLibrary(tags.toArray(new AprilTagMetadata[0]), clusters.toArray(new AprilTagClusterMetadata[0])); }
    }
}
