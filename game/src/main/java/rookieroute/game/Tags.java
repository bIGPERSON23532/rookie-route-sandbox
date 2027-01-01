package rookieroute.game;

import static rookieroute.game.Sizes.*;

/** The AprilTags under the CELLS: what they look like and where they are. */
public final class Tags {
    private Tags() {}

    /** The squares inside tags 30 to 45, 36 bits each from the AprilTag project's 36h11 family (see THIRD-PARTY-NOTICES), and where each bit goes. */
    private static final long[] CODES = {0xe2cfda160L, 0x2ff497c63L, 0x47240671bL, 0x5047a2e55L, 0x635ca87c7L, 0x691254166L, 0x68f43d94aL, 0x6ef24bdb6L, 0x8cdd8f886L, 0x9de96b718L, 0xaff6e5a8aL, 0xbae46f029L, 0xd225b6d59L, 0xdf8ba8c01L, 0xe3744a22fL, 0xfbb59375dL};
    private static final int[] BIT_X = {1, 2, 3, 4, 5, 2, 3, 4, 3, 6, 6, 6, 6, 6, 5, 5, 5, 4, 6, 5, 4, 3, 2, 5, 4, 3, 4, 1, 1, 1, 1, 1, 2, 2, 2, 3};
    private static final int[] BIT_Y = {1, 1, 1, 1, 1, 2, 2, 2, 3, 1, 2, 3, 4, 5, 2, 3, 4, 3, 6, 6, 6, 6, 6, 5, 5, 5, 4, 6, 5, 4, 3, 2, 5, 4, 3, 4};

    /** Which of the 8 by 8 squares are white, by row from the top and column from the left. The outer ones are all black. */
    public static boolean[][] white(int id) {
        boolean[][] white = new boolean[8][8];
        for (int i = 0; i < 36; i++) white[BIT_Y[i]][BIT_X[i]] = (CODES[id - FIRST_TAG_RED_FAR] >> 35 - i & 1) == 1;
        return white;
    }

    /** The first of the four tags under a CELL. End is 1 for the CELL away from the audience and -1 for the other. */
    public static int first(Alliance a, int end) {
        return a == Alliance.RED ? end > 0 ? FIRST_TAG_RED_FAR : FIRST_TAG_RED_AUDIENCE : end > 0 ? FIRST_TAG_BLUE_FAR : FIRST_TAG_BLUE_AUDIENCE;
    }

    /**
     * Where the corners of one of the four are on its HIVE, in inches from the pivot: across, along to the far side, and up,
     * from the tag's top left corner clockwise. A tag faces down and its bottom edge is nearest to the pivot.
     */
    public static double[][] corners(int end, int place, double half) {
        double x = -end * TAG_ACROSS[place], y = end * TAG_OUT;
        return new double[][] {{x + end * half, y + end * half, TAG_UP}, {x - end * half, y + end * half, TAG_UP}, {x - end * half, y - end * half, TAG_UP}, {x + end * half, y - end * half, TAG_UP}};
    }
}
