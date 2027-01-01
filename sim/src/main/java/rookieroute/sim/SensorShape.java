package rookieroute.sim;

import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Type;

/**
 * Where the front of an added sensor is, for the physics and for drawing. Metres forward, left and up from the robot's
 * middle on the floor (from the pin at the end of the arm, for one in the claw), degrees it is turned to the left, and
 * degrees it looks up.
 */
public record SensorShape(double forward, double left, double up, double turned, double tilted) {
    private SensorShape(double forward, double left, double up, double turned) { this(forward, left, up, turned, 0); }
    /** Low enough to see the field's walls. */
    private static final double UP = 0.057, END = World.ROBOT_SIZE / 2, SIDE = 0.17;

    /** A camera looks over the robot from a post, beside the arm or the launcher. In inches, so the numbers for setCameraPose() are round. */
    private static final double INCH = 0.0254;

    /** On a smaller robot, what is at an end or a side is closer to the middle. */
    public static SensorShape of(RobotSetup setup, Type type, Place place) {
        SensorShape at = of(setup.kind(), type, place);
        double ends = (setup.build().length() - World.ROBOT_SIZE) / 2, sides = (setup.build().width() - World.ROBOT_SIZE) / 2;
        return switch (place) {
            case FRONT, FRONT_UP -> new SensorShape(at.forward + ends, at.left, at.up, at.turned, at.tilted);
            case BACK -> new SensorShape(at.forward - ends, at.left, at.up, at.turned, at.tilted);
            case LEFT -> new SensorShape(at.forward, at.left + sides, at.up, at.turned, at.tilted);
            case RIGHT -> new SensorShape(at.forward, at.left - sides, at.up, at.turned, at.tilted);
            default -> at;
        };
    }
    public static SensorShape of(RobotSetup.Kind kind, Type type, Place place) {
        if (type == Type.CAMERA) {
            boolean front = place != Place.BACK;
            return new SensorShape((front ? 7 : -7) * INCH, kind == RobotSetup.Kind.TANK || kind == RobotSetup.Kind.ARM && !front ? 0 : (kind == RobotSetup.Kind.FORAGER ? -6 : 6) * INCH, 8 * INCH, front ? 0 : 180, place == Place.FRONT_UP ? 35 : 0);
        }
        // Side by side, and beside the mouth of the launcher robot
        double across = kind.launches ? type == Type.TOUCH ? -0.145 : 0.145 : type == Type.TOUCH ? -0.06 : type == Type.COLOR ? 0.06 : 0;
        return switch (place) {
            case FRONT, FRONT_UP -> new SensorShape(END, across, UP, 0);
            case BACK -> new SensorShape(-END, type == Type.TOUCH ? -0.06 : 0, UP, 180);
            case LEFT -> new SensorShape(0, SIDE, UP, 90);
            case RIGHT -> new SensorShape(0, -SIDE, UP, -90);
            case ARM_DOWN -> new SensorShape(0.2, 0, 0.162, 0);
            case CLAW -> new SensorShape(ArmShape.BODY_FORWARD + ArmShape.BODY_LONG / 2, 0, 0, 0);
            case INSIDE -> new SensorShape(-0.06, 0, 0.14, 0);
            case NEXT_BALL -> new SensorShape(LauncherShape.TOP[0] + 0.02, 0.05, LauncherShape.TOP[1] + 0.01, -90);
        };
    }
}
