package rookieroute.game;

import org.ode4j.math.DMatrix3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DMass;
import org.ode4j.ode.DSpace;
import org.ode4j.ode.DSphere;
import org.ode4j.ode.DWorld;
import org.ode4j.ode.OdeHelper;

/** POLLEN and NECTAR for the physics: hollow balls, which start to roll less easily than solid ones. */
public final class Balls {
    private Balls() {}

    public static DBody add(DWorld world, DSpace space, Piece piece, Estimates e, long category, double x, double y, double z) {
        double radius = piece.inches / 2 * Sizes.INCH, kilograms = (piece == Piece.POLLEN ? e.pollenGrams() : e.nectarGrams()) / 1000;
        DMass mass = OdeHelper.createMass();
        mass.setSphereTotal(kilograms, radius);
        double round = 2 / 3.0 * kilograms * radius * radius;
        DMatrix3 inertia = new DMatrix3();
        inertia.set00(round); inertia.set11(round); inertia.set22(round);
        mass.setI(inertia);
        DBody ball = OdeHelper.createBody(world);
        ball.setMass(mass);
        ball.setPosition(x, y, z);
        ball.setAngularDamping(e.ballRoll());
        DSphere shape = OdeHelper.createSphere(space, radius);
        shape.setBody(ball);
        shape.setCategoryBits(category);
        return ball;
    }
}
