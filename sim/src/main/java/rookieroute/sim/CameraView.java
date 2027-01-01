package rookieroute.sim;

import java.util.ArrayList;
import java.util.List;

/** One picture of a camera: where everything was when it was taken, and what the student's code found in it. */
public record CameraView(RobotSetup.Sensor camera, String name, FieldState field, List<Mark> marks, Frame frame) {
    /** What code made of the picture: red, green and blue of each pixel, row by row. Null if code doesn't work on pixels. */
    public record Frame(int width, byte[] pixels) { public int height() { return pixels.length / 3 / width; } }
    /** A closed line in the picture, with x and y of each corner, in a picture of RobotBridge.CAMERA_WIDTH by CAMERA_HEIGHT. */
    public record Mark(int color, String label, double[] corners) {}

    /** Reads the text CameraMarks makes. Anything that isn't right is left out, because it comes from the student's process. */
    static List<Mark> read(String text) {
        List<Mark> marks = new ArrayList<>();
        for (String line : text.split("\n")) {
            String[] parts = line.split("\t");
            if (parts.length < 2 || parts[0].length() < 7) continue;
            try {
                double[] corners = new double[2 * (parts.length - 1)];
                for (int i = 1; i < parts.length; i++) {
                    String[] corner = parts[i].split(",");
                    corners[2 * i - 2] = Integer.parseInt(corner[0]);
                    corners[2 * i - 1] = Integer.parseInt(corner[1]);
                }
                marks.add(new Mark(Integer.parseInt(parts[0].substring(0, 6), 16), parts[0].substring(7), corners));
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException wrong) { /* cut off */ }
        }
        return marks;
    }
}
