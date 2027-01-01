package rookieroute.sim;

import ftcsim.FieldTag;
import ftcsim.Outline;
import ftcsim.RobotBridge;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import org.ode4j.math.DVector3;
import org.ode4j.math.DVector3C;
import org.ode4j.ode.DBox;
import org.ode4j.ode.DContactGeomBuffer;
import org.ode4j.ode.DGeom;
import org.ode4j.ode.DRay;
import org.ode4j.ode.DSphere;
import org.ode4j.ode.OdeHelper;
import org.opencv.core.Point;
import rookieroute.game.Photo;
import rookieroute.game.Sizes;
import rookieroute.sim.RobotSetup.Sensor;

/**
 * Works out which AprilTags and colored things a camera on the robot sees, and where. There is no picture to search: it
 * comes from where the robot is. It sees everything but the robot itself. The numbers for tags are a little off, more so from far away, as they are with a real camera.
 */
public final class Lens {
    /** How many pixels a common webcam's picture has for something as wide as it is far away. */
    private static final double FOCAL = 622, MIDDLE_X = RobotBridge.CAMERA_WIDTH / 2.0, MIDDLE_Y = RobotBridge.CAMERA_HEIGHT / 2.0;
    /** Half of what it sees, sideways and up, for something one metre ahead. */
    private static final double WIDE = MIDDLE_X / FOCAL, HIGH = MIDDLE_Y / FOCAL;
    /** How much of the height fits in the picture, in degrees. */
    public static final double VIEW = 2 * Math.toDegrees(Math.atan(HIGH));
    /** Nothing nearer than this is in the picture. */
    private static final double NEAR = 0.05;
    private static final int ROUND = 16, GOAL = 0x4D8DFF, STAND = 0x4B4E54;
    /** A tag seen from more to the side than this can't be read. */
    private static final double MOST_SLANT = Math.cos(Math.toRadians(65));
    /** Typical errors one metre away: part of the distance, radians sideways, and radians the tag seems turned. They grow with the distance. */
    private static final double FAR_ERROR = 0.003, SIDE_ERROR = 0.0006, TURN_ERROR = Math.toRadians(0.4);

    private final World world;
    private final RobotSetup setup;
    private final DRay ray = OdeHelper.createRay(null, 1);
    private final DContactGeomBuffer hit = new DContactGeomBuffer(1);

    Lens(World world, RobotSetup setup) { this.world = world; this.setup = setup; }

    /** What the camera sees now, laid out as RobotBridge.readCamera describes. The same time gives the same errors. */
    double[] look(Sensor camera, int time) {
        double[] seen = new double[RobotBridge.CAMERA_SHAPES];
        seen[0] = time;
        SensorShape at = SensorShape.of(setup, camera.device().type(), camera.place());
        DVector3 from = new DVector3();
        world.chassis.getRelPointPos(at.forward(), at.left(), at.up(), from);
        lean = Math.toRadians(at.tilted());
        double facing = world.heading() + Math.toRadians(at.turned()), ahead = Math.cos(facing), across = Math.sin(facing);
        int next = 1; // there are as many places as tags
        if (world.field != Field.BIOBUZZ) for (FieldTag tag : FieldTag.ALL) { // those are on the HIVES, and found in the picture
            double dx = tag.x + World.FIELD_SIZE / 2 - from.get0(), dy = tag.y + World.FIELD_SIZE / 2 - from.get1(), down = from.get2() - tag.z;
            double far = dx * ahead + dy * across, right = dx * across - dy * ahead;
            // The way the tag looks, and how far it is turned around the camera's down axis
            double tagX = Math.cos(Math.toRadians(tag.facing)), tagY = Math.sin(Math.toRadians(tag.facing));
            double turned = Math.atan2(-(tagX * across - tagY * ahead), -(tagX * ahead + tagY * across));
            if (far <= 0 || -(dx * tagX + dy * tagY) < MOST_SLANT * Math.sqrt(dx * dx + dy * dy + down * down)) continue;
            if (!isWhole(tag, from, far, right, down, turned)) continue;

            Random error = new Random(time * 7919L + tag.id * 104729L + camera.device().port());
            double off = 1 + FAR_ERROR * far * error.nextGaussian();
            seen[next] = tag.id;
            double c = Math.cos(lean), s = Math.sin(lean), ahead2 = far * c - down * s, down2 = down * c + far * s; // for a camera that looks up
            double turned2 = Math.atan2(Math.sin(turned), c * Math.cos(turned)), leans = Math.asin(-s * Math.cos(turned)), rolls = Math.atan2(-s * Math.sin(turned), c);
            seen[next + 1] = (right + SIDE_ERROR * far * error.nextGaussian()) * off;
            seen[next + 2] = (down2 + SIDE_ERROR * far * error.nextGaussian()) * off;
            seen[next + 3] = ahead2 * off;
            seen[next + 4] = turned2 + TURN_ERROR * far * error.nextGaussian();
            seen[next + 5] = leans + TURN_ERROR * far * error.nextGaussian();
            seen[next + 6] = rolls + TURN_ERROR * far * error.nextGaussian() / 4;
            next += RobotBridge.CAMERA_TAG_LENGTH;
        }
        return withScene(withShapes(seen, from, ahead, across), from, facing, at, time);
    }

    /** Adds everything that is needed to draw the picture, for programs that work on its pixels. */
    private double[] withScene(double[] seen, DVector3C from, double facing, SensorShape at, int time) {
        boolean biobuzz = world.field == Field.BIOBUZZ;
        double half = world.field.size / 2, inch = Sizes.INCH;
        Photo.Scene scene = new Photo.Scene(biobuzz, (from.get0() - half) / inch, (from.get1() - half) / inch, from.get2() / inch, facing, Math.toRadians(at.tilted()), world.tilt(0), world.tilt(1), time);
        for (DGeom geom : world.things()) {
            if (!geom.isEnabled() || !(geom instanceof DBox || geom instanceof DSphere)) continue;
            long sort = geom.getCategoryBits();
            DVector3C p = geom.getPosition();
            double x = (p.get0() - half) / inch, y = (p.get1() - half) / inch, z = p.get2() / inch;
            int rgb = sort == World.PIECE ? PieceColor.of(world.field, world.pieces.indexOf(geom.getBody())).rgb : sort == World.GOAL ? GOAL : STAND;
            if (geom instanceof DSphere ball) scene.ball(rgb, x, y, z, ball.getRadius() / inch);
            else if (!biobuzz && geom instanceof DBox box && (sort == World.PIECE || sort == World.GOAL || sort == World.WALL)) {
                DVector3C size = box.getLengths();
                org.ode4j.math.DQuaternionC q = box.getQuaternion();
                scene.box(rgb, x, y, z, size.get0() / 2 / inch, size.get1() / 2 / inch, size.get2() / 2 / inch, q.get0(), q.get1(), q.get2(), q.get3());
            }
        }
        double[] all = scene.write();
        int length = seen.length;
        seen = Arrays.copyOf(seen, length + 2 + all.length + all.length % 2);
        seen[length] = RobotBridge.CAMERA_SCENE;
        seen[length + 1] = (all.length + 1) / 2;
        System.arraycopy(all, 0, seen, length + 2, all.length);
        return seen;
    }

    /** Something colored: how far away its middle is, and points around it from the camera: right, down and ahead. */
    private record Thing(int color, double far, List<double[]> points) {}

    /** Adds what has a color, the farthest first, so the nearest ends up in front. */
    /** How far the camera looks up, in radians. */
    private double lean;

    private double[] withShapes(double[] seen, DVector3C from, double ahead, double across) {
        List<Thing> things = new ArrayList<>();
        for (DGeom geom : world.things()) {
            if (!geom.isEnabled()) continue; // a ball in the robot
            long sort = geom.getCategoryBits();
            int piece = sort == World.PIECE ? world.pieces.indexOf(geom.getBody()) : -1;
            boolean stand = sort == World.WALL && geom instanceof DBox box && Math.max(box.getLengths().get0(), Math.max(box.getLengths().get1(), box.getLengths().get2())) < 1; // not the field's walls
            if (piece < 0 && sort != World.GOAL && !stand) continue;
            double[] middle = fromCamera(geom.getPosition(), from, ahead, across);
            double far = Math.sqrt(middle[0] * middle[0] + middle[1] * middle[1] + middle[2] * middle[2]);
            things.add(new Thing(piece >= 0 ? PieceColor.of(world.field, piece).rgb : stand || world.field == Field.BIOBUZZ ? STAND : GOAL, far, geom instanceof DSphere ball ? edge(middle, far, ball.getRadius()) : corners((DBox) geom, from, ahead, across)));
        }
        things.sort(Comparator.comparingDouble(t -> -t.far));
        for (Thing thing : things) {
            double[] outline = outline(thing.points);
            if (outline == null) continue;
            int at = seen.length;
            seen = Arrays.copyOf(seen, at + 2 + outline.length);
            seen[at] = thing.color;
            seen[at + 1] = outline.length / 2;
            System.arraycopy(outline, 0, seen, at + 2, outline.length);
        }
        return seen;
    }

    private double[] fromCamera(DVector3C at, DVector3C from, double ahead, double across) {
        double dx = at.get0() - from.get0(), dy = at.get1() - from.get1();
        double far = dx * ahead + dy * across, down = from.get2() - at.get2(), c = Math.cos(lean), s = Math.sin(lean);
        return new double[] {dx * across - dy * ahead, down * c + far * s, far * c - down * s};
    }

    /** The edge of a ball that the camera sees: a circle a little nearer than its middle. */
    private static List<double[]> edge(double[] middle, double far, double radius) {
        List<double[]> points = new ArrayList<>();
        if (far <= radius) return points;
        double part = 1 - radius * radius / (far * far), wide = radius * Math.sqrt(part);
        double[] way = {middle[0] / far, middle[1] / far, middle[2] / far};
        // Two ways to the side that are square to the way to the ball, and to each other
        double flat = Math.hypot(way[0], way[2]);
        double[] right = {way[2] / flat, 0, -way[0] / flat}, down = {way[1] * right[2], way[2] * right[0] - way[0] * right[2], -way[1] * right[0]};
        for (int i = 0; i < ROUND; i++) {
            double c = wide * Math.cos(2 * Math.PI * i / ROUND), s = wide * Math.sin(2 * Math.PI * i / ROUND);
            double[] point = new double[3];
            for (int axis = 0; axis < 3; axis++) point[axis] = middle[axis] * part + c * right[axis] + s * down[axis];
            if (point[2] >= NEAR) points.add(point);
        }
        return points;
    }

    /** A box's corners, and where its edges come too near to the camera. */
    private List<double[]> corners(DBox box, DVector3C from, double ahead, double across) {
        double[][] all = new double[8][];
        DVector3 at = new DVector3();
        DVector3C size = box.getLengths();
        for (int i = 0; i < 8; i++) {
            box.getRelPointPos(size.get0() * ((i & 1) - 0.5), size.get1() * ((i >> 1 & 1) - 0.5), size.get2() * ((i >> 2 & 1) - 0.5), at);
            all[i] = fromCamera(at, from, ahead, across);
        }
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            if (all[i][2] >= NEAR) points.add(all[i]);
            for (int axis = 1; axis < 8; axis <<= 1) {
                double[] a = all[i], b = all[i | axis];
                if ((i & axis) != 0 || a[2] < NEAR == b[2] < NEAR) continue;
                double part = (NEAR - a[2]) / (b[2] - a[2]);
                points.add(new double[] {a[0] + part * (b[0] - a[0]), a[1] + part * (b[1] - a[1]), NEAR});
            }
        }
        return points;
    }

    /** The line around the points in the picture: x and y of each corner. Null if none of it is in the picture. */
    private static double[] outline(List<double[]> points) {
        if (points.size() < 3) return null;
        Point[] flat = new Point[points.size()];
        double left = Double.MAX_VALUE, right = -Double.MAX_VALUE, top = Double.MAX_VALUE, bottom = -Double.MAX_VALUE;
        for (int i = 0; i < flat.length; i++) {
            double[] p = points.get(i);
            flat[i] = new Point(MIDDLE_X + FOCAL * p[0] / p[2], MIDDLE_Y + FOCAL * p[1] / p[2]);
            left = Math.min(left, flat[i].x);
            right = Math.max(right, flat[i].x);
            top = Math.min(top, flat[i].y);
            bottom = Math.max(bottom, flat[i].y);
        }
        if (right < 0 || bottom < 0 || left > RobotBridge.CAMERA_WIDTH || top > RobotBridge.CAMERA_HEIGHT) return null;
        Point[] around = Outline.around(flat);
        double[] line = new double[2 * around.length];
        for (int i = 0; i < around.length; i++) { line[2 * i] = around[i].x; line[2 * i + 1] = around[i].y; }
        return line;
    }

    /** True if all of the tag is inside the picture with nothing in front of it. */
    private boolean isWhole(FieldTag tag, DVector3C from, double far, double right, double down, double turned) {
        double half = tag.metres() / 2;
        for (int side = -1; side <= 1; side++) for (int up = -1; up <= 1; up += 2) {
            double x = right + side * half * Math.cos(turned), y = down + up * half, z = far - side * half * Math.sin(turned);
            double z2 = z * Math.cos(lean) - y * Math.sin(lean), y2 = y * Math.cos(lean) + z * Math.sin(lean);
            if (z2 <= 0 || Math.abs(x) > WIDE * z2 || Math.abs(y2) > HIGH * z2) return false;
            // The same point on the field: along the wall, which is to the left of the way the tag looks
            double along = Math.toRadians(tag.facing) + Math.PI / 2;
            if (isHidden(from, tag.x + World.FIELD_SIZE / 2 + side * half * Math.cos(along), tag.y + World.FIELD_SIZE / 2 + side * half * Math.sin(along), tag.z - up * half)) return false;
        }
        return true;
    }

    private boolean isHidden(DVector3C from, double x, double y, double z) {
        double dx = x - from.get0(), dy = y - from.get1(), dz = z - from.get2();
        ray.setLength(Math.sqrt(dx * dx + dy * dy + dz * dz) - 0.005);
        ray.set(from.get0(), from.get1(), from.get2(), dx, dy, dz);
        for (DGeom thing : world.things()) {
            if (thing.isEnabled() && (thing.getCategoryBits() & (World.WALL | World.PIECE | World.GOAL)) != 0 && OdeHelper.collide(ray, thing, 1, hit) > 0) return true;
        }
        return false;
    }
}
