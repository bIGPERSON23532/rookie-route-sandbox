package rookieroute.game;

public enum Alliance {
    RED(-1), BLUE(1);
    /** Which way its half of the field is. */
    public final int side;
    Alliance(int side) { this.side = side; }
    public Alliance other() { return this == RED ? BLUE : RED; }
}
