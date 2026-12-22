package rookieroute.sim;

/**
 * The size of the tipping goal, for the physics and for drawing. Metres. Two baskets sit on the ends of a beam that
 * swings around a bar in the middle of the field. One basket faces up, and the other has just tipped its balls out.
 */
public final class GoalShape {
    private GoalShape() {}

    /** Where the bar is: the middle of the field, this high. It runs along y. */
    public static final double MIDDLE = World.FIELD_SIZE / 2, BAR_UP = 1.12;
    /** How far the beam is tilted, and how far the middle of each basket is from the bar. */
    public static final double TILT = Math.toRadians(52), REACH = 0.25;
    /** The space inside a basket: along the beam, along the bar, and deep. */
    public static final double WIDE = 0.36, LONG = 0.5, DEEP = 0.3, THICK = 0.025;
    /** The legs: how far apart along x and y they stand, and how thick they are. */
    public static final double FOOT_X = 0.49, FOOT_Y = 0.56, LEG = 0.036;
    /** Balls it takes to tip. */
    public static final int FULL = 6;

    /** The middle of the basket that faces up, when it is the right one. */
    public static final double OPEN_X = MIDDLE + REACH * Math.cos(TILT);
}
