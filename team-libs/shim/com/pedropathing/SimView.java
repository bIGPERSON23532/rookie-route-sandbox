package com.pedropathing;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Vector2D;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.PathSegment;

/** Simulator only, not part of Pedro Pathing: shows where a follower thinks the robot is, and the path it follows. */
public final class SimView {
    private static final int POINTS = 40;

    public interface Screen { void show(String kind, double[] numbers); }

    private static Screen screen;
    private static Path shown;

    private SimView() {}

    public static void connect(Screen to) {
        screen = to;
        shown = null;
    }

    /** team-libs/build.gradle.kts puts a call to this at the end of Follower.update(). */
    public static void update(Follower follower) {
        if (screen == null) return;
        Path path = follower.currentPath();
        if (path != null && path != shown) { // at its end the path stays on the field
            shown = path;
            screen.show("path", points(path));
        }
        Pose pose = follower.pose();
        screen.show("pose", new double[] {pose.x(), pose.y(), pose.heading()});
    }

    private static double[] points(Path path) {
        java.util.List<PathSegment> segments = path.getSegments();
        double[] numbers = new double[segments.size() * (POINTS + 1) * 2];
        int at = 0;
        for (PathSegment segment : segments) {
            for (int i = 0; i <= POINTS; i++) {
                Vector2D point = segment.curve.get(i / (double) POINTS);
                numbers[at++] = point.x();
                numbers[at++] = point.y();
            }
        }
        return numbers;
    }
}
