package ftcsim;

import org.firstinspires.ftc.vision.VisionProcessor;

/**
 * Real pictures, for a host that can draw them and search them with OpenCV. This library works without one: then
 * tags and colors come from where things are, and a program's own VisionProcessor isn't in the simulator.
 */
public abstract class Pictures {
    private static Pictures host;

    /** Call before a program runs. Null for none. */
    public static void use(Pictures pictures) { host = pictures; }
    /** Null if this host has none. */
    public static Pictures get() { return host; }

    /** Passes pictures to a processor that a program made itself. */
    public abstract CameraReader reader(VisionProcessor processor);

    /** The same picture, with the AprilTags that can be found in it. */
    public abstract double[] withTags(double[] picture, int width, int height);

    /**
     * Where something is that has these points: x, y and z of each on it, and x and y of each in the picture. Gives metres to the
     * right, down and ahead, if the points are in metres, and how it is turned, as RobotBridge.readCamera does for a tag.
     */
    public abstract double[] solve(double[] on, double[] inPicture, int width, int height);

    /** All processors are done with this picture, so the host can show what they drew into it. */
    public abstract void done(RobotBridge bridge, String camera, double[] picture);
}
