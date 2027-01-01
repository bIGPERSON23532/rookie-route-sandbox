package ftcsim;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The AprilTags around the simulated field, one above the middle of each wall. Their numbers, names and sizes are the
 * SDK's sample tags; the places are our own. The camera, the drawing and getCurrentGameTagLibrary() all use this list.
 */
public final class FieldTag {
    /** Metres from the middle of the field to a wall, and from the floor to the middle of a tag (9 inches). */
    private static final double WALL = 1.83, HIGH = 0.2286;

    public final int id;
    public final String name;
    /** Inches from one edge of the black square to the other. */
    public final double inches;
    /** Metres from the middle of the field: x to the right, y away from the drivers, z up. */
    public final double x, y, z;
    /** Degrees from the x axis to the way the tag looks. */
    public final double facing;

    private FieldTag(int id, String name, double inches, double x, double y, double facing) {
        this.id = id;
        this.name = name;
        this.inches = inches;
        this.x = x;
        this.y = y;
        this.z = HIGH;
        this.facing = facing;
    }

    public static final List<FieldTag> ALL = Collections.unmodifiableList(Arrays.asList(
            new FieldTag(585, "C3PO", 6, 0, WALL, -90),
            new FieldTag(586, "K9", 6, WALL, 0, 180),
            new FieldTag(584, "Number 5", 4, -WALL, 0, 0),
            new FieldTag(583, "Robbie", 2, 0, -WALL, 90)));

    /** The tags under the CELLS of the BIOBUZZ HIVES are this wide, and have these numbers. */
    private static final double UNDER_CELLS = 3.25;
    private static final int FIRST = 30, LAST = 45;

    /** Inches from one edge of the black square to the other, or 0 if no field has this tag. */
    public static double inches(int id) {
        FieldTag tag = find(id);
        return tag != null ? tag.inches : id >= FIRST && id <= LAST ? UNDER_CELLS : 0;
    }

    public double metres() { return inches * 0.0254; }

    /** The tag with this number, or null. */
    public static FieldTag find(int id) {
        for (FieldTag tag : ALL) if (tag.id == id) return tag;
        return null;
    }
}
