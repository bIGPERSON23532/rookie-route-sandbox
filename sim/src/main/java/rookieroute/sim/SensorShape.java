package rookieroute.sim;

import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Type;

/**
 * Where the front of an added sensor is, for the physics and for drawing. Metres forward, left and up from the robot's
 * middle on the floor (from the pin at the end of the arm, for one in the claw), and degrees it is turned to the left.
 */
public record SensorShape(double forward, double left, double up, double turned) {
    /** Low enough to see the field's walls. */
    private static final double UP = 0.057, END = World.ROBOT_SIZE / 2, SIDE = 0.17;

    public static SensorShape of(RobotSetup.Kind kind, Type type, Place place) {
        // Side by side, and beside the mouth of the launcher robot
        double across = kind.launches ? type == Type.TOUCH ? -0.145 : 0.145 : type == Type.TOUCH ? -0.06 : type == Type.COLOR ? 0.06 : 0;
        return switch (place) {
            case FRONT -> new SensorShape(END, across, UP, 0);
            case BACK -> new SensorShape(-END, type == Type.TOUCH ? -0.06 : 0, UP, 180);
            case LEFT -> new SensorShape(0, SIDE, UP, 90);
            case RIGHT -> new SensorShape(0, -SIDE, UP, -90);
            case ARM_DOWN -> new SensorShape(0.2, 0, 0.162, 0);
            case CLAW -> new SensorShape(ArmShape.BODY_FORWARD + ArmShape.BODY_LONG / 2, 0, 0, 0);
            case NEXT_BALL -> new SensorShape(LauncherShape.TOP[0] + 0.02, 0.05, LauncherShape.TOP[1] + 0.01, -90);
        };
    }
}
