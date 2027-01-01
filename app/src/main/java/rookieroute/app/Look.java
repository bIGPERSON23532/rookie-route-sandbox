package rookieroute.app;

import java.util.Map;
import javafx.scene.paint.Color;
import rookieroute.sim.PieceColor;

/** The colours of the 3D view in each theme. The window's own colours are in app.css. */
enum Look {
    DARK("#14171b", "#4d545e", "#565d68", "#a9adb6", "#7d828c", "#4d8dff", 0.75, Map.of("body", "#f2f3f5", "frame", "#a9adb6", "wheel", "#5d626b", "rubber", "#34373d", "hole", "#6f747e", "hub", "#8d929c", "front", "#f0603a")),
    LIGHT("#f3f4f8", "#b9bdc8", "#a3a8b5", "#8a8f98", "#6d727a", "#1c62e0", 0.2, Map.of("body", "#24262b", "frame", "#6a6f79", "wheel", "#7d828c", "rubber", "#3b3e45", "hole", "#6d727c", "hub", "#50545d", "front", "#f0603a"));

    static final Color RED = Color.web("#f0603a");

    final Color ground;
    final Color dot;
    final Color wall;
    /** Blocks come in two greys. */
    final Color block, otherBlock;
    /** Blue is only for the goal, and for a blue block once there is a sensor that can tell. */
    final Color goal;
    final Color ball, ballHole;
    /** How dark the soft spot under the robot is. */
    final double spot;
    private final Map<String, String> parts;

    Look(String ground, String dot, String wall, String block, String otherBlock, String goal, double spot, Map<String, String> parts) {
        this.ground = Color.web(ground);
        this.dot = Color.web(dot);
        this.wall = Color.web(wall);
        this.block = Color.web(block);
        this.otherBlock = Color.web(otherBlock);
        this.goal = Color.web(goal);
        this.ball = this.block.interpolate(this.ground, 0.0);
        this.ballHole = this.wall.darker();
        this.spot = spot;
        this.parts = parts;
    }

    /** Blocks and balls have these while the robot has a color sensor or a camera. */
    Color piece(PieceColor color) { return Color.rgb(color.rgb >> 16, color.rgb >> 8 & 0xFF, color.rgb & 0xFF); }

    Color part(String name) { return Color.web(parts.get(name)); }
}
