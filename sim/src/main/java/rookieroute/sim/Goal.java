package rookieroute.sim;

import static rookieroute.sim.GoalShape.*;

import java.util.List;
import org.ode4j.math.DQuaternion;
import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DBox;
import org.ode4j.ode.OdeHelper;

/** Two baskets that tip over when enough balls land in the upper one. GoalShape has the sizes. */
final class Goal {
    private static final double TIP_SECONDS = 1.1, WAIT_SECONDS = 0.35;

    private final List<DBody> balls;
    private final DBody beam;
    /** 1 while the right basket faces up, -1 while the left one does. */
    private int open = 1;
    private int inside, tips;
    /** Seconds since it started to tip, or below 0 while it stands still. */
    private double tipping = -1;
    private double fullFor;
    private double tilt = TILT;
    private final DVector3 at = new DVector3();

    Goal(World world) {
        balls = world.pieces;
        beam = OdeHelper.createBody(world.space3d());
        beam.setKinematic();
        beam.setPosition(MIDDLE, MIDDLE, BAR_UP);
        for (int side : new int[] {-1, 1}) {
            wall(world, side, 0, 0, -(DEEP + THICK) / 2, WIDE + 2 * THICK, LONG + 2 * THICK, THICK);
            for (int end : new int[] {-1, 1}) {
                wall(world, side, end * (WIDE + THICK) / 2, 0, 0, THICK, LONG + 2 * THICK, DEEP);
                wall(world, side, 0, end * (LONG + THICK) / 2, 0, WIDE, THICK, DEEP);
            }
            double length = Math.hypot(FOOT_X, BAR_UP), lean = Math.atan2(FOOT_X, BAR_UP);
            for (int foot : new int[] {-1, 1}) {
                DBox leg = world.standing(LEG, LEG, length, MIDDLE + foot * FOOT_X / 2, MIDDLE + side * FOOT_Y, BAR_UP / 2);
                leg.setQuaternion(around(-foot * lean));
            }
        }
        world.standing(LEG, 2 * FOOT_Y, LEG, MIDDLE, MIDDLE, BAR_UP);
        turn();
    }

    /** One side of a basket. Its place is measured from the middle of the basket, with the opening up. */
    private void wall(World world, int side, double x, double y, double z, double lx, double ly, double lz) {
        double c = Math.cos(side * TILT), s = Math.sin(side * TILT);
        DBox box = world.box(beam, World.GOAL, lx, ly, lz, side * REACH + c * x + s * z, y, c * z - s * x);
        box.setOffsetQuaternion(around(side * TILT));
    }

    /** A turn around y. */
    private static DQuaternion around(double angle) { return new DQuaternion(Math.cos(angle / 2), 0, Math.sin(angle / 2), 0); }
    private void turn() { beam.setPosition(MIDDLE, MIDDLE, BAR_UP); beam.setQuaternion(around(-tilt)); }

    void step(double seconds) {
        if (tipping < 0) {
            inside = 0;
            boolean resting = true;
            for (DBody ball : balls) if (isInside(ball)) { inside++; resting &= !ball.isEnabled() || ball.getLinearVel().length() < 1.2; }
            fullFor = inside >= FULL && resting ? fullFor + seconds : 0;
            if (fullFor < WAIT_SECONDS) return;
            tipping = 0;
            fullFor = 0;
            for (DBody ball : balls) if (isInside(ball)) ball.enable();
        }
        tipping += seconds;
        double part = Math.min(1, tipping / TIP_SECONDS), next = open * TILT * (1 - 2 * part * part * (3 - 2 * part));
        turn();
        beam.setAngularVel(0, -(next - tilt) / seconds, 0); // so it carries the balls along
        tilt = next;
        if (part < 1) return;
        beam.setAngularVel(0, 0, 0);
        turn();
        open = -open;
        tips++;
        inside = 0;
        tipping = -1;
    }

    private boolean isInside(DBody ball) {
        beam.getPosRelPoint(ball.getPosition(), at);
        double c = Math.cos(open * TILT), s = Math.sin(open * TILT), dx = at.get0() - open * REACH;
        double x = c * dx - s * at.get2(), z = s * dx + c * at.get2();
        return Math.abs(x) < WIDE / 2 && Math.abs(at.get1()) < LONG / 2 && Math.abs(z) < DEEP / 2;
    }

    GoalState state() { return new GoalState(tilt, inside, tips); }
}
