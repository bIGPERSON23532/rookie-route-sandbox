package rookieroute.vision;

import android.graphics.Canvas;
import android.util.Size;
import ftcsim.CameraMarks;
import ftcsim.CameraReader;
import ftcsim.NotInSimulatorException;
import ftcsim.Pictures;
import ftcsim.RobotBridge;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.firstinspires.ftc.robotcore.internal.camera.calibration.CameraCalibration;
import org.firstinspires.ftc.vision.VisionProcessor;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.MatOfPoint3f;
import org.opencv.core.Point;
import org.opencv.core.Point3;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.ArucoDetector;
import org.opencv.objdetect.DetectorParameters;
import org.opencv.objdetect.Objdetect;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;
import rookieroute.game.Photo;
import rookieroute.game.Sizes;

/**
 * The robot's camera: draws what it sees, and finds AprilTags in it with OpenCV. Or passes on a laptop's own camera, if the
 * person allowed it. Nothing is kept or sent anywhere but to the app's window. Works in the process that runs student code.
 */
public final class Eye extends Pictures {
    /** Where OpenCV's library is. */
    public static final String LIBRARY = "rookieroute.opencv";
    /** The app shows pictures at half their size. */
    private static final int SHOWN_WIDTH = 320;

    private static Eye eye;
    private static boolean loaded;

    private final boolean real;
    private VideoCapture webcam;
    private Photo photo;
    /** The picture that was drawn last, from what, and how big. */
    private double[] drawnFrom;
    private final Mat drawn = new Mat();
    private double[] taggedFrom, tagged;
    private ArucoDetector finder;
    private boolean ownProcessor;

    private Eye(boolean real) { this.real = real; }

    /** Call before a program runs. Real means the laptop's own camera instead of the robot's. Without OpenCV's library, programs are told so when they need it. */
    public static void open(boolean real) {
        eye = null;
        use(load() ? eye = new Eye(real) : null);
    }

    /** True if OpenCV can be used. It is loaded the first time. */
    private static synchronized boolean load() {
        String path = System.getProperty(LIBRARY, "");
        if (!loaded && !path.isEmpty() && new File(path).isFile()) { System.load(path); loaded = true; }
        return loaded;
    }

    public static CameraCalibration lens(int width, int height) { float f = (float) (Photo.FOCAL * width / Photo.FOCAL_WIDTH); return new CameraCalibration(new Size(width, height), f, f, width / 2f, height / 2f); }

    /** The picture as RGBA. It may be changed, and is the same one until the next picture. */
    public static Mat picture(double[] state, int width, int height) {
        if (eye == null) throw new NotInSimulatorException("OpenCV");
        return eye.look(state, width, height);
    }

    private Mat look(double[] state, int width, int height) {
        if (state == drawnFrom && drawn.cols() == width && drawn.rows() == height) return drawn;
        drawnFrom = state;
        if (real) { fromWebcam(width, height); return drawn; }
        if (photo == null || photo.width != width || photo.height != height) photo = new Photo(width, height);
        int[] pixels = photo.take(Photo.Scene.read(scene(state)));
        byte[] bytes = new byte[4 * pixels.length];
        for (int i = 0, at = 0; i < pixels.length; i++) { int p = pixels[i]; bytes[at++] = (byte) (p >> 16); bytes[at++] = (byte) (p >> 8); bytes[at++] = (byte) p; bytes[at++] = -1; }
        drawn.create(height, width, CvType.CV_8UC4);
        drawn.put(0, 0, bytes);
        return drawn;
    }

    private void fromWebcam(int width, int height) {
        if (webcam == null) {
            webcam = new VideoCapture(0, Videoio.CAP_DSHOW);
            webcam.set(Videoio.CAP_PROP_FRAME_WIDTH, width);
            webcam.set(Videoio.CAP_PROP_FRAME_HEIGHT, height);
        }
        Mat taken = new Mat();
        if (!webcam.isOpened() || !webcam.read(taken) || taken.empty()) throw new IllegalArgumentException("This computer's camera didn't answer. Another program may be using it, or Windows may not allow it");
        Imgproc.cvtColor(taken, taken, Imgproc.COLOR_BGR2RGBA);
        if (taken.cols() == width && taken.rows() == height) taken.copyTo(drawn); else Imgproc.resize(taken, drawn, new org.opencv.core.Size(width, height));
        taken.release();
    }

    /** The last shape in a camera's numbers describes the scene. */
    private static double[] scene(double[] state) {
        for (int at = RobotBridge.CAMERA_SHAPES; at < state.length; at += 2 + 2 * (int) state[at + 1]) if (state[at] == RobotBridge.CAMERA_SCENE) return Arrays.copyOfRange(state, at + 2, state.length);
        throw new IllegalStateException("no scene");
    }

    /* ---- Tags ---- */

    @Override public double[] withTags(double[] picture, int width, int height) {
        if (!real && scene(picture)[0] == 0) return picture; // the practice field's tags come with the numbers
        if (taggedFrom == picture) return tagged;
        Mat grey = new Mat(), ids = new Mat();
        List<Mat> corners = new ArrayList<>();
        Imgproc.cvtColor(look(picture, width, height), grey, Imgproc.COLOR_RGBA2GRAY);
        finder().detectMarkers(grey, corners, ids);
        double[] found = picture.clone();
        Arrays.fill(found, 1, RobotBridge.CAMERA_SHAPES, 0);
        int next = 1;
        for (int i = 0; i < corners.size() && next < RobotBridge.CAMERA_SHAPES; i++) {
            int id = (int) ids.get(i, 0)[0];
            double inches = ftcsim.FieldTag.inches(id);
            if (inches == 0) continue;
            double h = inches * Sizes.INCH / 2;
            Point[] four = new Point[4]; // OpenCV has these tags upside down
            for (int k = 0; k < 4; k++) { double[] at = corners.get(i).get(0, (k + 2) % 4); four[k] = new Point(at[0], at[1]); }
            Mat turn = new Mat(), place = new Mat();
            // This method wants the corners from the top left, with up positive.
            if (!Calib3d.solvePnP(new MatOfPoint3f(new Point3(-h, h, 0), new Point3(h, h, 0), new Point3(h, -h, 0), new Point3(-h, -h, 0)), new MatOfPoint2f(four), matrix(width, height), new MatOfDouble(), turn, place, false, Calib3d.SOLVEPNP_IPPE_SQUARE)) continue;
            double[] r = rotation(turn);
            for (int row = 0; row < 3; row++) { r[3 * row + 1] = -r[3 * row + 1]; r[3 * row + 2] = -r[3 * row + 2]; } // ours has down positive
            found[next] = id;
            System.arraycopy(numbers(place, r), 0, found, next + 1, 6);
            next += RobotBridge.CAMERA_TAG_LENGTH;
        }
        taggedFrom = picture;
        return tagged = found;
    }

    private ArucoDetector finder() {
        if (finder != null) return finder;
        finder = new ArucoDetector(Objdetect.getPredefinedDictionary(Objdetect.DICT_APRILTAG_36h11));
        DetectorParameters p = finder.getDetectorParameters();
        p.set_cornerRefinementMethod(Objdetect.CORNER_REFINE_SUBPIX);
        p.set_cornerRefinementWinSize(3);
        finder.setDetectorParameters(p);
        return finder;
    }

    private static Mat matrix(int width, int height) {
        double focal = Photo.FOCAL * width / Photo.FOCAL_WIDTH;
        Mat m = Mat.eye(3, 3, CvType.CV_64F);
        m.put(0, 0, focal); m.put(1, 1, focal); m.put(0, 2, (width - 1) / 2.0); m.put(1, 2, (height - 1) / 2.0);
        return m;
    }
    private static double[] rotation(Mat turn) { Mat r = new Mat(); Calib3d.Rodrigues(turn, r); double[] all = new double[9]; r.get(0, 0, all); return all; }
    /** Place, and turns around the down, right and forward axes. */
    private static double[] numbers(Mat place, double[] r) {
        return new double[] {place.get(0, 0)[0], place.get(1, 0)[0], place.get(2, 0)[0], Math.atan2(r[2], r[8]), Math.asin(Math.max(-1, Math.min(1, -r[5]))), Math.atan2(r[3], r[4])};
    }

    @Override public double[] solve(double[] on, double[] inPicture, int width, int height) {
        Point3[] places = new Point3[on.length / 3];
        Point[] pixels = new Point[places.length];
        for (int i = 0; i < places.length; i++) { places[i] = new Point3(on[3 * i], on[3 * i + 1], on[3 * i + 2]); pixels[i] = new Point(inPicture[2 * i] - 0.5, inPicture[2 * i + 1] - 0.5); }
        MatOfPoint3f object = new MatOfPoint3f(places);
        MatOfPoint2f image = new MatOfPoint2f(pixels);
        // Flat things seen from far away can often be turned two ways. The one that fits the corners better is right.
        List<Mat> turns = new ArrayList<>(), all = new ArrayList<>();
        Calib3d.solvePnPGeneric(object, image, matrix(width, height), new MatOfDouble(), turns, all, false, Calib3d.SOLVEPNP_IPPE);
        Mat turn = new Mat(), place = new Mat();
        if (Calib3d.solvePnP(object, image, matrix(width, height), new MatOfDouble(), turn, place, false, Calib3d.SOLVEPNP_SQPNP)) { turns.add(turn); all.add(place); }
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < turns.size(); i++) {
            Calib3d.solvePnPRefineLM(object, image, matrix(width, height), new MatOfDouble(), turns.get(i), all.get(i));
            MatOfPoint2f again = new MatOfPoint2f();
            Calib3d.projectPoints(object, turns.get(i), all.get(i), matrix(width, height), new MatOfDouble(), again);
            double error = all.get(i).get(2, 0)[0] > 0 ? Core.norm(again, image) : Double.MAX_VALUE; // not behind the camera
            if (error < least) { least = error; best = i; }
        }
        return numbers(all.get(best), rotation(turns.get(best)));
    }

    /* ---- A program's own processors ---- */

    @Override public CameraReader reader(VisionProcessor processor) {
        ownProcessor = true;
        return new CameraReader() {
            private int width, height;
            private boolean ready;
            private Object context;
            private boolean worked;
            @Override public void attach(Runnable newest, int width, int height) { this.width = width; this.height = height; }
            @Override public void see(double[] picture) {
                if (!ready) { processor.init(width, height, lens(width, height)); ready = true; }
                context = processor.processFrame(look(picture, width, height), (long) picture[0] * 1000000L);
                worked = true;
            }
            @Override public void draw(CameraMarks marks) { if (worked) processor.onDrawFrame(new Canvas(marks, width, height), width, height, 1, 1, context); }
        };
    }

    @Override public void done(RobotBridge bridge, String camera, double[] picture) { if ((ownProcessor || real) && !drawn.empty()) show(bridge, camera, (int) picture[0], drawn); }

    /** Shows what a program made of a picture. */
    public static void show(RobotBridge bridge, String camera, int time, Mat picture) {
        Mat small = new Mat(), rgb = new Mat();
        int height = Math.max(1, picture.rows() * SHOWN_WIDTH / picture.cols());
        Imgproc.resize(picture, small, new org.opencv.core.Size(SHOWN_WIDTH, height), 0, 0, Imgproc.INTER_AREA);
        if (small.depth() != CvType.CV_8U) Core.convertScaleAbs(small, small);
        switch (small.channels()) { case 1 -> Imgproc.cvtColor(small, rgb, Imgproc.COLOR_GRAY2RGB); case 4 -> Imgproc.cvtColor(small, rgb, Imgproc.COLOR_RGBA2RGB); default -> small.copyTo(rgb); }
        byte[] bytes = new byte[3 * SHOWN_WIDTH * height];
        rgb.get(0, 0, bytes);
        bridge.showFrame(camera, time, SHOWN_WIDTH, bytes);
        small.release(); rgb.release();
    }
}
