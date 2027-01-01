package rookieroute.sim;

import org.ode4j.math.DVector3;
import org.ode4j.ode.DBody;
import org.ode4j.ode.DContactGeomBuffer;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DRay;
import org.ode4j.ode.OdeHelper;
import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Sensor;

/**
 * Works out what the added sensors read. They see walls, blocks, balls and the goal, but not the robot itself.
 * Distances are like a REV 2m Distance Sensor's, and colors like a REV Color Sensor V3's.
 */
final class Eyes {
    /** The farthest a distance sensor sees, and what it says when nothing is that near. */
    static final double FARTHEST = 2, NOTHING = 8.19;
    /** The farthest distance a color sensor gives: 6 inches. */
    static final double COLOR_FARTHEST = 0.1524;
    /** How wide a distance sensor looks: straight ahead and to both sides. */
    private static final double[] WIDTH = {0, Math.toRadians(-5), Math.toRadians(5), Math.toRadians(-10), Math.toRadians(10)};
    /** A button goes in this far. */
    private static final double BUTTON = 0.008;
    private static final double[] BUTTON_ACROSS = {0, -0.015, 0.015};
    private static final double ARM_DOWN = Math.toRadians(1);
    /** Looking starts this far inside the robot, so things that touch it are seen too. */
    private static final double INSIDE = 0.03;
    /** The room light a color sensor always sees, the light from a white thing up close, and how far away half of it comes back. */
    private static final double ROOM_LIGHT = 40, BRIGHT = 2600, FADES = 0.025;
    private static final double[] GREY = {0.25, 0.25, 0.25};

    private final World world;
    private final RobotSetup setup;
    private final DRay ray = OdeHelper.createRay(null, 1);
    private final DContactGeomBuffer hit = new DContactGeomBuffer(1);
    private final DVector3 from = new DVector3(), way = new DVector3();
    /** What the last look ended on, or null. */
    private DGeom seen;

    Eyes(World world, RobotSetup setup) { this.world = world; this.setup = setup; }

    double[] read(Sensor sensor) {
        return switch (sensor.device().type()) {
            case DISTANCE -> new double[] {distance(sensor)};
            case TOUCH -> new double[] {isTouched(sensor) ? 1 : 0};
            case COLOR -> color(sensor);
            default -> new double[0];
        };
    }

    private double distance(Sensor sensor) {
        double nearest = NOTHING;
        for (double angle : WIDTH) nearest = Math.min(nearest, look(sensor, 0, angle, FARTHEST));
        return Math.round(nearest * 1000) / 1000.0;
    }

    private boolean isTouched(Sensor sensor) {
        if (sensor.place() == Place.ARM_DOWN) return world.armRaised() < ARM_DOWN;
        for (double across : BUTTON_ACROSS) if (look(sensor, across, 0, BUTTON) <= BUTTON) return true;
        return false;
    }

    private double[] color(Sensor sensor) {
        double away;
        double[] light = GREY;
        if (sensor.place() == Place.NEXT_BALL) {
            away = world.nextBallAway();
            if (away < NOTHING) light = PieceColor.of(world.field, world.nextBall()).light;
        } else {
            away = look(sensor, 0, 0, COLOR_FARTHEST);
            int piece = seen == null ? -1 : world.pieces.indexOf(seen.getBody());
            if (piece >= 0) light = PieceColor.of(world.field, piece).light;
        }
        double[] read = new double[4];
        double back = away >= NOTHING ? 0 : BRIGHT / (1 + away * away / (FADES * FADES));
        for (int i = 0; i < 3; i++) read[i] = Math.round(ROOM_LIGHT + back * light[i]);
        read[3] = Math.min(away, COLOR_FARTHEST);
        return read;
    }

    /** How far away the nearest thing is, or NOTHING if there is none within reach. */
    private double look(Sensor sensor, double across, double angle, double reach) {
        SensorShape at = SensorShape.of(setup, sensor.device().type(), sensor.place());
        DBody body = sensor.place() == Place.CLAW ? world.claw() : world.chassis;
        double inside = sensor.place() == Place.CLAW ? 0 : INSIDE, facing = Math.toRadians(at.turned());
        double fx = Math.cos(facing), fy = Math.sin(facing);
        body.getRelPointPos(at.forward() - fx * inside - fy * across, at.left() - fy * inside + fx * across, at.up(), from);
        body.vectorToWorld(Math.cos(facing + angle), Math.sin(facing + angle), 0, way);
        ray.setLength(reach + inside);
        ray.set(from.get0(), from.get1(), from.get2(), way.get0(), way.get1(), way.get2());
        seen = null;
        double nearest = Double.MAX_VALUE;
        for (DGeom thing : world.things()) {
            if (!thing.isEnabled() || (thing.getCategoryBits() & (World.WALL | World.PIECE | World.GOAL)) == 0) continue;
            if (OdeHelper.collide(ray, thing, 1, hit) == 0 || hit.get(0).depth >= nearest) continue;
            nearest = hit.get(0).depth;
            seen = thing;
        }
        return seen == null ? NOTHING : Math.max(0, nearest - inside);
    }
}
