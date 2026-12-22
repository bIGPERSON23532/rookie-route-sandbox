package rookieroute.sim;

/** What color a block or ball is, and how much red, green and blue light it sends back, from 0 to 1. */
public enum PieceColor {
    RED(0.9, 0.2, 0.15), YELLOW(0.85, 0.7, 0.12), BLUE(0.12, 0.3, 0.85), PURPLE(0.55, 0.25, 0.8), GREEN(0.2, 0.8, 0.35);

    final double[] light;
    PieceColor(double red, double green, double blue) { light = new double[] {red, green, blue}; }

    private static final PieceColor[] BLOCKS = {RED, BLUE, YELLOW};

    /** The color of one of the pieces on a robot's field, by its place in FieldState.blocks(). */
    public static PieceColor of(RobotSetup.Kind kind, int piece) { return kind.launches ? piece % 3 == 1 ? GREEN : PURPLE : BLOCKS[piece % 3]; }
}
