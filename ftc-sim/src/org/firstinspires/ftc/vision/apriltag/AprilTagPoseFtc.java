package org.firstinspires.ftc.vision.apriltag;

/**
 * Where a tag is from the camera: x to the right, y straight ahead, z up. Range is the distance along the floor, bearing
 * how far to the left the camera has to turn to face the tag, and yaw how far the tag itself is turned.
 */
public class AprilTagPoseFtc {
    public final double x;
    public final double y;
    public final double z;
    public final double yaw;
    public final double pitch;
    public final double roll;
    public final double range;
    public final double bearing;
    public final double elevation;

    public AprilTagPoseFtc(double x, double y, double z, double yaw, double pitch, double roll, double range, double bearing, double elevation) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.roll = roll;
        this.range = range;
        this.bearing = bearing;
        this.elevation = elevation;
    }
}
