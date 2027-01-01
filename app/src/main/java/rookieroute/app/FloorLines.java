package rookieroute.app;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;

/** Lines and shapes on the floor: what a program drew, in inches, from Pedro Pathing or FTC Dashboard. */
final class FloorLines {
    private static final double INCH = 0.0254, THICK = 0.012;
    /** So that a program that draws too much can't stop the window. */
    private static final int MOST = 6000;
    private final double size;
    private final Look look;
    private final Map<Color, List<float[]>> triangles = new LinkedHashMap<>();
    private int count;

    FloorLines(double size, Look look) { this.size = size; this.look = look; }

    /** Pedro counts from the red corner at the audience, and its field is 144 inches wide. */
    void pedro(double[] path, double[] pose) {
        double[] x = new double[path.length / 2], y = new double[path.length / 2];
        for (int i = 0; i < x.length; i++) { x[i] = (path[2 * i] - 72) * INCH; y[i] = (path[2 * i + 1] - 72) * INCH; }
        Color blue = look.goal;
        line(blue, THICK, x, y, false);
        if (pose.length < 3) return;
        double px = (pose[0] - 72) * INCH, py = (pose[1] - 72) * INCH;
        circle(blue, px, py, 0.23, false);
        line(blue, THICK, new double[] {px, px + 0.23 * Math.cos(pose[2])}, new double[] {py, py + 0.23 * Math.sin(pose[2])}, false);
    }

    /** Dashboard has x away from the audience and y to the left, from the middle. */
    void dashboard(String operations) {
        Color stroke = Color.BLACK, fill = Color.BLACK;
        double thick = THICK, alpha = 1, turned = 0, dx = 0, dy = 0, sx = 1, sy = 1;
        for (String operation : operations.split("\n")) {
            String[] words = operation.split(" ");
            try {
                if (words[0].equals("setStroke")) { stroke = Color.web(words[1]); continue; }
                if (words[0].equals("setFill")) { fill = Color.web(words[1]); continue; }
                double[] n = new double[words.length - 1];
                for (int i = 0; i < n.length; i++) { n[i] = Double.parseDouble(words[i + 1]); if (!Double.isFinite(n[i])) throw new IllegalArgumentException(); }
                switch (words[0]) {
                    case "setStrokeWidth" -> { thick = Math.max(0.006, Math.min(0.1, n[0] * THICK)); continue; }
                    case "setAlpha" -> { alpha = Math.max(0, Math.min(1, n[0])); continue; }
                    case "setRotation" -> { turned = n[0]; continue; }
                    case "setTranslation" -> { dx = n[0]; dy = n[1]; continue; }
                    case "setScale" -> { sx = n[0]; sy = n[1]; continue; }
                    default -> { }
                }
                Color line = stroke.deriveColor(0, 1, 1, alpha), inside = fill.deriveColor(0, 1, 1, alpha);
                double[] x, y;
                switch (words[0]) {
                    case "strokeCircle", "fillCircle" -> { x = new double[28]; y = new double[28]; for (int i = 0; i < 28; i++) { x[i] = n[0] + n[2] * Math.cos(i * Math.PI / 14); y[i] = n[1] + n[2] * Math.sin(i * Math.PI / 14); } }
                    case "strokeLine" -> { x = new double[] {n[0], n[2]}; y = new double[] {n[1], n[3]}; }
                    case "strokeRect", "fillRect" -> { x = new double[] {n[0], n[0] + n[2], n[0] + n[2], n[0]}; y = new double[] {n[1], n[1], n[1] + n[3], n[1] + n[3]}; }
                    case "strokePolygon", "fillPolygon", "strokePolyline" -> { x = new double[n.length / 2]; y = new double[n.length / 2]; for (int i = 0; i < x.length; i++) { x[i] = n[2 * i]; y[i] = n[2 * i + 1]; } }
                    default -> { continue; }
                }
                double c = Math.cos(turned), s = Math.sin(turned);
                double[] fx = new double[x.length], fy = new double[x.length];
                for (int i = 0; i < x.length; i++) { double a = x[i] * sx, b = y[i] * sy, ix = a * c - b * s + dx, iy = a * s + b * c + dy; fx[i] = -iy * INCH; fy[i] = ix * INCH; }
                if (words[0].startsWith("fill")) for (int i = 2; i < fx.length; i++) triangle(inside, fx[0], fy[0], fx[i - 1], fy[i - 1], fx[i], fy[i]);
                else line(line, thick, fx, fy, !words[0].equals("strokeLine") && !words[0].equals("strokePolyline"));
            } catch (IllegalArgumentException | IndexOutOfBoundsException bad) { /* this one is left out */ }
        }
    }

    private void circle(Color color, double x, double y, double r, boolean filled) {
        double[] xs = new double[28], ys = new double[28];
        for (int i = 0; i < 28; i++) { xs[i] = x + r * Math.cos(i * Math.PI / 14); ys[i] = y + r * Math.sin(i * Math.PI / 14); }
        line(color, THICK, xs, ys, !filled);
    }
    private void line(Color color, double thick, double[] x, double[] y, boolean closed) {
        for (int i = 0; i < (closed ? x.length : x.length - 1); i++) {
            int j = (i + 1) % x.length;
            double wx = x[j] - x[i], wy = y[j] - y[i], far = Math.hypot(wx, wy);
            if (far < 1e-6) continue;
            double nx = -wy / far * thick / 2, ny = wx / far * thick / 2, ex = wx / far * thick / 2, ey = wy / far * thick / 2; // a little longer, so corners are closed
            double ax = x[i] - ex, ay = y[i] - ey, bx = x[j] + ex, by = y[j] + ey;
            triangle(color, ax + nx, ay + ny, ax - nx, ay - ny, bx - nx, by - ny);
            triangle(color, ax + nx, ay + ny, bx - nx, by - ny, bx + nx, by + ny);
        }
    }
    private void triangle(Color color, double... xy) {
        if (++count > MOST) return;
        float[] at = new float[6];
        for (int i = 0; i < 6; i++) at[i] = (float) Math.max(-size / 2, Math.min(size / 2, xy[i]));
        triangles.computeIfAbsent(color, c -> new ArrayList<>()).add(at);
    }

    List<Node> build() {
        List<Node> all = new ArrayList<>();
        int layer = 0;
        for (Map.Entry<Color, List<float[]>> each : triangles.entrySet()) {
            TriangleMesh mesh = new TriangleMesh();
            mesh.getTexCoords().setAll(0, 0);
            float up = 0.004f + 0.0004f * Math.min(8, layer++);
            float[] points = new float[each.getValue().size() * 9];
            int[] faces = new int[each.getValue().size() * 6];
            int p = 0, f = 0;
            for (float[] t : each.getValue()) for (int i = 0; i < 3; i++) { faces[f] = p / 3; f += 2; points[p++] = t[2 * i]; points[p++] = up; points[p++] = -t[2 * i + 1]; }
            mesh.getPoints().setAll(points);
            mesh.getFaces().setAll(faces);
            MeshView view = new MeshView(mesh);
            view.setMaterial(Paint3D.unlit(each.getKey()));
            view.setCullFace(CullFace.NONE);
            all.add(view);
        }
        return all;
    }
}
