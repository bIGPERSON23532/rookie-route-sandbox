package rookieroute.sim;

/** What color a block or ball is, and how much red, green and blue light it sends back, from 0 to 1. */
public enum PieceColor {
    // The numbers after that are how it looks, to people and to a camera. They are in the range the SDK has for that color.
    RED(0.9, 0.2, 0.15, 0xE5483F), YELLOW(0.85, 0.7, 0.12, 0xF0BE3C), BLUE(0.12, 0.3, 0.85, 0x3F78E0), PURPLE(0.55, 0.25, 0.8, 0x9D66BF), GREEN(0.2, 0.8, 0.35, 0x3BAB82);

    final double[] light;
    public final int rgb;
    PieceColor(double red, double green, double blue, int rgb) { this.rgb = rgb; light = new double[] {red, green, blue}; }

    private static final PieceColor[] BLOCKS = {RED, BLUE, YELLOW};

    /** The color of one of the pieces on a field, by its place in FieldState.blocks(). */
    public static PieceColor of(Field field, int piece) {
        return switch (field) {
            case BLOCKS -> BLOCKS[piece % 3];
            case BALLS -> piece % 3 == 1 ? GREEN : PURPLE;
            case BIOBUZZ -> switch (rookieroute.game.Staging.piece(piece)) { case POLLEN -> YELLOW; case RED_NECTAR -> RED; case BLUE_NECTAR -> BLUE; };
        };
    }
}
