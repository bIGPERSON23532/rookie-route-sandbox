package rookieroute.game;

public enum Piece {
    POLLEN(Sizes.POLLEN, null), RED_NECTAR(Sizes.NECTAR, Alliance.RED), BLUE_NECTAR(Sizes.NECTAR, Alliance.BLUE);
    public final double inches;
    /** Whose NECTAR it is, or null for POLLEN. */
    public final Alliance owner;
    Piece(double inches, Alliance owner) { this.inches = inches; this.owner = owner; }
    public boolean isNectar() { return owner != null; }
    public static Piece nectar(Alliance owner) { return owner == Alliance.RED ? RED_NECTAR : BLUE_NECTAR; }
}
