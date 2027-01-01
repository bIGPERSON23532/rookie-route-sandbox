package rookieroute.app;

import ftcsim.FieldTag;
import java.util.Map;
import javafx.scene.Group;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;

/** An AprilTag on a white board above the field's wall, with its number below it. */
final class TagBoard {
    /** The squares inside each tag, 36 bits from the AprilTag project's 36h11 family (see THIRD-PARTY-NOTICES), and where each bit goes. */
    private static final Map<Integer, Long> CODES = Map.of(583, 0x35815525bL, 584, 0x7cd35c550L, 585, 0x2164f73a0L, 586, 0xe8b772fe0L);
    private static final int[] BIT_X = {1, 2, 3, 4, 5, 2, 3, 4, 3, 6, 6, 6, 6, 6, 5, 5, 5, 4, 6, 5, 4, 3, 2, 5, 4, 3, 4, 1, 1, 1, 1, 1, 2, 2, 2, 3};
    private static final int[] BIT_Y = {1, 1, 1, 1, 1, 2, 2, 2, 3, 1, 2, 3, 4, 5, 2, 3, 4, 3, 6, 6, 6, 6, 6, 5, 5, 5, 4, 6, 5, 4, 3, 2, 5, 4, 3, 4};
    /** The digits that are needed, three dots wide and five high. */
    private static final Map<Character, String> DIGITS = Map.of('3', "111001111001111", '4', "101101111001001", '5', "111100111001111", '6', "111100111101111", '8', "111101111101111");
    /** The black part is 8 squares wide, with one white square around it and two and a half more below for the number. */
    private static final int ACROSS = 10, SQUARE = 32, NUMBER = 80, DOT = 10;
    private static final Color WHITE = Color.web("#f2f3f5"), BLACK = Color.web("#08090a");

    private TagBoard() {}

    /** The whole picture on the board. Row 0 is the top. */
    static WritableImage picture(int id) {
        WritableImage image = new WritableImage(ACROSS * SQUARE, ACROSS * SQUARE + NUMBER);
        PixelWriter to = image.getPixelWriter();
        boolean[][] white = new boolean[8][8];
        long code = CODES.get(id);
        for (int i = 0; i < 36; i++) white[BIT_Y[i]][BIT_X[i]] = (code >> 35 - i & 1) == 1;
        for (int y = 0; y < ACROSS * SQUARE + NUMBER; y++) for (int x = 0; x < ACROSS * SQUARE; x++) {
            int row = y / SQUARE - 1, column = x / SQUARE - 1;
            boolean tag = row >= 0 && row < 8 && column >= 0 && column < 8;
            to.setColor(x, y, tag && !white[row][column] ? BLACK : WHITE);
        }
        String number = "" + id;
        int left = (ACROSS * SQUARE - (number.length() * 4 - 1) * DOT) / 2;
        for (int i = 0; i < number.length(); i++) for (int dot = 0; dot < 15; dot++) if (DIGITS.get(number.charAt(i)).charAt(dot) == '1')
            for (int y = 0; y < DOT; y++) for (int x = 0; x < DOT; x++) to.setColor(left + (i * 4 + dot % 3) * DOT + x, ACROSS * SQUARE + (dot / 3) * DOT + y, BLACK);
        return image;
    }

    static Group build(FieldTag tag, Look look) {
        double square = tag.metres() / 8, wide = ACROSS * square / 2, top = wide, bottom = -wide - square * NUMBER / SQUARE;
        TriangleMesh face = new TriangleMesh();
        float w = (float) wide, t = (float) top, b = (float) bottom;
        face.getPoints().setAll(-w, t, 0, w, t, 0, w, b, 0, -w, b, 0);
        face.getTexCoords().setAll(0, 0, 1, 0, 1, 1, 0, 1);
        face.getFaces().setAll(0, 0, 3, 3, 2, 2, 0, 0, 2, 2, 1, 1);
        PhongMaterial print = new PhongMaterial(Color.BLACK);
        print.setSelfIlluminationMap(picture(tag.id)); // easy to read in every light
        MeshView front = new MeshView(face);
        front.setMaterial(print);
        front.setCullFace(CullFace.NONE);
        // A board behind it, on two posts that stand on the wall
        Solid board = new Solid().box("wall", 2 * wide + 0.012, top - bottom + 0.012, 0.012, 0, (top + bottom) / 2, -0.0075, 0.005);
        double foot = 0.04 - tag.z;
        for (int side : new int[] {-1, 1}) board.box("wall", 0.012, bottom - foot, 0.012, side * wide * 0.7, (bottom + foot) / 2, -0.0075, 0.003);
        Group all = board.build(c -> new PhongMaterial(look.wall));
        all.getChildren().add(front);
        // Here z comes closer, so a tag that looks at the drivers isn't turned.
        all.getTransforms().addAll(Solid.move(tag.x, tag.z, -tag.y), Solid.turn(tag.facing + 90, Rotate.Y_AXIS));
        return all;
    }
}
