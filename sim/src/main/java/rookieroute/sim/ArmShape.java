package rookieroute.sim;

/**
 * The size of the arm and claw, for the physics and for drawing. Metres; forward and up are measured from the middle
 * of the robot on the floor. The claw hangs on two parallel bars, so it always stays level.
 */
public final class ArmShape {
    private ArmShape() {}

    /** The joint the arm turns around, and how long the arm is. */
    public static final double JOINT_FORWARD = 0.12, JOINT_UP = 0.239, LENGTH = 0.36;
    /** At encoder 0 the arm rests here, with the claw just above the floor. */
    public static final double LOWEST = -Math.asin(0.194 / LENGTH);
    /** Encoder ticks from the lowest position to the highest, and how far one tick turns the arm. */
    public static final int TOP_TICKS = 1000;
    public static final double PER_TICK = Math.toRadians(0.11);

    /* The claw, measured from the pin at the end of the arm. */
    /** Its body: the middle, then the size forward, up and across. */
    public static final double BODY_FORWARD = 0.04, BODY_LONG = 0.05, BODY_HIGH = 0.042, BODY_WIDE = 0.112;
    /** Where the fingers turn, how long they are, and the pads at their ends. */
    public static final double FINGER_FORWARD = 0.055, FINGER_ACROSS = 0.038, FINGER = 0.075, PAD_LONG = 0.075, PAD_HIGH = 0.036, PAD_THICK = 0.024;
    private static final double SHUT_GAP = 0.03, WIDEST_GAP = 0.19;

    /** The space between the pads at a claw position from 0 to 1. */
    public static double gap(double claw) { return SHUT_GAP + claw * (WIDEST_GAP - SHUT_GAP); }
    static double clawAt(double gap) { return (gap - SHUT_GAP) / (WIDEST_GAP - SHUT_GAP); }
    /** How far each finger is turned outward. */
    public static double fingerAngle(double claw) { return Math.asin((gap(claw) / 2 + PAD_THICK / 2 - FINGER_ACROSS) / FINGER); }
    /** How far the middle of the pads is in front of the pin. */
    public static double padForward(double claw) { return FINGER_FORWARD + FINGER * Math.cos(fingerAngle(claw)) + 0.4 * PAD_LONG; }
}
