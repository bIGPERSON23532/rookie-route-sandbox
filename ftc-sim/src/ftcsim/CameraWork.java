package ftcsim;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Cameras that are on. On a real robot they work in the background. Here a host runs them while the program waits, so
 * the picture on the screen keeps up even if the program doesn't ask what the camera sees.
 */
public final class CameraWork {
    private static final List<Runnable> CAMERAS = new CopyOnWriteArrayList<Runnable>();

    private CameraWork() {}

    public static void add(Runnable camera) { CAMERAS.add(camera); }
    public static void remove(Runnable camera) { CAMERAS.remove(camera); }
    /** Call before a program runs, in case the last one left a camera on. */
    public static void clear() { CAMERAS.clear(); }
    public static boolean isEmpty() { return CAMERAS.isEmpty(); }
    public static void run() { for (Runnable camera : CAMERAS) camera.run(); }
}
