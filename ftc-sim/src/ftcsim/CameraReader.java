package ftcsim;

/** A processor that finds things in what a simulated camera sees. */
public interface CameraReader {
    /** The camera it belongs to now. Calling newest makes the camera pass on its newest picture, if there is one. */
    void attach(Runnable newest, int width, int height);

    /** A new picture, laid out as RobotBridge.readCamera describes. */
    void see(double[] picture);

    /** Draws what it found in the last picture. */
    void draw(CameraMarks marks);
}
