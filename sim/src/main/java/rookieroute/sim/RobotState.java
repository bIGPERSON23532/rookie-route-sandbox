package rookieroute.sim;

/**
 * Where the robot is and how its parts stand. Metres and radians; the origin is the field's bottom left corner and
 * heading 0 faces right. The wheels are how far each has rolled forward. The arm is how far it points up from level,
 * and the claw goes from 0, closed, to 1, wide open. Intake, launcher and feeder are how
 * far the launcher robot's wheels have turned. For a robot with a lift, arm is the height of its claw in metres, and folded goes from 1, folded up, to 0.
 */
public record RobotState(double x, double y, double heading, double frontLeft, double backLeft, double frontRight, double backRight, double arm, double claw, double intake, double launcher, double feeder, double folded) {
    /** A robot without a launcher. */
    public RobotState(double x, double y, double heading, double frontLeft, double backLeft, double frontRight, double backRight, double arm, double claw) {
        this(x, y, heading, frontLeft, backLeft, frontRight, backRight, arm, claw, 0, 0, 0, 0);
    }

    public static RobotState at(double x, double y, double heading) { return new RobotState(x, y, heading, 0, 0, 0, 0, ArmShape.LOWEST, 0); }

    /** Part way from this state to a later one, for drawing between two steps. */
    RobotState toward(RobotState next, double part) {
        return new RobotState(mix(x, next.x, part), mix(y, next.y, part), mix(heading, next.heading, part),
                mix(frontLeft, next.frontLeft, part), mix(backLeft, next.backLeft, part), mix(frontRight, next.frontRight, part), mix(backRight, next.backRight, part),
                mix(arm, next.arm, part), mix(claw, next.claw, part), mix(intake, next.intake, part), mix(launcher, next.launcher, part), mix(feeder, next.feeder, part), mix(folded, next.folded, part));
    }

    static double mix(double a, double b, double part) { return a + (b - a) * part; }
}
