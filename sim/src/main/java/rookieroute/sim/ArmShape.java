package rookieroute.sim;

/**
 * The size of the arm and claw, for the physics and for drawing. Metres; forward and up are measured from the middle
 * of the robot on the floor. The claw hangs on two parallel bars, so it always stays level.
 */
public final class ArmShape {
    private ArmShape() {}

    /**
     * Where an arm is on its robot and how far it turns, in metres and radians. It rests at start when its encoder is 0.
     * Mounting is 1 if positive power lifts it from there. A lift goes straight up and down instead: its places are heights of the claw
     * in metres, and its claw is folded up until it first leaves the bottom, so the robot fits in the starting size.
     */
    public record Mount(double forward, double left, double up, double length, double lowest, double highest, double start, int mounting, boolean lift, double perTick, double fastest) {
        /** The same arm with a motor or gears that move it this many times faster. */
        public Mount geared(double faster) { return new Mount(forward, left, up, length, lowest, highest, start, mounting, lift, perTick * faster, fastest); }
        /** The most encoder ticks it can turn from where it rests. */
        public int ticks() { return (int) Math.round((mounting > 0 ? highest - start : start - lowest) / perTick); }
        /** How far the pin that holds the claw is in front of the robot's middle, and how high, with the arm or lift at this place. */
        public double reach(double at) { return lift ? forward : forward + length * Math.cos(at); }
        public double height(double at) { return lift ? at : up + length * Math.sin(at); }
        /** The angle it was built at in the physics, which counts turns from there and can't count past half a turn. */
        double built() { return highest - lowest < Math.PI ? start : (lowest + highest) / 2; }
    }

    /** The joint the arm turns around, and how long the arm is. */
    public static final double JOINT_FORWARD = 0.12, JOINT_UP = 0.239, LENGTH = 0.36;
    /** At encoder 0 the arm rests here, with the claw just above the floor. */
    public static final double LOWEST = -Math.asin(0.194 / LENGTH);
    /** Encoder ticks from the lowest position to the highest, and how far one tick turns the arm. */
    public static final int TOP_TICKS = 1000;
    public static final double PER_TICK = Math.toRadians(0.11);

    /** The arm robot's. */
    public static final Mount MIDDLE = new Mount(JOINT_FORWARD, 0, JOINT_UP, LENGTH, LOWEST, LOWEST + TOP_TICKS * PER_TICK, LOWEST, 1, false, PER_TICK, 1000);
    /**
     * The lift beside the launcher: a 312 RPM motor with a belt that moves it 120 mm a turn. A swinging arm can't stay within the 18 by
     * 24 inches of R105 on its way to the floor, and this one always does. At the top it holds a NECTAR over a FLOWER.
     */
    public static final Mount LIFT = new Mount(0.184, 0.109, 0, 0, 0.047, 0.675, 0.047, 1, true, 0.12 / 537.7, 2796);
    /** How far a lift goes up before its claw folds down, and how long that takes. */
    public static final double UNFOLDS = 0.02, UNFOLD_SECONDS = 0.3;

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
