package rookieroute.sim;

import rookieroute.game.Sizes;

/** The fields there are. The first two are made up, for learning. */
public enum Field {
    BLOCKS("Blocks", World.FIELD_SIZE), BALLS("Practice goal", World.FIELD_SIZE), BIOBUZZ("BIOBUZZ\u2122", Sizes.INSIDE * Sizes.INCH);
    public final String label;
    /** Metres between the walls. */
    public final double size;
    Field(String label, double size) { this.label = label; this.size = size; }

    /** The field a robot had before one could be chosen. */
    public static Field first(RobotSetup.Kind kind) { return kind == RobotSetup.Kind.FORAGER ? BIOBUZZ : kind.launches ? BALLS : BLOCKS; }
}
