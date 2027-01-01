package rookieroute.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.paint.Material;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Transform;

/**
 * Builds the rounded shapes robots are made of. Everything of one colour becomes a single mesh, because few big
 * meshes draw much faster than many small ones. Metres; +x is forward, +y is up.
 */
final class Solid {
    static final Transform HERE = new Affine();
    private static final int CORNER_STEPS = 4;
    private static final int ROUND_STEPS = 28;

    private static final class Triangles {
        final List<Point3D> points = new ArrayList<>();
        final List<Point3D> normals = new ArrayList<>();
        final List<int[]> faces = new ArrayList<>();
    }
    /** A point on an outline that is spun round the z axis: radius, z, and its normal. */
    private record Spun(double r, double z, double nr, double nz) {}

    private final Map<String, Triangles> colours = new LinkedHashMap<>();
    private Triangles now;
    private Transform at = HERE;

    static Transform move(double x, double y, double z) { return new javafx.scene.transform.Translate(x, y, z); }
    /** Turns by this many degrees around an axis such as Rotate.Z_AXIS. */
    static Transform turn(double degrees, Point3D axis) { return new javafx.scene.transform.Rotate(degrees, axis); }
    static Transform chain(Transform... steps) {
        Affine all = new Affine();
        for (Transform step : steps) all.append(step);
        return all;
    }

    /** Later shapes are placed relative to this. */
    Solid at(Transform place) { at = place; return this; }

    Solid box(String colour, double w, double h, double d, double x, double y, double z, double radius) {
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        double r = Math.min(radius, Math.min(w, Math.min(h, d)) / 2 - 0.0002);
        Point3D half = new Point3D(w / 2 - r, h / 2 - r, d / 2 - r);
        for (int side = 0; side < 6; side++) {
            int sign = side % 2 == 0 ? 1 : -1, axis = side / 2, count = 2 * (CORNER_STEPS + 1);
            int first = now.points.size();
            for (int i = 0; i < count; i++) for (int j = 0; j < count; j++) {
                double[] corner = new double[3], lean = new double[3];
                corner[axis] = lean[axis] = sign;
                edge(corner, lean, (axis + 1) % 3, i);
                edge(corner, lean, (axis + 2) % 3, j);
                Point3D normal = new Point3D(lean[0], lean[1], lean[2]).normalize();
                add(new Point3D(x + corner[0] * half.getX() + normal.getX() * r, y + corner[1] * half.getY() + normal.getY() * r, z + corner[2] * half.getZ() + normal.getZ() * r), normal);
            }
            grid(first, count, count);
        }
        return this;
    }

    private static void edge(double[] corner, double[] lean, int axis, int step) {
        boolean low = step <= CORNER_STEPS;
        corner[axis] = low ? -1 : 1;
        double angle = low ? CORNER_STEPS - step : step - CORNER_STEPS - 1;
        lean[axis] = corner[axis] * Math.tan(Math.PI / 4 * angle / CORNER_STEPS);
    }

    /** A cylinder along z, the way every axle on the robot points. */
    Solid rod(String colour, double radius, double length, double x, double y, double z) {
        double b = Math.min(0.003, Math.min(radius, length) / 3), h = length / 2, k = Math.sqrt(0.5);
        return spin(colour, x, y, z, new Spun(0, -h, 0, -1), new Spun(radius - b, -h, 0, -1), new Spun(radius - b * 0.3, -h + b * 0.3, k, -k), new Spun(radius, -h + b, 1, 0),
                new Spun(radius, h - b, 1, 0), new Spun(radius - b * 0.3, h - b * 0.3, k, k), new Spun(radius - b, h, 0, 1), new Spun(0, h, 0, 1));
    }

    /** A rod with round ends. */
    Solid capsule(String colour, double radius, double straight, double x, double y, double z) {
        int steps = 5;
        Spun[] outline = new Spun[2 * steps + 2];
        for (int i = 0; i <= steps; i++) {
            double a = Math.PI / 2 * i / steps, c = Math.cos(a), s = Math.sin(a);
            outline[i] = new Spun(radius * s, -straight / 2 - radius * c, s, -c);
            outline[2 * steps + 1 - i] = new Spun(radius * s, straight / 2 + radius * c, s, c);
        }
        return spin(colour, x, y, z, outline);
    }

    private Solid spin(String colour, double x, double y, double z, Spun... outline) {
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        int first = now.points.size();
        for (Spun p : outline) for (int i = 0; i <= ROUND_STEPS; i++) {
            double a = 2 * Math.PI * i / ROUND_STEPS, c = Math.cos(a), s = Math.sin(a);
            add(new Point3D(x + p.r * c, y + p.r * s, z + p.z), new Point3D(p.nr * c, p.nr * s, p.nz));
        }
        grid(first, outline.length, ROUND_STEPS + 1);
        return this;
    }

    /** A ball with few corners, because there can be many of them. */
    Solid ball(String colour, double radius) {
        int steps = 11, around = 18;
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        int first = now.points.size();
        for (int i = 0; i <= steps; i++) for (int j = 0; j <= around; j++) {
            double a = Math.PI * i / steps, b = 2 * Math.PI * j / around;
            Point3D n = new Point3D(Math.sin(a) * Math.cos(b), Math.cos(a), Math.sin(a) * Math.sin(b));
            add(n.multiply(radius), n);
        }
        grid(first, steps + 1, around + 1);
        return this;
    }

    /** A flat round dot facing up. */
    Solid dot(String colour, double radius, double x, double y, double z) {
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        int first = now.points.size(), steps = 12;
        for (int i = 0; i < steps; i++) add(new Point3D(x + radius * Math.cos(2 * Math.PI * i / steps), y, z + radius * Math.sin(2 * Math.PI * i / steps)), new Point3D(0, 1, 0));
        for (int i = 1; i < steps - 1; i++) triangle(first, first + i, first + i + 1);
        return this;
    }

    /** A flat rectangle facing up. */
    Solid sheet(String colour, double w, double d, double x, double y, double z) {
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        int first = now.points.size();
        for (int i = 0; i < 4; i++) add(new Point3D(x + (i % 2 == 0 ? -w : w) / 2, y, z + (i < 2 ? -d : d) / 2), new Point3D(0, 1, 0));
        grid(first, 2, 2);
        return this;
    }

    /** A ring that stands on the floor, or a part of one: from this angle around, towards -z. */
    Solid tube(String colour, double inside, double outside, double bottom, double top, double from, double around) {
        now = colours.computeIfAbsent(colour, c -> new Triangles());
        int steps = 24;
        double[][] outline = {{inside, bottom}, {outside, bottom}, {outside, top}, {inside, top}};
        Point3D[] facing = {new Point3D(0, -1, 0), new Point3D(1, 0, 0), new Point3D(0, 1, 0), new Point3D(-1, 0, 0)};
        for (int side = 0; side < 4; side++) {
            int first = now.points.size();
            for (int end = 0; end < 2; end++) for (int i = 0; i <= steps; i++) {
                double a = from + around * i / steps, c = Math.cos(a), s = Math.sin(a), r = outline[(side + end) % 4][0];
                add(new Point3D(r * c, outline[(side + end) % 4][1], -r * s), new Point3D(facing[side].getX() * c, facing[side].getY(), -facing[side].getX() * s));
            }
            grid(first, 2, steps + 1);
        }
        return this;
    }

    private void add(Point3D point, Point3D normal) {
        now.points.add(at.transform(point));
        now.normals.add(at.deltaTransform(normal));
    }

    private void grid(int first, int rows, int columns) {
        for (int i = 0; i + 1 < rows; i++) for (int j = 0; j + 1 < columns; j++) {
            int a = first + i * columns + j, b = a + columns;
            triangle(a, b, b + 1);
            triangle(a, b + 1, a + 1);
        }
    }

    /** Adds a triangle facing the way its normals do, whichever order the corners came in. */
    private void triangle(int a, int b, int c) {
        Point3D p = now.points.get(a);
        Point3D facing = now.points.get(b).subtract(p).crossProduct(now.points.get(c).subtract(p));
        if (facing.magnitude() < 1e-12) return;
        Point3D normal = now.normals.get(a).add(now.normals.get(b)).add(now.normals.get(c));
        now.faces.add(facing.dotProduct(normal) >= 0 ? new int[] {a, b, c} : new int[] {a, c, b});
    }

    /** One mesh for each colour. */
    Group build(Function<String, Material> paint) { return build(paint, 0); }

    /** The same shape a little bigger and turned inside out, which shows as a line around the real one. */
    Group outline(Material line, double width) { return build(colour -> line, width); }

    private Group build(Function<String, Material> paint, double grow) {
        Group group = new Group();
        colours.forEach((colour, t) -> {
            TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
            float[] points = new float[t.points.size() * 3], normals = new float[points.length];
            for (int i = 0; i < t.points.size(); i++) {
                Point3D n = t.normals.get(i), p = t.points.get(i).add(n.multiply(grow));
                points[i * 3] = (float) p.getX(); points[i * 3 + 1] = (float) p.getY(); points[i * 3 + 2] = (float) p.getZ();
                normals[i * 3] = (float) n.getX(); normals[i * 3 + 1] = (float) n.getY(); normals[i * 3 + 2] = (float) n.getZ();
            }
            int[] faces = new int[t.faces.size() * 9];
            int k = 0;
            for (int[] face : t.faces) for (int corner : face) { faces[k++] = corner; faces[k++] = corner; faces[k++] = 0; }
            mesh.getPoints().setAll(points);
            mesh.getNormals().setAll(normals);
            mesh.getTexCoords().setAll(0, 0);
            mesh.getFaces().setAll(faces);
            MeshView view = new MeshView(mesh);
            view.setMaterial(paint.apply(colour));
            view.setCullFace(grow == 0 ? CullFace.BACK : CullFace.FRONT);
            group.getChildren().add(view);
        });
        return group;
    }
}
