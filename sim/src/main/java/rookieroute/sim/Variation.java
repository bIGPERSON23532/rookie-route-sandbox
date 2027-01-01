package rookieroute.sim;

import java.util.Random;

/**
 * What differs a little from one real run to the next: where the robot was put down (metres and radians), how full the
 * battery is, how well the wheels grip, how heavy the balls are, and how evenly each side drives. 1 is as usual.
 */
public record Variation(long seed, double forward, double left, double turned, double battery, double grip, double balls, double pull) {
    public static final Variation NONE = new Variation(0, 0, 0, 0, 1, 1, 1, 0);

    /** How much each of them varies: one standard deviation. */
    public record Amount(double place, double degrees, double battery, double grip, double balls, double pull) {
        public static final Amount USUAL = new Amount(0.006, 0.7, 0.03, 0.06, 0.02, 0.006), NOTHING = new Amount(0, 0, 0, 0, 0, 0);
    }

    /** The same number always gives the same variation. */
    public static Variation number(long seed, Amount a) {
        Random r = new Random(seed * 0x9E3779B97F4A7C15L + 17);
        return new Variation(seed, near(r) * a.place, near(r) * a.place, Math.toRadians(near(r) * a.degrees), 1 + near(r) * a.battery, Math.max(0.3, 1 + near(r) * a.grip), 1 + near(r) * a.balls, near(r) * a.pull);
    }
    private static double near(Random r) { return Math.max(-2.5, Math.min(2.5, r.nextGaussian())); }
}
