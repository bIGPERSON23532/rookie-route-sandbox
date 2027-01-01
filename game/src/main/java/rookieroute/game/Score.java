package rookieroute.game;

import java.util.ArrayList;
import java.util.List;

/** One alliance's points, in the manual's words (table 10-2). */
public record Score(boolean left, boolean autoPark, boolean park, int autoTips, int tips, int inCell, int bottomNectar, int inFlowers, int inGarden) {
    public static final int LEAVE = 3, PARK = 5, TIP = 20, IN_CELL = 2, BOTTOM_NECTAR = 5, IN_FLOWER = 2, IN_GARDEN = 1;
    public static final int SWARM = 16, POLLINATOR_1 = 4, POLLINATOR_2 = 7;
    public static final Score NONE = new Score(false, false, false, 0, 0, 0, 0, 0, 0);

    /** A reason for points: how many, what, and what they add. */
    public record Line(String what, int count, int points) {}

    /** What counts now. What was scored in AUTO is handed in, because it is assessed when AUTO ends. */
    static Score of(Alliance a, Snapshot now, Score auto, int tips, boolean own) {
        int inCell = 0, garden = 0, flowers = 0, bottoms = 0;
        double[] top = new double[4], bottom = new double[4];
        Alliance[] owner = new Alliance[4], bottomOwner = new Alliance[4];
        int[] inside = new int[4];
        for (int i = 0; i < now.pieces().length; i++) {
            if (now.waiting()[i]) continue;
            Piece piece = Staging.piece(i);
            double[] at = now.pieces()[i];
            double radius = piece.inches / 2;
            int cell = now.cells()[i];
            if (cell != 0) { if (Math.signum(at[0]) == a.side && cell == now.raised()[a.ordinal()]) inCell++; continue; }
            if (Snapshot.inZone(at, radius, Sizes.BLUE_GARDEN, a)) garden++;
            int f = Snapshot.flower(at, radius);
            if (f < 0) continue;
            inside[f]++;
            if (!piece.isNectar()) continue;
            if (owner[f] == null || at[2] > top[f]) { owner[f] = piece.owner; top[f] = at[2]; }
            if (bottomOwner[f] == null || at[2] < bottom[f]) { bottomOwner[f] = piece.owner; bottom[f] = at[2]; }
        }
        for (int f = 0; f < 4; f++) { if (owner[f] == a) flowers += inside[f]; if (bottomOwner[f] == a) bottoms++; }
        return new Score(auto.left, auto.autoPark, own && now.isParked(a), auto.autoTips, tips, inCell, bottoms, flowers, garden);
    }

    public int autoPoints() { return (left ? LEAVE : 0) + (autoPark ? PARK : 0) + autoTips * TIP; }
    public int total() { return lines().stream().mapToInt(Line::points).sum(); }

    public List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        add(lines, "LEAVE", left ? 1 : 0, LEAVE);
        add(lines, "PARK in AUTO", autoPark ? 1 : 0, PARK);
        add(lines, "HIVE TIPS in AUTO", autoTips, TIP);
        add(lines, "HIVE TIPS in TELEOP", tips - autoTips, TIP);
        add(lines, "Left in the raised CELL", inCell, IN_CELL);
        add(lines, "In your FLOWERS", inFlowers, IN_FLOWER);
        add(lines, "Bottom NECTAR", bottomNectar, BOTTOM_NECTAR);
        add(lines, "In the GARDEN", inGarden, IN_GARDEN);
        add(lines, "PARK", park ? 1 : 0, PARK);
        return lines;
    }
    private static void add(List<Line> lines, String what, int count, int each) { if (count > 0) lines.add(new Line(what, count, count * each)); }

    /** Points towards the SWARM ranking point. */
    public int swarm() { return (left ? LEAVE : 0) + (autoPark ? PARK : 0) + (park ? PARK : 0); }
    /** Ranking points without the ones for winning. */
    public int rankingPoints() { return (swarm() >= SWARM ? 1 : 0) + (tips >= POLLINATOR_1 ? 1 : 0) + (tips >= POLLINATOR_2 ? 1 : 0); }
}
