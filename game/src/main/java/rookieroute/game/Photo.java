package rookieroute.game;

import static rookieroute.game.Sizes.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * What a robot's camera takes a picture of, pixel by pixel. It draws in plain Java, without a window or a graphics card,
 * so it works in the process that runs student code and in many runs at once, and the same moment gives the same picture.
 * Colors are light on a grey floor, as under a hall's lamps.
 */
public final class Photo {
    /** How many pixels a common webcam's picture has for something as wide as it is far away, in a picture 640 wide. */
    public static final double FOCAL = 622, FOCAL_WIDTH = 640;

    /** Everything that moves, and the camera. Places are in inches from the middle of the field, angles in radians. */
    public static final class Scene {
        /** What one piece or box takes up: kind, color, place, half sizes (or radius) and how it is turned. */
        static final int HEAD = 9, EACH = 12;
        private double[] all = new double[HEAD + 64 * EACH];
        private int length = HEAD;

        public Scene(boolean biobuzz, double x, double y, double z, double yaw, double pitch, double redTilt, double blueTilt, int time) {
            double[] head = {biobuzz ? 1 : 0, x, y, z, yaw, pitch, redTilt, blueTilt, time};
            System.arraycopy(head, 0, all, 0, HEAD);
        }
        private Scene(double[] all) { this.all = all; length = all.length; }
        public static Scene read(double[] all) { return new Scene(all); }
        public double[] write() { return Arrays.copyOf(all, length); }

        public void ball(int rgb, double x, double y, double z, double radius) { add(0, rgb, x, y, z, radius, 0, 0, 1, 0, 0, 0); }
        public void box(int rgb, double x, double y, double z, double halfX, double halfY, double halfZ, double qw, double qx, double qy, double qz) { add(1, rgb, x, y, z, halfX, halfY, halfZ, qw, qx, qy, qz); }
        /** An upright AprilTag of the older fields can't be drawn here; they give their tags another way. */
        private void add(double... one) {
            if (length + EACH > all.length) all = Arrays.copyOf(all, 2 * all.length);
            System.arraycopy(one, 0, all, length, EACH);
            length += EACH;
        }
    }

    private static final int TILE_COLOR = 0x74777B, SEAM = 0x5B5E62, WALL = 0xB9BCC0, ROOM_LOW = 0xA9A49C, ROOM_HIGH = 0xD9D6D0;
    private static final int RED = 0xC9302C, BLUE = 0x1F5FBF, METAL = 0xB4B7BB, PLASTIC = 0xE4E4E2, PIPE_COLOR = 0x3A3C40;
    private static final double NEAR = 1.5;
    /** The lamps are above, a little to one side. */
    private static final double[] LAMP = {0.28, -0.36, 0.89};

    /** Four corners each, with a color, a direction it faces, and how clear it is. Group 0 stands still, 1 and 2 are the HIVES. */
    private record Face(double[][] corners, double[] normal, int rgb, double solid, int group) {}
    private static final List<Face> FIELD = field();

    public final int width, height;
    private final double focal;
    private final int[] pixels;
    /** 1 / distance ahead, so nearer is more. */
    private final float[] depth;
    private final double[] at = new double[3], ahead = new double[3], right = new double[3], down = new double[3];

    public Photo(int width, int height) {
        this.width = width;
        this.height = height;
        focal = FOCAL * width / FOCAL_WIDTH;
        pixels = new int[width * height];
        depth = new float[width * height];
    }

    /** Takes the picture: red, green and blue of each pixel as 0xRRGGBB, row by row. The next one uses the same array. */
    public int[] take(Scene scene) {
        double[] s = scene.all;
        boolean biobuzz = s[0] == 1;
        at[0] = s[1]; at[1] = s[2]; at[2] = s[3];
        double cy = Math.cos(s[4]), sy = Math.sin(s[4]), cp = Math.cos(s[5]), sp = Math.sin(s[5]);
        set(ahead, cp * cy, cp * sy, sp);
        set(right, sy, -cy, 0);
        set(down, sp * cy, sp * sy, -cp);
        floor(biobuzz);
        double[] tilts = {0, s[6], s[7]};
        if (biobuzz) for (Face f : FIELD) if (f.solid == 1) face(f, tilts[f.group]);
        for (int i = Scene.HEAD; i + Scene.EACH <= scene.length; i += Scene.EACH) if (s[i] == 0) ball((int) s[i + 1], s[i + 2], s[i + 3], s[i + 4], s[i + 5]); else box(s, i);
        if (biobuzz) {
            for (Alliance a : Alliance.values()) for (int end : new int[] {-1, 1}) for (int i = 0; i < 4; i++) tag(a, end, i, tilts[1 + a.ordinal()]);
            for (Face f : FIELD) if (f.solid < 1) face(f, tilts[f.group]);
        }
        grain((int) s[8]);
        return pixels;
    }

    private static void set(double[] to, double x, double y, double z) { to[0] = x; to[1] = y; to[2] = z; }

    /** The floor with its tiles and tape, and the room behind it. */
    private void floor(boolean biobuzz) {
        double half = INSIDE / 2;
        for (int row = 0, i = 0; row < height; row++) {
            double v = (row + 0.5 - height / 2.0) / focal;
            for (int column = 0; column < width; column++, i++) {
                double u = (column + 0.5 - width / 2.0) / focal;
                double dz = ahead[2] + u * right[2] + v * down[2];
                if (dz < -1e-4) {
                    double far = -at[2] / dz, x = at[0] + far * (ahead[0] + u * right[0] + v * down[0]), y = at[1] + far * (ahead[1] + u * right[1] + v * down[1]);
                    if (Math.abs(x) < half && Math.abs(y) < half) { pixels[i] = ground(x, y, biobuzz); depth[i] = (float) (1 / far); continue; }
                }
                pixels[i] = mix(ROOM_LOW, ROOM_HIGH, Math.min(1, Math.max(0, 0.35 + dz)));
                depth[i] = 0;
            }
        }
    }

    private static int ground(double x, double y, boolean biobuzz) {
        if (biobuzz) {
            if (tape(x, y, BLUE_GARDEN) || tape(x, y, BLUE_LOADING)) return BLUE;
            if (tape(-x, -y, BLUE_GARDEN) || tape(-x, -y, BLUE_LOADING)) return RED;
        }
        double a = Math.abs(x / TILE - Math.rint(x / TILE)), b = Math.abs(y / TILE - Math.rint(y / TILE));
        return a < 0.006 || b < 0.006 ? SEAM : TILE_COLOR;
    }
    private static boolean tape(double x, double y, double[] zone) {
        double a = Math.abs(x - zone[0]), b = Math.abs(y - zone[1]);
        return a <= zone[2] / 2 && b <= zone[3] / 2 && (a >= zone[2] / 2 - 1 || b >= zone[3] / 2 - 1);
    }

    /** From the field to the camera: right, down and ahead. */
    private double[] seen(double x, double y, double z) {
        double a = x - at[0], b = y - at[1], c = z - at[2];
        return new double[] {a * right[0] + b * right[1], a * down[0] + b * down[1] + c * down[2], a * ahead[0] + b * ahead[1] + c * ahead[2]};
    }

    /** From a HIVE's own inches to the field's. */
    private static double[] tilted(double[] p, int group, double tilt) {
        if (group == 0) return p;
        double c = Math.cos(tilt), s = Math.sin(tilt);
        return new double[] {p[0] + Alliance.values()[group - 1].side * HIVE_X, p[1] * c - p[2] * s, PIVOT_Z + p[2] * c + p[1] * s};
    }

    private void face(Face f, double tilt) {
        double[] n = f.normal;
        if (f.group > 0) { double c = Math.cos(tilt), s = Math.sin(tilt); n = new double[] {n[0], n[1] * c - n[2] * s, n[2] * c + n[1] * s}; }
        double[][] corners = new double[4][];
        for (int i = 0; i < 4; i++) { double[] p = tilted(f.corners[i], f.group, tilt); corners[i] = seen(p[0], p[1], p[2]); }
        draw(corners, lit(f.rgb, n, f.solid == 1), f.solid);
    }

    private static int lit(int rgb, double[] n, boolean oneSided) {
        double towards = n[0] * LAMP[0] + n[1] * LAMP[1] + n[2] * LAMP[2];
        return shade(rgb, 0.55 + 0.45 * (oneSided ? Math.max(0, towards) : Math.abs(towards)));
    }
    private static int shade(int rgb, double light) { return channel((rgb >> 16 & 255) * light) << 16 | channel((rgb >> 8 & 255) * light) << 8 | channel((rgb & 255) * light); }
    private static int channel(double value) { return value < 0 ? 0 : value > 255 ? 255 : (int) value; }
    private static int mix(int a, int b, double part) {
        return channel((a >> 16 & 255) * (1 - part) + (b >> 16 & 255) * part) << 16 | channel((a >> 8 & 255) * (1 - part) + (b >> 8 & 255) * part) << 8 | channel((a & 255) * (1 - part) + (b & 255) * part);
    }

    private void box(double[] s, int i) {
        double w = s[i + 8], x = s[i + 9], y = s[i + 10], z = s[i + 11];
        double[][] axes = {{1 - 2 * (y * y + z * z), 2 * (x * y + w * z), 2 * (x * z - w * y)}, {2 * (x * y - w * z), 1 - 2 * (x * x + z * z), 2 * (y * z + w * x)}, {2 * (x * z + w * y), 2 * (y * z - w * x), 1 - 2 * (x * x + y * y)}};
        for (int axis = 0; axis < 3; axis++) for (int side = -1; side <= 1; side += 2) {
            int a = (axis + 1) % 3, b = (axis + 2) % 3;
            double[][] corners = new double[4][];
            for (int c = 0; c < 4; c++) {
                double p = side * s[i + 5 + axis], q = (c == 0 || c == 3 ? -1 : 1) * s[i + 5 + a], r = (c < 2 ? -1 : 1) * s[i + 5 + b];
                corners[c] = seen(s[i + 2] + p * axes[axis][0] + q * axes[a][0] + r * axes[b][0], s[i + 3] + p * axes[axis][1] + q * axes[a][1] + r * axes[b][1], s[i + 4] + p * axes[axis][2] + q * axes[a][2] + r * axes[b][2]);
            }
            draw(corners, lit((int) s[i + 1], new double[] {side * axes[axis][0], side * axes[axis][1], side * axes[axis][2]}, true), 1);
        }
    }

    /** A flat shape with its corners in order, seen from the camera. */
    private void draw(double[][] corners, int rgb, double solid) {
        double[][] cut = new double[corners.length + 2][];
        int count = 0;
        for (int i = 0; i < corners.length; i++) { // what is behind the camera is cut off
            double[] a = corners[i], b = corners[(i + 1) % corners.length];
            if (a[2] >= NEAR) cut[count++] = a;
            if (a[2] >= NEAR != b[2] >= NEAR) { double part = (NEAR - a[2]) / (b[2] - a[2]); cut[count++] = new double[] {a[0] + part * (b[0] - a[0]), a[1] + part * (b[1] - a[1]), NEAR}; }
        }
        if (count < 3) return;
        double[] x = new double[count], y = new double[count], z = new double[count];
        double top = height, bottom = 0;
        for (int i = 0; i < count; i++) { z[i] = 1 / cut[i][2]; x[i] = width / 2.0 + focal * cut[i][0] * z[i]; y[i] = height / 2.0 + focal * cut[i][1] * z[i]; top = Math.min(top, y[i]); bottom = Math.max(bottom, y[i]); }
        // 1 / distance changes evenly over the picture of something flat
        double zx = 0, zy = 0, z0 = z[0], area = 0;
        for (int i = 1; i + 1 < count; i++) {
            double ax = x[i] - x[0], ay = y[i] - y[0], bx = x[i + 1] - x[0], by = y[i + 1] - y[0], size = ax * by - bx * ay;
            if (Math.abs(size) <= Math.abs(area)) continue;
            area = size;
            zx = ((z[i] - z0) * by - (z[i + 1] - z0) * ay) / size;
            zy = ((z[i + 1] - z0) * ax - (z[i] - z0) * bx) / size;
        }
        if (Math.abs(area) < 1e-9) return;
        int first = (int) Math.max(0, Math.ceil(top - 0.5)), last = (int) Math.min(height - 1, Math.floor(bottom - 0.5));
        for (int row = first; row <= last; row++) {
            double line = row + 0.5, left = Double.MAX_VALUE, end = -Double.MAX_VALUE;
            for (int i = 0; i < count; i++) {
                int j = i + 1 == count ? 0 : i + 1;
                if (y[i] <= line == y[j] <= line) continue;
                double cross = x[i] + (x[j] - x[i]) * (line - y[i]) / (y[j] - y[i]);
                left = Math.min(left, cross);
                end = Math.max(end, cross);
            }
            int from = (int) Math.max(0, Math.ceil(left - 0.5)), to = (int) Math.min(width - 1, Math.floor(end - 0.5));
            double near = z0 + (from + 0.5 - x[0]) * zx + (line - y[0]) * zy;
            for (int i = row * width + from, stop = row * width + to; i <= stop; i++, near += zx) {
                if (near <= depth[i]) continue;
                if (solid == 1) { depth[i] = (float) near; pixels[i] = rgb; } else pixels[i] = mix(pixels[i], rgb, solid);
            }
        }
    }

    private void ball(int rgb, double x, double y, double z, double radius) {
        double[] c = seen(x, y, z);
        if (c[2] < NEAR + radius) return;
        double size = focal * radius / Math.sqrt(Math.max(1e-6, c[2] * c[2] - radius * radius)) * 1.15 + 1, px = width / 2.0 + focal * c[0] / c[2], py = height / 2.0 + focal * c[1] / c[2], all = c[0] * c[0] + c[1] * c[1] + c[2] * c[2] - radius * radius;
        for (int row = (int) Math.max(0, py - size); row <= Math.min(height - 1, py + size); row++) for (int column = (int) Math.max(0, px - size); column <= Math.min(width - 1, px + size); column++) {
            double u = (column + 0.5 - width / 2.0) / focal, v = (row + 0.5 - height / 2.0) / focal, long2 = u * u + v * v + 1, b = u * c[0] + v * c[1] + c[2], under = b * b - long2 * all;
            if (under < 0) continue;
            double far = (b - Math.sqrt(under)) / long2;
            int i = row * width + column;
            if (1 / far <= depth[i]) continue;
            depth[i] = (float) (1 / far);
            double nx = (u * far - c[0]) / radius, ny = (v * far - c[1]) / radius, nz = (far - c[2]) / radius;
            double towards = 0;
            for (int axis = 0; axis < 3; axis++) towards += LAMP[axis] * (nx * right[axis] + ny * down[axis] + nz * ahead[axis]);
            pixels[i] = shade(rgb, 0.55 + 0.45 * Math.max(0, towards) + 0.25 * Math.pow(Math.max(0, towards), 24));
        }
    }

    /** A tag, with nine looks at it for each pixel, so that one far away turns grey instead of losing squares. */
    private void tag(Alliance a, int end, int place, double tilt) {
        double[][] edge = Tags.corners(end, place, TAG / 2 * 1.25);
        double[][] c = new double[4][];
        double left = width, rightmost = 0, top = height, bottom = 0;
        for (int i = 0; i < 4; i++) {
            double[] p = tilted(edge[i], 1 + a.ordinal(), tilt);
            c[i] = seen(p[0], p[1], p[2]);
            if (c[i][2] < NEAR) return;
            double px = width / 2.0 + focal * c[i][0] / c[i][2], py = height / 2.0 + focal * c[i][1] / c[i][2];
            left = Math.min(left, px); rightmost = Math.max(rightmost, px); top = Math.min(top, py); bottom = Math.max(bottom, py);
        }
        double[] across = {c[1][0] - c[0][0], c[1][1] - c[0][1], c[1][2] - c[0][2]}, along = {c[3][0] - c[0][0], c[3][1] - c[0][1], c[3][2] - c[0][2]};
        double[] n = {across[1] * along[2] - across[2] * along[1], across[2] * along[0] - across[0] * along[2], across[0] * along[1] - across[1] * along[0]};
        double off = n[0] * c[0][0] + n[1] * c[0][1] + n[2] * c[0][2], wide2 = across[0] * across[0] + across[1] * across[1] + across[2] * across[2];
        if (off <= 0) return; // seen from behind
        boolean[][] white = Tags.white(Tags.first(a, end) + place);
        double light = lit(0xFFFFFF, new double[] {0, 0, -1}, true) & 255;
        for (int row = (int) Math.max(0, top); row <= Math.min(height - 1, bottom); row++) for (int column = (int) Math.max(0, left); column <= Math.min(width - 1, rightmost); column++) {
            double bright = 0, near = 0;
            int inside = 0;
            for (int i = 0; i < 9; i++) {
                double u = (column + (i % 3 * 2 + 1) / 6.0 - width / 2.0) / focal, v = (row + (i / 3 * 2 + 1) / 6.0 - height / 2.0) / focal, slant = n[0] * u + n[1] * v + n[2];
                if (slant <= 0) continue;
                double far = off / slant, x = u * far - c[0][0], y = v * far - c[0][1], z = far - c[0][2];
                double s = (x * across[0] + y * across[1] + z * across[2]) / wide2 * 10 - 1, t = (x * along[0] + y * along[1] + z * along[2]) / wide2 * 10 - 1;
                if (s < -1 || t < -1 || s >= 9 || t >= 9) continue;
                inside++;
                near += 1 / far;
                boolean black = s >= 0 && t >= 0 && s < 8 && t < 8 && !white[(int) t][(int) s];
                bright += black ? 0.1 : 1;
            }
            int i = row * width + column;
            if (inside == 0 || near / inside <= depth[i] - 1e-6) continue;
            int grey = channel(light * bright / inside);
            pixels[i] = mix(pixels[i], grey << 16 | grey << 8 | grey, inside / 9.0);
            if (inside > 4) depth[i] = (float) (near / inside);
        }
    }

    /** What a real camera adds: every pixel is a little off. The same time gives the same grain. */
    private void grain(int time) {
        long seed = new Random(time).nextLong() | 1;
        for (int i = 0; i < pixels.length; i++) {
            seed ^= seed << 13; seed ^= seed >>> 7; seed ^= seed << 17;
            int off = (int) (seed & 7) + (int) (seed >>> 8 & 7) - 7, p = pixels[i];
            pixels[i] = clip((p >> 16 & 255) + off) << 16 | clip((p >> 8 & 255) + off) << 8 | clip((p & 255) + off);
        }
    }
    private static int clip(int value) { return value < 0 ? 0 : Math.min(value, 255); }

    /* What stands still, and the HIVES, in their own inches. */

    private static List<Face> field() {
        List<Face> all = new ArrayList<>();
        double half = INSIDE / 2, t = 0.5;
        for (int s : new int[] {-1, 1}) {
            for (double up : new double[] {0.6, WALL_HIGH - 0.4}) { block(all, 0, WALL, 0, s * (half + t), up, half + 1, t, 0.5); block(all, 0, WALL, s * (half + t), 0, up, t, half, 0.5); }
            for (int post = -3; post <= 3; post++) { block(all, 0, WALL, post * half / 3, s * (half + t), WALL_HIGH / 2, t, t, WALL_HIGH / 2); block(all, 0, WALL, s * (half + t), post * half / 3, WALL_HIGH / 2, t, t, WALL_HIGH / 2); }
            block(all, 0, METAL, s * FOOT_BAR_X, 0, FOOT_BAR_HIGH / 2, FOOT_BAR_WIDE / 2, FRAME_Y / 2, FOOT_BAR_HIGH / 2);
            for (int side : new int[] {-1, 1}) post(all, METAL, new double[] {s * LEG_FOOT[0], side * LEG_FOOT[1], LEG_FOOT[2]}, new double[] {s * LEG_TOP[0], side * LEG_TOP[1], LEG_TOP[2]}, TUBE / 2, 4);
            double lean = Math.toRadians(PANEL_LEAN), h = PANEL_HIGH / 2, w = PANEL_WIDE / 2;
            double y0 = s * (PANEL_Y + h * Math.sin(lean)), y1 = s * (PANEL_Y - h * Math.sin(lean)), low = PANEL_Z - h * Math.cos(lean), high = PANEL_Z + h * Math.cos(lean);
            flat(all, 0, PLASTIC, 1, new double[][] {{-w, y0, low}, {w, y0, low}, {w, y1, high}, {-w, y1, high}}, new double[] {0, s * Math.cos(lean), Math.sin(lean)});
        }
        block(all, 0, METAL, 0, 0, TOP_BAR_Z, TOP_BAR / 2, TUBE / 2, TUBE / 2);
        for (int i = 0; i < 4; i++) {
            double[] at = FieldBuilder.flower(i, true);
            ring(all, at, 2 * LOW_HOLE / 2, 0, RING_LOW_TOP);
            ring(all, at, MIDDLE_OPENING, RING_MIDDLE_BOTTOM, RING_MIDDLE_TOP);
            ring(all, at, FLOWER_OPENING, RING_TOP_BOTTOM, RING_TOP_TOP);
            for (int a : new int[] {-1, 1}) for (int b : new int[] {-1, 1}) {
                double x = at[0] + PIPE_AT * (a * Math.cos(at[2]) - b * Math.sin(at[2])), y = at[1] + PIPE_AT * (a * Math.sin(at[2]) + b * Math.cos(at[2]));
                post(all, PIPE_COLOR, new double[] {x, y, RING_MIDDLE_TOP}, new double[] {x, y, RING_TOP_BOTTOM}, PIPE / 2, 6);
            }
        }
        for (Alliance a : Alliance.values()) hive(all, 1 + a.ordinal(), a == Alliance.RED ? RED : BLUE);
        return all;
    }

    private static void hive(List<Face> all, int group, int rgb) {
        double w = CELL_WIDE / 2;
        double[][] outline = {{-w, CELL_FLOOR}, {w, CELL_FLOOR}, {w, CELL_EAVES}, {0, CELL_RIDGE}, {-w, CELL_EAVES}};
        for (int x : new int[] {-1, 1}) block(all, group, METAL, x * 0.55, 0, -0.5, 0.15, CELL_BACK, 1.7);
        for (int end : new int[] {-1, 1}) {
            double back = end * CELL_BACK, mouth = end * CELL_MOUTH;
            flat(all, group, rgb, 1, new double[][] {{-w, back, CELL_FLOOR}, {w, back, CELL_FLOOR}, {w, back, CELL_EAVES}, {-w, back, CELL_EAVES}}, new double[] {0, -end, 0});
            flat(all, group, rgb, 1, new double[][] {{-w, back, CELL_EAVES}, {w, back, CELL_EAVES}, {0, back, CELL_RIDGE}, {0, back, CELL_RIDGE}}, new double[] {0, -end, 0});
            for (int i = 0; i < 5; i++) {
                double[] p = outline[i], q = outline[(i + 1) % 5];
                double nx = q[1] - p[1], nz = p[0] - q[0], size = Math.hypot(nx, nz);
                double[] out = {nx / size, 0, nz / size};
                flat(all, group, rgb, 0.45, new double[][] {{p[0], back, p[1]}, {q[0], back, q[1]}, {q[0], mouth, q[1]}, {p[0], mouth, p[1]}}, out);
                for (double rib : new double[] {CELL_BACK + 1, CELL_MOUTH - 0.5}) { // each rib's outside and front
                    double t = 0.45, a0 = end * (rib - 0.6), a1 = end * (rib + 0.6), ox = out[0] * t, oz = out[2] * t;
                    flat(all, group, rgb, 1, new double[][] {{p[0] + ox, a0, p[1] + oz}, {q[0] + ox, a0, q[1] + oz}, {q[0] + ox, a1, q[1] + oz}, {p[0] + ox, a1, p[1] + oz}}, out);
                    flat(all, group, rgb, 1, new double[][] {{p[0], a1, p[1]}, {q[0], a1, q[1]}, {q[0] + ox, a1, q[1] + oz}, {p[0] + ox, a1, p[1] + oz}}, new double[] {0, end, 0});
                }
            }
        }
    }

    private static void flat(List<Face> all, int group, int rgb, double solid, double[][] corners, double[] normal) { all.add(new Face(corners, normal, rgb, solid, group)); }

    private static void block(List<Face> all, int group, int rgb, double x, double y, double z, double a, double b, double c) {
        double[] at = {x, y, z}, half = {a, b, c};
        for (int axis = 0; axis < 3; axis++) for (int side : new int[] {-1, 1}) {
            double[][] corners = new double[4][];
            for (int i = 0; i < 4; i++) {
                double[] p = at.clone();
                p[axis] += side * half[axis];
                p[(axis + 1) % 3] += (i == 0 || i == 3 ? -1 : 1) * half[(axis + 1) % 3];
                p[(axis + 2) % 3] += (i < 2 ? -1 : 1) * half[(axis + 2) % 3];
                corners[i] = p;
            }
            double[] n = new double[3];
            n[axis] = side;
            flat(all, group, rgb, 1, corners, n);
        }
    }

    /** A straight pole with this many sides. */
    private static void post(List<Face> all, int rgb, double[] from, double[] to, double radius, int sides) {
        double[] way = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
        double size = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]), flat = Math.hypot(way[0], way[1]);
        double[] a = flat < 1e-9 ? new double[] {1, 0, 0} : new double[] {-way[1] / flat, way[0] / flat, 0};
        double[] b = {(way[1] * a[2] - way[2] * a[1]) / size, (way[2] * a[0] - way[0] * a[2]) / size, (way[0] * a[1] - way[1] * a[0]) / size};
        for (int i = 0; i < sides; i++) {
            double[][] n = new double[2][3], corners = new double[4][3];
            double middle = 2 * Math.PI * (i + 0.5) / sides;
            double[] facing = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                for (int e = 0; e < 2; e++) { double turn = 2 * Math.PI * (i + e) / sides; n[e][axis] = radius * (Math.cos(turn) * a[axis] + Math.sin(turn) * b[axis]); }
                corners[0][axis] = from[axis] + n[0][axis]; corners[1][axis] = from[axis] + n[1][axis]; corners[2][axis] = to[axis] + n[1][axis]; corners[3][axis] = to[axis] + n[0][axis];
                facing[axis] = Math.cos(middle) * a[axis] + Math.sin(middle) * b[axis];
            }
            flat(all, 0, rgb, 1, corners, facing);
        }
    }

    private static void ring(List<Face> all, double[] at, double opening, double bottom, double top) {
        int sides = 14;
        double in = opening / 2, out = FLOWER_OUTSIDE / 2;
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides, b = 2 * Math.PI * (i + 1) / sides, m = (a + b) / 2;
            double[][] p = {{Math.cos(a), Math.sin(a)}, {Math.cos(b), Math.sin(b)}};
            double x = at[0], y = at[1];
            flat(all, 0, PLASTIC, 1, new double[][] {{x + out * p[0][0], y + out * p[0][1], bottom}, {x + out * p[1][0], y + out * p[1][1], bottom}, {x + out * p[1][0], y + out * p[1][1], top}, {x + out * p[0][0], y + out * p[0][1], top}}, new double[] {Math.cos(m), Math.sin(m), 0});
            flat(all, 0, PLASTIC, 1, new double[][] {{x + in * p[0][0], y + in * p[0][1], bottom}, {x + in * p[1][0], y + in * p[1][1], bottom}, {x + in * p[1][0], y + in * p[1][1], top}, {x + in * p[0][0], y + in * p[0][1], top}}, new double[] {-Math.cos(m), -Math.sin(m), 0});
            for (int side : new int[] {-1, 1}) { double z = side > 0 ? top : bottom; flat(all, 0, PLASTIC, 1, new double[][] {{x + in * p[0][0], y + in * p[0][1], z}, {x + in * p[1][0], y + in * p[1][1], z}, {x + out * p[1][0], y + out * p[1][1], z}, {x + out * p[0][0], y + out * p[0][1], z}}, new double[] {0, 0, side}); }
        }
    }
}
