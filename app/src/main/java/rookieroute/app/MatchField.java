package rookieroute.app;

import static rookieroute.app.Solid.chain;
import static rookieroute.app.Solid.move;
import static rookieroute.app.Solid.turn;
import static rookieroute.game.Sizes.*;

import java.util.function.Function;
import javafx.geometry.Point3D;
import javafx.scene.Group;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.Material;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Transform;
import rookieroute.game.Alliance;
import rookieroute.game.FieldBuilder;
import rookieroute.game.Tags;
import rookieroute.sim.MatchState;

/** The BIOBUZZ field in 3D, drawn by us from the numbers in Sizes. Here y is up and z comes closer. */
final class MatchField {
    static final Color RED = Color.web("#e5483f"), BLUE = Color.web("#2f74e8");
    private static final double I = INCH;
    /** Everything solid, and the clear plastic that has to be drawn last. */
    final Group solid = new Group(), clear = new Group();
    private final Rotate[][] tilts = new Rotate[2][2];

    MatchField(Look look) {
        PhongMaterial metal = new PhongMaterial(look.part("frame")), dark = new PhongMaterial(look.part("wheel")), light = new PhongMaterial(look.part("body"));
        Function<String, Material> paint = name -> switch (name) {
            case "red" -> new PhongMaterial(RED);
            case "blue" -> new PhongMaterial(BLUE);
            case "redLine" -> Paint3D.unlit(RED);
            case "blueLine" -> Paint3D.unlit(BLUE);
            case "seam" -> Paint3D.unlit(look.ground.interpolate(look.dot, 0.35));
            case "metal" -> metal;
            case "dark" -> dark;
            default -> light;
        };
        solid.getChildren().add(floor().build(paint));
        solid.getChildren().add(frame().build(paint));
        for (int i = 0; i < 4; i++) { Group flower = flower().build(paint); double[] at = FieldBuilder.flower(i, true); flower.getTransforms().addAll(move(at[0] * I, 0, -at[1] * I), turn(Math.toDegrees(at[2]), Rotate.Y_AXIS)); solid.getChildren().add(flower); }
        double half = INSIDE / 2 * I, high = WALL_HIGH * I;
        Solid rail = new Solid(), glass = new Solid();
        for (int side : new int[] {-1, 1}) {
            rail.box("metal", INSIDE * I + 0.05, 0.02, 0.025, 0, high - 0.01, side * (half + 0.0127), 0.004).box("metal", 0.025, 0.02, INSIDE * I, side * (half + 0.0127), high - 0.01, 0, 0.004);
            rail.box("metal", INSIDE * I + 0.05, 0.03, 0.025, 0, 0.015, side * (half + 0.0127), 0.004).box("metal", 0.025, 0.03, INSIDE * I, side * (half + 0.0127), 0.015, 0, 0.004);
            for (int post = -3; post <= 3; post++) rail.box("metal", 0.025, high, 0.025, post * (half + 0.0127) / 3, high / 2, side * (half + 0.0127), 0.004).box("metal", 0.025, high, 0.025, side * (half + 0.0127), high / 2, post * (half + 0.0127) / 3, 0.004);
            glass.box("glass", INSIDE * I, high - 0.05, 0.003, 0, high / 2, side * (half + 0.002), 0.001).box("glass", 0.003, high - 0.05, INSIDE * I, side * (half + 0.002), high / 2, 0, 0.001);
        }
        solid.getChildren().add(rail.build(paint));
        for (Alliance a : Alliance.values()) hive(a, paint);
        PhongMaterial pane = new PhongMaterial(Color.web("#5b6b7a", 0.07));
        clear.getChildren().add(glass.build(c -> pane));
        clear.setMouseTransparent(true);
    }

    private static Solid floor() {
        Solid s = new Solid();
        for (int i = -2; i <= 2; i++) { flat(s, "seam", 0, i * TILE, INSIDE, 0.18, 0.0004); flat(s, "seam", i * TILE, 0, 0.18, INSIDE, 0.0004); }
        for (Alliance a : Alliance.values()) { border(s, a, BLUE_GARDEN); border(s, a, BLUE_LOADING); }
        return s;
    }

    /** Tape around a zone. It is 1 inch wide, and inside the zone. */
    private static void border(Solid s, Alliance a, double[] zone) {
        String colour = a == Alliance.RED ? "redLine" : "blueLine";
        double x = a.side * zone[0], y = a.side * zone[1], w = zone[2], d = zone[3], tape = Math.min(1, d / 2);
        for (int side : new int[] {-1, 1}) { flat(s, colour, x, y + side * (d - tape) / 2, w, tape, 0.0012); flat(s, colour, x + side * (w - tape) / 2, y, tape, d, 0.0012); }
    }

    private static void flat(Solid s, String colour, double x, double y, double wide, double deep, double up) { s.sheet(colour, wide * I, deep * I, x * I, up, -y * I); }

    private static Solid frame() {
        Solid s = new Solid();
        for (int sx : new int[] {-1, 1}) {
            for (int sy : new int[] {-1, 1}) {
                Point3D foot = new Point3D(sx * LEG_FOOT[0], LEG_FOOT[2], -sy * LEG_FOOT[1]), top = new Point3D(sx * LEG_TOP[0], LEG_TOP[2], -sy * LEG_TOP[1]), way = top.subtract(foot), middle = foot.midpoint(top);
                Point3D axis = Rotate.Y_AXIS.crossProduct(way);
                s.at(chain(move(middle.getX() * I, middle.getY() * I, middle.getZ() * I), turn(Rotate.Y_AXIS.angle(way), axis))).box("metal", TUBE * I, way.magnitude() * I, TUBE * I, 0, 0, 0, 0.003);
            }
            s.at(Solid.HERE).box("dark", FOOT_BAR_WIDE * I, FOOT_BAR_HIGH * I, FRAME_Y * I, sx * FOOT_BAR_X * I, FOOT_BAR_HIGH / 2 * I, 0, 0.003);
            s.at(chain(move(0, PANEL_Z * I, -sx * PANEL_Y * I), turn(-sx * PANEL_LEAN, Rotate.X_AXIS))).box("light", PANEL_WIDE * I, PANEL_HIGH * I, 0.004, 0, 0, 0, 0.001);
            // What holds the pivots
            s.at(Solid.HERE).box("metal", 1.3 * I, 2.9 * I, 1.6 * I, sx * 11.3 * I, 43 * I, 0, 0.004);
        }
        return s.at(Solid.HERE).box("metal", TOP_BAR * I, TUBE * I, TUBE * I, 0, TOP_BAR_Z * I, 0, 0.003);
    }

    private static Solid flower() {
        Solid s = new Solid();
        s.tube("light", LOW_HOLE / 2 * I, FLOWER_OUTSIDE / 2 * I, 0.0005, RING_LOW_TOP * I, 0, 2 * Math.PI);
        s.tube("light", MIDDLE_OPENING / 2 * I, FLOWER_OUTSIDE / 2 * I, RING_MIDDLE_BOTTOM * I, RING_MIDDLE_TOP * I, 0, 2 * Math.PI);
        s.tube("light", FLOWER_OPENING / 2 * I, FLOWER_OUTSIDE / 2 * I, RING_TOP_BOTTOM * I, RING_TOP_TOP * I, 0, 2 * Math.PI);
        s.tube("light", FLOWER_OPENING / 2 * I, (FLOWER_OPENING / 2 + 0.35) * I, RING_TOP_TOP * I, BACKSTOP_TOP * I, -Math.toRadians(75), Math.toRadians(150));
        for (int a : new int[] {-1, 1}) for (int b : new int[] {-1, 1})
            s.at(chain(move(a * PIPE_AT * I, (RING_TOP_BOTTOM + RING_MIDDLE_TOP) / 2 * I, b * PIPE_AT * I), turn(90, Rotate.X_AXIS))).rod("dark", PIPE / 2 * I, (RING_TOP_BOTTOM - RING_MIDDLE_TOP) * I, 0, 0, 0);
        s.at(Solid.HERE).box("metal", I, (RING_MIDDLE_BOTTOM - RING_LOW_TOP) * I, 2 * I, 2.3 * I, (RING_MIDDLE_BOTTOM + RING_LOW_TOP) / 2 * I, 0, 0.003);
        return s;
    }

    private void hive(Alliance a, Function<String, Material> paint) {
        String colour = a == Alliance.RED ? "red" : "blue";
        Solid s = new Solid(), skin = new Solid();
        double w = CELL_WIDE / 2, slope = Math.toDegrees(Math.atan2(CELL_RIDGE - CELL_EAVES, w)), roof = Math.hypot(w, CELL_RIDGE - CELL_EAVES), deep = CELL_DEEP, middle = (CELL_BACK + CELL_MOUTH) / 2, side = CELL_EAVES - CELL_FLOOR;
        // The beam between the two CELLS
        for (int x : new int[] {-1, 1}) s.box("metal", 0.3 * I, 3.4 * I, 2 * CELL_BACK * I, x * 0.55 * I, -0.5 * I, 0, 0.002);
        for (int end : new int[] {-1, 1}) {
            for (double out : new double[] {CELL_BACK + 1, CELL_MOUTH - 0.5}) { // the ribs around each CELL
                double z = -end * out * I, t = 0.45;
                s.at(Solid.HERE).box(colour, (CELL_WIDE + 2 * t) * I, t * I, 1.2 * I, 0, (CELL_FLOOR - t / 2) * I, z, 0.003);
                for (int x : new int[] {-1, 1}) {
                    s.at(Solid.HERE).box(colour, t * I, side * I, 1.2 * I, x * (w + t / 2) * I, (CELL_FLOOR + side / 2) * I, z, 0.003);
                    s.at(chain(move(x * w / 2 * I, (CELL_EAVES + CELL_RIDGE) / 2 * I, z), turn(-x * slope, Rotate.Z_AXIS))).box(colour, (roof + t) * I, t * I, 1.2 * I, 0, t / 2 * I, 0, 0.003);
                }
            }
            double z = -end * middle * I;
            skin.at(Solid.HERE).box(colour, CELL_WIDE * I, 0.0015, deep * I, 0, CELL_FLOOR * I, z, 0.0005);
            for (int x : new int[] {-1, 1}) {
                skin.at(Solid.HERE).box(colour, 0.0015, side * I, deep * I, x * w * I, (CELL_FLOOR + side / 2) * I, z, 0.0005);
                skin.at(chain(move(x * w / 2 * I, (CELL_EAVES + CELL_RIDGE) / 2 * I, z), turn(-x * slope, Rotate.Z_AXIS))).box(colour, roof * I, 0.0015, deep * I, 0, 0, 0, 0.0005);
            }
            double high = CELL_RIDGE - CELL_FLOOR;
            s.at(Solid.HERE).box(colour, CELL_WIDE * I, side * I, 0.004, 0, (CELL_FLOOR + side / 2) * I, -end * (CELL_BACK - 0.1) * I, 0.001);
            for (int i = 0; i < 6; i++) { double up = CELL_EAVES + (CELL_RIDGE - CELL_EAVES) * (i + 0.5) / 6, half = w * (1 - (i + 0.5) / 6); s.box(colour, 2 * half * I, (CELL_RIDGE - CELL_EAVES) / 6 * I, 0.004, 0, up * I, -end * (CELL_BACK - 0.1) * I, 0.001); }
        }
        Group swinging = s.at(Solid.HERE).build(paint), skins = skin.at(Solid.HERE).build(c -> new PhongMaterial(Color.color((a == Alliance.RED ? RED : BLUE).getRed(), (a == Alliance.RED ? RED : BLUE).getGreen(), (a == Alliance.RED ? RED : BLUE).getBlue(), 0.2)));
        for (javafx.scene.Node n : skins.getChildren()) ((MeshView) n).setCullFace(CullFace.NONE);
        for (int end : new int[] {-1, 1}) for (int i = 0; i < 4; i++) swinging.getChildren().add(tag(Tags.first(a, end) + i, Tags.corners(end, i, TAG / 2 * 1.25)));
        int i = a.ordinal();
        for (int part = 0; part < 2; part++) {
            tilts[i][part] = new Rotate(0, Rotate.X_AXIS);
            (part == 0 ? swinging : skins).getTransforms().addAll(move(a.side * HIVE_X * I, PIVOT_Z * I, 0), tilts[i][part]);
        }
        solid.getChildren().add(swinging);
        clear.getChildren().add(skins);
    }

    /** A tag with one white square around it. */
    private static MeshView tag(int id, double[][] corners) {
        boolean[][] white = Tags.white(id);
        int square = 12;
        WritableImage image = new WritableImage(10 * square, 10 * square);
        for (int y = 0; y < 10 * square; y++) for (int x = 0; x < 10 * square; x++) {
            int row = y / square - 1, column = x / square - 1;
            image.getPixelWriter().setColor(x, y, row >= 0 && row < 8 && column >= 0 && column < 8 && !white[row][column] ? Color.BLACK : Color.WHITE);
        }
        TriangleMesh face = new TriangleMesh();
        for (double[] c : corners) face.getPoints().addAll((float) (c[0] * I), (float) ((c[2] - 0.6) * I), (float) (-c[1] * I));
        face.getTexCoords().setAll(0, 0, 1, 0, 1, 1, 0, 1);
        face.getFaces().setAll(0, 0, 2, 2, 1, 1, 0, 0, 3, 3, 2, 2);
        PhongMaterial print = new PhongMaterial(Color.BLACK);
        print.setSelfIlluminationMap(image);
        MeshView view = new MeshView(face);
        view.setMaterial(print);
        view.setCullFace(CullFace.NONE);
        return view;
    }

    void show(MatchState match) {
        for (int part = 0; part < 2; part++) { tilts[0][part].setAngle(Math.toDegrees(match.redTilt())); tilts[1][part].setAngle(Math.toDegrees(match.blueTilt())); }
    }
}
