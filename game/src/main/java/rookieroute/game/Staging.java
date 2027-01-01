package rookieroute.game;

import static rookieroute.game.Sizes.*;

import java.util.ArrayList;
import java.util.List;

/** Where everything is when a MATCH starts (manual 10.3.1). Inches from the middle of the field. */
public final class Staging {
    private Staging() {}

    /** Where a ball starts. Waiting NECTAR is in an ALLIANCE AREA, outside the field, until someone enters it. */
    public record Spot(Piece piece, Place place, double x, double y, double z) {}
    public enum Place { ROBOT, FIELD, CELL, WAITING }

    /** Heights of the four POLLEN in a FLOWER (model). */
    private static final double[] STACK = {1.41, 4.3, 7.2, 10.1};

    /** All 56 balls, always in the same order: 40 POLLEN with the robot's own first, then the red NECTAR, then the blue. */
    public static List<Spot> match(Alliance robot) {
        List<Spot> all = new ArrayList<>();
        for (int i = 0; i < 4; i++) all.add(new Spot(Piece.POLLEN, Place.ROBOT, 0, 0, 0));
        for (int i = 0; i < 4; i++) { double[] at = FieldBuilder.flower(i, false); for (double z : STACK) all.add(new Spot(Piece.POLLEN, Place.FIELD, at[0], at[1], z)); }
        for (int side : new int[] {-1, 1}) for (double[] at : BLUE_GARDEN_POLLEN) all.add(new Spot(Piece.POLLEN, Place.FIELD, side * at[0], side * at[1], POLLEN / 2));
        // The other three robots aren't there, so their POLLEN lies in the LOADING ZONES, against the wall.
        for (Alliance alliance : Alliance.values()) for (int i = 0; i < (alliance == robot ? 4 : 8); i++) {
            int row = i / 4;
            all.add(new Spot(Piece.POLLEN, Place.FIELD, alliance.side * (INSIDE / 2 - POLLEN / 2 - 0.05 - row * 2.9), alliance.side * (BLUE_LOADING[1] + (i % 4 - 1.5) * 2.9), POLLEN / 2));
        }
        for (Alliance alliance : Alliance.values()) {
            // In a line on the back wall, from the side of its own ALLIANCE AREA
            for (int i = 0; i < 3; i++) all.add(new Spot(Piece.nectar(alliance), Place.CELL, alliance.side * (CELL_WIDE / 2 - NECTAR / 2 - 0.05 - i * 3.65), NECTAR / 2 + 0.05, NECTAR / 2 + 0.05));
            for (int i = 0; i < 5; i++) all.add(new Spot(Piece.nectar(alliance), Place.WAITING, alliance.side * (INSIDE / 2 + 8), alliance.side * (-28 - i * 4.2), NECTAR / 2));
        }
        return all;
    }

    /** What the ball with this number is. */
    public static Piece piece(int index) { return index < ALL_POLLEN ? Piece.POLLEN : index < ALL_POLLEN + NECTAR_EACH ? Piece.RED_NECTAR : Piece.BLUE_NECTAR; }

    /** Where a robot may start: x, y and degrees, for blue. The first is straight in front of its raised CELL. */
    public enum Start {
        BY_THE_HIVE("In front of the HIVE", HIVE_X, INSIDE / 2 - START_CUBE / 2, -90), BY_THE_GARDEN("Beside the GARDEN", 37, INSIDE / 2 - START_CUBE / 2, -90),
        BY_THE_FLOWER("Beside the FLOWER", INSIDE / 2 - START_CUBE / 2, 38, 180), BY_THE_LOADING_ZONE("Beside the LOADING ZONE", INSIDE / 2 - START_CUBE / 2, -12, 180);
        public final String label;
        private final double x, y, degrees;
        Start(String label, double x, double y, double degrees) { this.label = label; this.x = x; this.y = y; this.degrees = degrees; }
        public double x(Alliance a) { return a.side * x; }
        public double y(Alliance a) { return a.side * y; }
        public double degrees(Alliance a) { return a == Alliance.BLUE ? degrees : degrees + 180; }
    }
}
