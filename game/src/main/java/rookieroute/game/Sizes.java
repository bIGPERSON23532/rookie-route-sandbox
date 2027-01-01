package rookieroute.game;

/**
 * The field's sizes in inches. "Manual" is the 2026-27 Competition Manual, "checklist" the Field Acceptance Checklist,
 * and "model" is measured in the official 3D model of the field (version 27.2), which the manual calls the official
 * representation. Places are measured from the middle of the field on top of the tiles: x to the blue side, y away from
 * the audience, z up. Blue places are given; red is the same field turned half around.
 */
public final class Sizes {
    private Sizes() {}
    public static final double INCH = 0.0254;

    /** Between the inner faces of the walls (model), and how high the walls are (model). */
    public static final double INSIDE = 141.3, WALL_HIGH = 11.83;
    /** One tile, and the whole floor (model). */
    public static final double TILE = 23.53;

    /* Pieces: manual 9.8. */
    public static final double POLLEN = 2.8, NECTAR = 3.6;
    public static final int ALL_POLLEN = 40, NECTAR_EACH = 8;

    /* The HIVES' frame: manual 9.6 and model. */
    public static final double FRAME_X = 49.46, FRAME_Y = 38.95, TUBE = 1, TOP_BAR = 24, TOP_BAR_Z = 41.45;
    /** Where the middle of a leg starts and ends. */
    public static final double[] LEG_FOOT = {23.75, 18.45, 0.55}, LEG_TOP = {12.8, 0.6, 41.1};
    public static final double FOOT_BAR_X = 23.74, FOOT_BAR_HIGH = 2.15, FOOT_BAR_WIDE = 1.98;
    public static final double PANEL_WIDE = 30.13, PANEL_HIGH = 6.46, PANEL_Y = 2.92, PANEL_Z = 37.05, PANEL_LEAN = 24.2;

    /* A HIVE: manual 9.6.1 and model. Out is away from the pivot along the HIVE, up is square to that. */
    public static final double HIVE_X = 12.76, PIVOT_Z = 43.95, TILT = 30;
    public static final double CELL_WIDE = 20.2, CELL_HIGH = 14, CELL_DEEP = 12, CELL_BACK = 9.44, CELL_MOUTH = 21.44;
    /** The bottom of a CELL, where its sides end and its roof starts, and the top of the roof. */
    public static final double CELL_FLOOR = -1.45, CELL_EAVES = 6.35, CELL_RIDGE = 12.6;
    /** How high the lower edge of a raised CELL's opening is, and how far that may be off (checklist 1.13). */
    public static final double LIP_Z = 53.5, LIP_OFF = 0.5;
    /** The HIVE tips with this many POLLEN, or with NECTAR and POLLEN (checklist 2.3 to 2.6). One POLLEN less must not tip it. */
    public static final int TIPS_POLLEN = 8, TIPS_NECTAR = 3, TIPS_WITH_NECTAR = 3;

    /* AprilTags under each CELL: manual 9.9, the SDK's tag library, and model. */
    public static final double TAG = 3.25;
    public static final double[] TAG_ACROSS = {-6.5, -2.75, 2.75, 6.5};
    public static final double TAG_OUT = 14, TAG_UP = -1.53;
    public static final int FIRST_TAG_RED_FAR = 30, FIRST_TAG_RED_AUDIENCE = 34, FIRST_TAG_BLUE_AUDIENCE = 38, FIRST_TAG_BLUE_FAR = 42;

    /* A FLOWER: manual 9.7, checklist 2.8 to 2.11, and model. Heights are the bottom and top of each ring. */
    public static final double[][] BLUE_FLOWERS = {{68.01, 23.39}, {23.39, -68.01}};
    public static final double RING_LOW_TOP = 0.35, RING_MIDDLE_BOTTOM = 3.9, RING_MIDDLE_TOP = 5.25, RING_TOP_BOTTOM = 20.25, RING_TOP_TOP = 21.4, BACKSTOP_TOP = 22.65;
    public static final double FLOWER_OPENING = 4, MIDDLE_OPENING = 3.75, LOW_HOLE = 2.79, FLOWER_OUTSIDE = 5.86, FLOWER_TOP = 21.5, RETRIEVAL_HIGH = 3.55, RETRIEVAL_DEEP = 3.57;
    /** Its four pipes stand this far to either side of its middle, towards the wall and along it, and are this thick. */
    public static final double PIPE_AT = 1.74, PIPE = 0.84;

    /* Zones: manual 9.4, 9.5 and model. Middle x, middle y, wide, deep. */
    public static final double[] BLUE_GARDEN = {58.755, 69.1, 22.69, 2}, BLUE_LOADING = {64.6, -35.255, 11, 22.69};
    public static final double[][] BLUE_GARDEN_POLLEN = {{60.6, 69.25}, {63.5, 69.25}, {66.4, 69.25}, {69.2, 69.25}};

    /* The robot: R102 and R105. */
    public static final double START_CUBE = 18, GROWN_LONG = 24, GROWN_HIGH = 29;
}
