package rookieroute.sim;

/** The path a ball takes through the launcher robot, for the physics and for drawing. Metres from the robot's middle on the floor: forward, up. */
public final class LauncherShape {
    private LauncherShape() {}

    public static final double BALL = 0.0355;
    /** In at the front, up a ramp, and back to the wheel that feeds the launcher. */
    public static final double[] MOUTH = {0.25, 0.036}, RAMP = {0.14, 0.095}, TOP = {-0.075, 0.185}, MUZZLE = {-0.1, 0.36};
    /** Steep, so balls drop into the basket from above. */
    public static final double ANGLE = Math.toRadians(70);
    /** The roller, the launcher wheel and the feeding wheel: forward, up, radius. */
    public static final double[] ROLLER = {0.192, 0.098, 0.043}, WHEEL = {-0.16, 0.31, 0.048}, FEEDER = {-0.118, 0.2, 0.05};
}
