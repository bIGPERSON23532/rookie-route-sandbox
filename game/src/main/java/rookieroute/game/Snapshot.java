package rookieroute.game;

import static rookieroute.game.Sizes.*;

/**
 * What scoring needs to know about one moment. Inches from the middle of the field. The pieces are in Staging's order,
 * and cells says which CELL each is in: 1 away from the audience, -1 towards it. Corners are the robot's four on the floor.
 */
public record Snapshot(double[][] pieces, int[] cells, boolean[] waiting, double[][] corners, int[] raised) {

    /** Which FLOWER this ball scores in, or -1: at least partly between the middle and the top ring. */
    public static int flower(double[] at, double radius) {
        if (at[2] + radius <= RING_MIDDLE_TOP || at[2] - radius >= RING_TOP_BOTTOM) return -1;
        for (int i = 0; i < 4; i++) { double[] f = FieldBuilder.flower(i, false); if (Math.hypot(at[0] - f[0], at[1] - f[1]) < FLOWER_OPENING / 2) return i; }
        return -1;
    }

    /** Whether a ball on the floor is at least partly over this zone, which is given for blue. */
    static boolean inZone(double[] at, double radius, double[] zone, Alliance a) {
        double dx = Math.max(0, Math.abs(at[0] - a.side * zone[0]) - zone[2] / 2), dy = Math.max(0, Math.abs(at[1] - a.side * zone[1]) - zone[3] / 2);
        return Math.hypot(dx, dy) < radius && at[2] < radius + 2;
    }

    public boolean touchesWall() { for (double[] c : corners) if (Math.max(Math.abs(c[0]), Math.abs(c[1])) > INSIDE / 2 - 0.15) return true; return false; }

    /** Whether any part of the robot is over this alliance's LOADING ZONE. */
    public boolean isParked(Alliance a) { return overlaps(corners, a.side * BLUE_LOADING[0], a.side * BLUE_LOADING[1], BLUE_LOADING[2] / 2, BLUE_LOADING[3] / 2); }

    /** Two rectangles overlap unless one of their sides has all of the other behind it. */
    static boolean overlaps(double[][] corners, double x, double y, double halfX, double halfY) {
        double[][] zone = {{x - halfX, y - halfY}, {x + halfX, y - halfY}, {x + halfX, y + halfY}, {x - halfX, y + halfY}};
        for (double[][] shape : new double[][][] {corners, zone}) for (int i = 0; i < 4; i++) {
            double nx = shape[(i + 1) % 4][1] - shape[i][1], ny = shape[i][0] - shape[(i + 1) % 4][0];
            double[] a = spread(corners, nx, ny), b = spread(zone, nx, ny);
            if (a[1] <= b[0] || b[1] <= a[0]) return false;
        }
        return true;
    }
    private static double[] spread(double[][] shape, double nx, double ny) {
        double least = Double.MAX_VALUE, most = -Double.MAX_VALUE;
        for (double[] c : shape) { double far = c[0] * nx + c[1] * ny; least = Math.min(least, far); most = Math.max(most, far); }
        return new double[] {least, most};
    }
}
