package rookieroute.game;

import static rookieroute.game.Sizes.*;

import org.ode4j.math.DMatrix3;
import org.ode4j.math.DQuaternion;
import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DHingeJoint;
import org.ode4j.ode.DMass;
import org.ode4j.ode.DSpace;
import org.ode4j.ode.DWorld;
import org.ode4j.ode.OdeHelper;

/**
 * A HIVE: two CELLS on one beam that swings on its pivot. Its weight is a little above the pivot, so it rests against
 * a stop on either side until the balls in the raised CELL outweigh that. Nothing here counts balls; they push.
 */
public final class Hive {
    /** Thicker than the real plastic, outwards, so that a fast ball can't pass through. */
    private static final double THICK = 0.03;
    private static final double REST = Math.toRadians(TILT), NEAR_REST = Math.toRadians(2);

    public final Alliance alliance;
    public final DBody body;
    private final DHingeJoint pivot;
    private final double drag, damper, damperFrom;
    /** The side that was raised when it last rested: 1 for the one away from the audience, -1 for the audience's. */
    private int raised;
    private int tips;
    private final DVector3 at = new DVector3();

    public Hive(DWorld world, DSpace space, Alliance alliance, Estimates e, long category) {
        this.alliance = alliance;
        raised = alliance == Alliance.BLUE ? 1 : -1;
        drag = e.hiveDrag();
        damper = e.damperDrag();
        damperFrom = REST - Math.toRadians(e.damperDegrees());
        double half = INSIDE / 2 * INCH, x = half + alliance.side * HIVE_X * INCH, z = PIVOT_Z * INCH;
        body = OdeHelper.createBody(world);
        // ODE wants the weight in the middle of a body, so the shapes are moved down instead.
        double above = e.hiveHold() / e.hiveGrams() / Math.sin(REST) * INCH;
        DMass mass = OdeHelper.createMass();
        mass.setBoxTotal(e.hiveGrams() / 1000, 0.5, 1, 0.3);
        DMatrix3 inertia = new DMatrix3();
        inertia.set00(e.hiveInertia()); inertia.set11(e.hiveInertia() / 3); inertia.set22(e.hiveInertia());
        mass.setI(inertia);
        body.setMass(mass);
        for (int side : new int[] {-1, 1}) {
            double middle = side * (CELL_BACK + CELL_MOUTH) / 2 * INCH, deep = CELL_DEEP * INCH, wide = CELL_WIDE * INCH;
            plate(space, category, 0, middle, CELL_FLOOR * INCH - THICK / 2 - above, wide + 2 * THICK, deep, THICK, 0);
            double sides = (CELL_EAVES - CELL_FLOOR) * INCH;
            for (int end : new int[] {-1, 1}) plate(space, category, end * (wide + THICK) / 2, middle, CELL_FLOOR * INCH + sides / 2 - above, THICK, deep, sides, 0);
            plate(space, category, 0, side * (CELL_BACK * INCH - THICK / 2), (CELL_FLOOR + CELL_RIDGE) / 2 * INCH - above, wide, THICK, (CELL_RIDGE - CELL_FLOOR) * INCH, 0);
            double rise = (CELL_RIDGE - CELL_EAVES) * INCH, run = wide / 2, slope = Math.atan2(rise, run), length = Math.hypot(rise, run);
            for (int end : new int[] {-1, 1}) { // the roof
                double nx = end * Math.sin(slope), nz = Math.cos(slope);
                plate(space, category, end * run / 2 + nx * THICK / 2, middle, CELL_EAVES * INCH + rise / 2 + nz * THICK / 2 - above, length, deep, THICK, end * slope);
            }
        }
        double tilt = raised * REST;
        body.setQuaternion(new DQuaternion(Math.cos(tilt / 2), Math.sin(tilt / 2), 0, 0));
        body.setPosition(x, half - Math.sin(tilt) * above, z + Math.cos(tilt) * above);
        pivot = OdeHelper.createHingeJoint(world);
        pivot.attach(body, null);
        pivot.setAnchor(x, half, z);
        pivot.setAxis(1, 0, 0);
        // A joint's angle is 0 where it was made.
        start = tilt;
        pivot.setParamLoStop(Math.min(-REST, REST) - start);
        pivot.setParamHiStop(REST - start);
        pivot.setParamBounce(0);
    }
    private final double start;

    private void plate(DSpace space, long category, double x, double y, double z, double lx, double ly, double lz, double turned) {
        DBox box = OdeHelper.createBox(space, lx, ly, lz);
        box.setBody(body);
        box.setOffsetPosition(x, y, z);
        if (turned != 0) box.setOffsetQuaternion(new DQuaternion(Math.cos(turned / 2), 0, Math.sin(turned / 2), 0));
        box.setCategoryBits(category);
    }

    /** Call before each physics step. */
    public void push() {
        double tilt = tilt(), speed = pivot.getAngleRate();
        boolean slowing = Math.abs(tilt) > damperFrom && tilt * speed > 0; // only on the way into a stop
        pivot.addTorque(-(drag + (slowing ? damper : 0)) * speed);
    }

    /** Call after the physics has moved. */
    public void read() {
        double tilt = tilt();
        if (-raised * tilt > REST - NEAR_REST) { raised = -raised; tips++; }
    }

    /** Radians. Above 0 the CELL away from the audience is raised. */
    public double tilt() { return start + pivot.getAngle(); }
    public int raised() { return raised; }
    public int tips() { return tips; }
    public boolean isResting() { return Math.abs(tilt()) > REST - NEAR_REST && Math.abs(pivot.getAngleRate()) < 0.05; }

    /** Which CELL this place is in: 1 away from the audience, -1 towards it, 0 if neither. */
    public int cellOf(org.ode4j.math.DVector3C place) {
        pivot.getAnchor(at);
        double dy = place.get1() - at.get1(), dz = place.get2() - at.get2(), dx = Math.abs(place.get0() - at.get0()) / INCH, c = Math.cos(tilt()), s = Math.sin(tilt());
        double out = (c * dy + s * dz) / INCH, up = (c * dz - s * dy) / INCH;
        double roof = CELL_RIDGE - (CELL_RIDGE - CELL_EAVES) * dx / (CELL_WIDE / 2);
        if (dx > CELL_WIDE / 2 || up < CELL_FLOOR || up > roof || Math.abs(out) < CELL_BACK || Math.abs(out) > CELL_MOUTH) return 0;
        return out > 0 ? 1 : -1;
    }

    /** A place in the raised CELL, in inches across, out from the back wall and up from the floor of it. */
    public DVector3 inRaised(double across, double out, double up) {
        double y = raised * (CELL_BACK + out) * INCH, z = (CELL_FLOOR + up) * INCH, c = Math.cos(tilt()), s = Math.sin(tilt());
        pivot.getAnchor(at);
        return new DVector3(at.get0() + across * INCH, at.get1() + c * y - s * z, at.get2() + s * y + c * z);
    }
}
