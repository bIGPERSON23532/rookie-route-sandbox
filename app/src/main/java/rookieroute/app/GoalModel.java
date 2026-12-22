package rookieroute.app;

import static rookieroute.app.Solid.chain;
import static rookieroute.app.Solid.move;
import static rookieroute.app.Solid.turn;
import static rookieroute.sim.GoalShape.*;

import javafx.scene.Group;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.transform.Rotate;
import rookieroute.sim.GoalState;

/** The tipping goal in the middle of the field: two blue baskets on a stand. GoalShape has the sizes. */
final class GoalModel {
    final Group node;
    private final Rotate tilt = new Rotate(0, Rotate.Z_AXIS);

    GoalModel(Look look) {
        Solid stand = new Solid().rod("stand", LEG * 0.42, 2 * FOOT_Y + LEG, 0, BAR_UP, 0);
        double length = Math.hypot(FOOT_X, BAR_UP), lean = Math.toDegrees(Math.atan2(FOOT_X, BAR_UP));
        for (int side : new int[] {-1, 1}) for (int foot : new int[] {-1, 1}) {
            stand.at(chain(move(foot * FOOT_X / 2, BAR_UP / 2, side * FOOT_Y), turn(foot * lean, Rotate.Z_AXIS))).box("stand", LEG, length, LEG, 0, 0, 0, 0.01);
            stand.at(Solid.HERE).box("stand", 0.09, 0.012, 0.07, foot * FOOT_X, 0.006, side * FOOT_Y, 0.005);
        }
        Solid baskets = new Solid();
        for (int side : new int[] {-1, 1}) {
            baskets.at(chain(move(side * REACH, 0, 0), turn(-side * Math.toDegrees(TILT), Rotate.Z_AXIS)));
            baskets.box("goal", WIDE + 2 * THICK, THICK, LONG + 2 * THICK, 0, -(DEEP + THICK) / 2, 0, 0.009);
            for (int end : new int[] {-1, 1}) {
                baskets.box("goal", THICK, DEEP + THICK, LONG + 2 * THICK, end * (WIDE + THICK) / 2, -THICK / 2, 0, 0.009);
                baskets.box("goal", WIDE + 2 * THICK, DEEP + THICK, THICK, 0, -THICK / 2, end * (LONG + THICK) / 2, 0.009);
            }
        }
        baskets.at(Solid.HERE);
        for (int end : new int[] {-1, 1}) baskets.box("arm", 2 * REACH, 0.03, 0.014, 0, 0, end * (LONG / 2 + THICK + 0.009), 0.006);
        PhongMaterial grey = new PhongMaterial(look.wall), blue = new PhongMaterial(look.goal);
        Group swinging = baskets.build(c -> c.equals("goal") ? blue : grey);
        swinging.getTransforms().addAll(move(0, BAR_UP, 0), tilt);
        node = new Group(stand.build(c -> grey), swinging);
    }

    void show(GoalState state) { tilt.setAngle(Math.toDegrees(state.tilt())); }
}
