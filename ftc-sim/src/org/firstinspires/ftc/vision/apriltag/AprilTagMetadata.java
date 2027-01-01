package org.firstinspires.ftc.vision.apriltag;

import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;

/** What a tag library knows about a tag. */
public class AprilTagMetadata {
    public final int id;
    /** From one edge of the black square to the other. */
    public final double tagsize;
    public final String name;
    public final DistanceUnit distanceUnit;
    /** Where the tag is, from the middle of the field. All 0 if the library doesn't say. */
    public final VectorF fieldPosition;
    public final Quaternion fieldOrientation;

    public AprilTagMetadata(int id, String name, double tagsize, VectorF fieldPosition, DistanceUnit distanceUnit, Quaternion fieldOrientation) {
        this.id = id;
        this.name = name;
        this.tagsize = tagsize;
        this.fieldPosition = fieldPosition;
        this.distanceUnit = distanceUnit;
        this.fieldOrientation = fieldOrientation;
    }

    public AprilTagMetadata(int id, String name, double tagsize, DistanceUnit distanceUnit) {
        this(id, name, tagsize, new VectorF(0, 0, 0), distanceUnit, Quaternion.identityQuaternion());
    }
}
