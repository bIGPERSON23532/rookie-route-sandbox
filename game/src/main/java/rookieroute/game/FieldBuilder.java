package rookieroute.game;

import static rookieroute.game.Sizes.*;

import java.util.ArrayList;
import java.util.List;
import org.ode4j.math.DMatrix3;
import org.ode4j.math.DQuaternion;
import org.ode4j.math.DVector3;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DCapsule;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DRotation;
import org.ode4j.ode.DSpace;
import org.ode4j.ode.OdeHelper;

/** Puts what stands still on the BIOBUZZ field into the physics: the HIVES' frame and the four FLOWERS. */
public final class FieldBuilder {
    private static final int SIDES = 12;
    private static final double HALF = INSIDE / 2;

    private final DSpace space;
    private final long category;

    private FieldBuilder(DSpace space, long category) { this.space = space; this.category = category; }

    /** One space for the frame and one for each FLOWER, so that far away balls skip them quickly. */
    public static List<DSpace> build(DSpace field, long category) {
        List<DSpace> parts = new ArrayList<>();
        parts.add(part(field));
        new FieldBuilder(parts.get(0), category).frame();
        for (int i = 0; i < 4; i++) {
            parts.add(part(field));
            new FieldBuilder(parts.get(i + 1), category).flower(i);
        }
        return parts;
    }

    private static DSpace part(DSpace field) { return OdeHelper.createSimpleSpace(field); }

    /** The middle of a FLOWER: two on the blue side, then two on the red side. Turned is the way from the field to its wall. */
    public static double[] flower(int index, boolean turned) {
        double[] at = BLUE_FLOWERS[index % 2];
        double side = index < 2 ? 1 : -1;
        return turned ? new double[] {side * at[0], side * at[1], index % 2 == 0 ? (side > 0 ? 0 : Math.PI) : (side > 0 ? -Math.PI / 2 : Math.PI / 2)} : new double[] {side * at[0], side * at[1]};
    }

    private void frame() {
        for (int sx : new int[] {-1, 1}) {
            for (int sy : new int[] {-1, 1}) bar(sx * LEG_FOOT[0], sy * LEG_FOOT[1], LEG_FOOT[2], sx * LEG_TOP[0], sy * LEG_TOP[1], LEG_TOP[2], TUBE);
            box(FOOT_BAR_WIDE, FRAME_Y, FOOT_BAR_HIGH, sx * FOOT_BAR_X, 0, FOOT_BAR_HIGH / 2, null);
            box(PANEL_WIDE, 0.5, PANEL_HIGH, 0, sx * PANEL_Y, PANEL_Z, around(1, 0, 0, sx * Math.toRadians(PANEL_LEAN)));
        }
        box(TOP_BAR, TUBE, TUBE, 0, 0, TOP_BAR_Z, null);
    }

    /** A square bar from one place to another. */
    private void bar(double x1, double y1, double z1, double x2, double y2, double z2, double thick) {
        DVector3 way = new DVector3(x2 - x1, y2 - y1, z2 - z1);
        double length = way.length();
        DMatrix3 turn = new DMatrix3();
        DRotation.dRFromZAxis(turn, way);
        DBox bar = box(thick, thick, length, (x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2, null);
        bar.setRotation(turn);
    }

    private void flower(int index) {
        double[] at = flower(index, true);
        ring(at, 0, RING_LOW_TOP, LOW_HOLE / 2);
        ring(at, RING_MIDDLE_BOTTOM, RING_MIDDLE_TOP, MIDDLE_OPENING / 2);
        ring(at, RING_TOP_BOTTOM, RING_TOP_TOP, FLOWER_OPENING / 2);
        // The backstop is the half of a ring on the wall's side.
        for (int i = -2; i <= 2; i++) side(at, i * 2 * Math.PI / SIDES, RING_TOP_TOP, BACKSTOP_TOP, FLOWER_OPENING / 2, FLOWER_OPENING / 2 + 0.5);
        for (int a : new int[] {-1, 1}) for (int b : new int[] {-1, 1}) {
            double high = RING_TOP_BOTTOM - RING_MIDDLE_TOP;
            DCapsule pipe = OdeHelper.createCapsule(space, PIPE / 2 * INCH, high * INCH);
            place(pipe, turned(at, a * PIPE_AT, b * PIPE_AT, (RING_TOP_BOTTOM + RING_MIDDLE_TOP) / 2), null);
        }
        // What holds the two lower rings together, on the wall's side
        place(OdeHelper.createBox(space, INCH, 2 * INCH, (RING_MIDDLE_BOTTOM - RING_LOW_TOP) * INCH), turned(at, 2.3, 0, (RING_MIDDLE_BOTTOM + RING_LOW_TOP) / 2), around(0, 0, 1, at[2]));
    }

    private void ring(double[] at, double bottom, double top, double inside) { for (int i = 0; i < SIDES; i++) side(at, i * 2 * Math.PI / SIDES, bottom, top, inside, FLOWER_OUTSIDE / 2); }

    private void side(double[] at, double angle, double bottom, double top, double inside, double outside) {
        double middle = (inside + outside) / 2, wide = 2 * outside * Math.tan(Math.PI / SIDES);
        place(OdeHelper.createBox(space, (outside - inside) * INCH, wide * INCH, (top - bottom) * INCH), turned(at, middle * Math.cos(angle), middle * Math.sin(angle), (top + bottom) / 2), around(0, 0, 1, at[2] + angle));
    }

    private static double[] turned(double[] at, double out, double along, double z) {
        double c = Math.cos(at[2]), s = Math.sin(at[2]);
        return new double[] {at[0] + out * c - along * s, at[1] + out * s + along * c, z};
    }

    private DBox box(double lx, double ly, double lz, double x, double y, double z, DQuaternion turn) {
        DBox box = OdeHelper.createBox(space, lx * INCH, ly * INCH, lz * INCH);
        place(box, new double[] {x, y, z}, turn);
        return box;
    }

    private void place(DGeom geom, double[] inches, DQuaternion turn) {
        geom.setPosition((HALF + inches[0]) * INCH, (HALF + inches[1]) * INCH, inches[2] * INCH);
        if (turn != null) geom.setQuaternion(turn);
        geom.setCategoryBits(category);
    }

    private static DQuaternion around(double x, double y, double z, double angle) { double s = Math.sin(angle / 2); return new DQuaternion(Math.cos(angle / 2), x * s, y * s, z * s); }

    /** From the physics' metres, measured from a corner, to inches from the middle of the field. */
    public static double inches(double metres) { return metres / INCH - HALF; }
    public static double metres(double inches) { return (HALF + inches) * INCH; }
    static double[] inches(DVector3C at) { return new double[] {inches(at.get0()), inches(at.get1()), at.get2() / INCH}; }
}
