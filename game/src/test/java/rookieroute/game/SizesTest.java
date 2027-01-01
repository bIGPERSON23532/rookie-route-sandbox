package rookieroute.game;

import static org.junit.jupiter.api.Assertions.*;
import static rookieroute.game.Sizes.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ode4j.math.DVector3;
import org.ode4j.ode.*;

/** Measures the field that the physics built, and compares it with FIRST's numbers, which are written out here on purpose. */
class SizesTest {
    private static DSpace space;
    private static Hive[] hives;
    private static List<DSpace> flowers;
    private static DSpace frame;

    @BeforeAll static void build() {
        OdeHelper.initODE2(0);
        space = OdeHelper.createSimpleSpace();
        DWorld world = OdeHelper.createWorld();
        List<DSpace> parts = new ArrayList<>(FieldBuilder.build(space, 1));
        frame = parts.get(0);
        flowers = parts.subList(1, parts.size());
        hives = new Hive[] {new Hive(world, space, Alliance.RED, Estimates.DEFAULT, 2), new Hive(world, space, Alliance.BLUE, Estimates.DEFAULT, 2)};
    }

    /** The box around everything in it: least and most of x, y and z, in inches from the middle of the field. */
    private static double[] around(DSpace part) {
        double[] box = {1e9, -1e9, 1e9, -1e9, 1e9, -1e9};
        for (DGeom g : part.getGeoms()) { var b = g.getAABB(); double[] now = {b.getMin0(), b.getMax0(), b.getMin1(), b.getMax1(), b.getMin2(), b.getMax2()}; for (int i = 0; i < 6; i++) { double v = i < 4 ? FieldBuilder.inches(now[i]) : now[i] / INCH; box[i] = i % 2 == 0 ? Math.min(box[i], v) : Math.max(box[i], v); } }
        return box;
    }

    @Test void theFrameHasTheManualsSize() { // 9.6: 49.46 wide, 38.95 deep
        double[] b = around(frame);
        assertEquals(49.46, b[1] - b[0], 0.3);
        assertEquals(38.95, b[3] - b[2], 0.3);
        assertEquals(0, b[0] + b[1], 0.05);
        assertEquals(0, b[2] + b[3], 0.05);
    }

    @Test void aRaisedCellOpensAtTheChecklistsHeight() { // 9.6.1: pivot 43.95 high; 1.13: lower edge 53.5 high, give or take half an inch
        for (Hive hive : hives) {
            assertEquals(30, Math.abs(Math.toDegrees(hive.tilt())), 0.01);
            DVector3 lip = hive.inRaised(0, CELL_MOUTH - CELL_BACK, 0);
            assertEquals(53.5, lip.get2() / INCH, 0.5);
            assertEquals(hive.alliance.side * 12.76, FieldBuilder.inches(lip.get0()), 0.05);
            assertEquals(hive.alliance == Alliance.BLUE ? 1 : -1, hive.raised(), "which CELL starts raised");
        }
        assertEquals(43.95, PIVOT_Z);
        assertEquals(20, CELL_WIDE, 0.25); // 9.6.1: the opening is 20 by 14, and 12 deep
        assertEquals(14, CELL_RIDGE - CELL_FLOOR, 0.1);
        assertEquals(12, CELL_MOUTH - CELL_BACK, 0.001);
    }

    @Test void theFlowersStandWhereTheModelHasThem() {
        double[][] places = {{68.01, 23.39}, {23.39, -68.01}, {-68.01, -23.39}, {-23.39, 68.01}};
        assertEquals(4, flowers.size());
        for (double[] place : places) {
            DSpace flower = flowers.stream().filter(f -> { double[] b = around(f); return Math.hypot((b[0] + b[1]) / 2 - place[0], (b[2] + b[3]) / 2 - place[1]) < 1.5; }).findFirst().orElseThrow(() -> new AssertionError("no FLOWER at " + place[0] + ", " + place[1]));
            double[] b = around(flower);
            assertTrue(b[5] > 21.3 && b[5] < 22.8, "its top is at " + b[5]);
        }
        assertEquals(21.5, FLOWER_TOP); // 9.7
        assertEquals(4, FLOWER_OPENING);
        assertEquals(21.5, RING_TOP_TOP, 0.15);
    }

    /** What falls in at the top: both kinds of ball fit, and the lowest one can be pulled out at the bottom. */
    @Test void ballsFitWhereTheyShould() {
        assertTrue(NECTAR < FLOWER_OPENING && NECTAR < MIDDLE_OPENING);
        assertTrue(LOW_HOLE < POLLEN, "nothing falls through the lowest ring");
        assertTrue(RETRIEVAL_HIGH > POLLEN && RETRIEVAL_HIGH < NECTAR, "only POLLEN comes out at the bottom");
    }

    @Test void thePiecesAreAsTheManualSays() { // 9.8 and 10.3.1
        for (Alliance a : Alliance.values()) {
            List<Staging.Spot> all = Staging.match(a);
            assertEquals(56, all.size());
            assertEquals(40, all.stream().filter(s -> s.piece() == Piece.POLLEN).count());
            for (Piece nectar : new Piece[] {Piece.RED_NECTAR, Piece.BLUE_NECTAR}) {
                assertEquals(8, all.stream().filter(s -> s.piece() == nectar).count());
                assertEquals(3, all.stream().filter(s -> s.piece() == nectar && s.place() == Staging.Place.CELL).count());
                assertEquals(5, all.stream().filter(s -> s.piece() == nectar && s.place() == Staging.Place.WAITING).count());
            }
            assertEquals(4, all.stream().filter(s -> s.place() == Staging.Place.ROBOT).count());
            for (int i = 0; i < 4; i++) { double[] f = FieldBuilder.flower(i, false); assertEquals(4, all.stream().filter(s -> s.place() == Staging.Place.FIELD && Math.hypot(s.x() - f[0], s.y() - f[1]) < 1).count()); }
            for (int i = 0; i < 56; i++) assertEquals(all.get(i).piece(), Staging.piece(i));
        }
        assertEquals(2.8, Piece.POLLEN.inches);
        assertEquals(3.6, Piece.RED_NECTAR.inches);
    }

    @Test void theWallsAndTilesAreTheModels() { assertEquals(141.3, INSIDE, 0.05); assertEquals(11.83, WALL_HIGH, 0.05); assertEquals(6 * 23.53, INSIDE, 0.2); }

    @Test void theTagsAreWhereTheSdkHasThem() { // 9.9, and the SDK's BIOBUZZ library: each 3.25 wide, four under each CELL
        assertEquals(3.25, TAG);
        assertArrayEquals(new double[] {-6.5, -2.75, 2.75, 6.5}, TAG_ACROSS);
        assertEquals(30, Tags.first(Alliance.RED, 1)); assertEquals(34, Tags.first(Alliance.RED, -1)); assertEquals(38, Tags.first(Alliance.BLUE, -1)); assertEquals(42, Tags.first(Alliance.BLUE, 1));
        for (int end : new int[] {-1, 1}) for (int i = 0; i < 4; i++) for (double[] c : Tags.corners(end, i, TAG / 2)) {
            assertTrue(Math.abs(c[0]) < CELL_WIDE / 2, "under the CELL");
            assertTrue(Math.abs(c[1]) > CELL_BACK && Math.abs(c[1]) < CELL_MOUTH);
            assertTrue(c[2] < CELL_FLOOR);
        }
    }

    /** G304: a starting robot is on its own side, touches the wall, and is clear of its LOADING ZONE and the FLOWERS. */
    @Test void everyStartIsAllowed() {
        for (Alliance a : Alliance.values()) for (Staging.Start start : Staging.Start.values()) {
            double x = start.x(a), y = start.y(a), h = START_CUBE / 2;
            double[][] corners = {{x - h, y - h}, {x + h, y - h}, {x + h, y + h}, {x - h, y + h}};
            String name = a + " " + start;
            assertTrue(a.side * x - h >= 0, name + " is on its own side");
            assertEquals(INSIDE / 2, Math.max(Math.abs(x), Math.abs(y)) + h, 0.01, name + " touches the wall");
            Snapshot s = new Snapshot(new double[0][], new int[0], new boolean[0], corners, new int[] {-1, 1});
            assertFalse(s.isParked(a), name);
            assertTrue(s.touchesWall(), name);
            for (int i = 0; i < 4; i++) { double[] f = FieldBuilder.flower(i, false); double dx = Math.max(0, Math.abs(f[0] - x) - h), dy = Math.max(0, Math.abs(f[1] - y) - h); assertTrue(Math.hypot(dx, dy) > FLOWER_OUTSIDE / 2, name + " is clear of FLOWER " + i); }
        }
    }
}
