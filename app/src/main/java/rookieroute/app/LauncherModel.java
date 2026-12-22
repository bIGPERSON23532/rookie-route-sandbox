package rookieroute.app;

import static rookieroute.app.RobotModel.BODY_Y;
import static rookieroute.app.RobotModel.LENGTH;
import static rookieroute.app.RobotModel.TOP;
import static rookieroute.app.Solid.chain;
import static rookieroute.app.Solid.move;
import static rookieroute.app.Solid.turn;
import static rookieroute.sim.LauncherShape.*;

import javafx.scene.Group;
import javafx.scene.transform.Rotate;
import rookieroute.sim.LauncherShape;
import rookieroute.sim.RobotState;
import rookieroute.sim.World;

/** What the intake, the ramp full of balls and the launcher look like. LauncherShape has the places. */
final class LauncherModel implements RobotModel.Moving {
    /** Half the width of the channel the balls wait in, and where the launcher's side plates are. */
    private static final double CHANNEL = 0.043, PLATE = 0.07;

    private final Rotate intake = new Rotate(0, Rotate.Z_AXIS), wheel = new Rotate(0, Rotate.Z_AXIS), feeder = new Rotate(0, Rotate.Z_AXIS);
    private final Rotate[] corners = {new Rotate(0, Rotate.Y_AXIS), new Rotate(0, Rotate.Y_AXIS)};

    /** Two rails and a back, open at the front for the balls. */
    static void chassis(Solid body, Solid hub) {
        for (int side : new int[] {-1, 1}) body.box("body", LENGTH, 0.074, 0.05, 0, BODY_Y, side * 0.145, 0.022);
        body.box("body", 0.12, 0.074, 0.3, -LENGTH / 2 + 0.075, BODY_Y, 0, 0.02).box("frame", 0.3, 0.012, 0.27, -0.01, 0.05, 0, 0.004);
        hub.box("hub", 0.13, 0.03, 0.05, -0.02, TOP + 0.013, 0.145, 0.01);
        for (int i = 0; i < 4; i++) hub.at(chain(move(-0.056 + i * 0.024, TOP + 0.0286, 0.145), turn(90, Rotate.X_AXIS))).rod("hole", 0.006, 0.001, 0, 0, 0);
    }

    LauncherModel(RobotModel robot) {
        // The ramp, a ball's radius under the path
        double run = RAMP[0] - TOP_END[0], rise = TOP_END[1] - RAMP[1], length = Math.hypot(run, rise);
        Solid ramp = new Solid().at(chain(move((RAMP[0] + TOP_END[0]) / 2, (RAMP[1] + TOP_END[1]) / 2, 0), turn(-Math.toDegrees(Math.atan2(rise, run)), Rotate.Z_AXIS)));
        ramp.box("frame", length + 0.05, 0.008, 2 * CHANNEL + 0.02, 0, -BALL - 0.006, 0, 0.003);
        for (int side : new int[] {-1, 1}) ramp.box("body", length + 0.05, 0.05, 0.01, 0, -0.018, side * (CHANNEL + 0.005), 0.004);
        ramp.at(Solid.HERE);
        for (int side : new int[] {-1, 1}) ramp.box("frame", 0.02, 0.06, 0.012, 0.06, 0.082, side * (CHANNEL + 0.006), 0.004);

        // The roller across the front
        Solid roller = new Solid().rod("frame", 0.008, 0.25, 0, 0, 0);
        int discs = 5;
        for (int i = 0; i < discs; i++) {
            double z = ((i + 0.5) / discs - 0.5) * 0.225;
            roller.at(Solid.HERE).rod("frame", 0.018, 0.034, 0, 0, z);
            for (int k = 0; k < 6; k++) roller.at(chain(move(0, 0, z), turn(k * 60 + i * 12, Rotate.Z_AXIS))).box("rubber", 0.03, 0.011, 0.03, 0.028, 0, 0, 0.005);
        }
        Group rolling = robot.part(World.INTAKE, roller);
        rolling.getTransforms().addAll(move(ROLLER[0], ROLLER[1], 0), intake);
        Group motor = robot.part(World.INTAKE, new Solid().rod("hub", 0.021, 0.07, 0.1, TOP + 0.016, -0.14).box("frame", 0.03, 0.02, 0.02, 0.1, TOP, -0.14, 0.004));

        // The launcher: two plates, the wheel between them, and a hood in front that the ball rolls along
        Solid tower = new Solid();
        for (int side : new int[] {-1, 1}) {
            tower.box("body", 0.15, 0.27, 0.01, -0.145, TOP + 0.125, side * PLATE, 0.0045);
            for (int i = 0; i < 4; i++) tower.rod("hole", 0.009, 0.0108, -0.195, TOP + 0.03 + i * 0.05, side * PLATE);
        }
        tower.at(chain(move(MUZZLE[0] + BALL + 0.014, MUZZLE[1] - 0.045, 0), turn(-(90 - Math.toDegrees(ANGLE)), Rotate.Z_AXIS))).box("frame", 0.008, 0.12, 2 * PLATE - 0.012, 0, 0, 0, 0.003);
        tower.at(Solid.HERE).rod("hub", 0.022, 0.06, WHEEL[0], WHEEL[1], -PLATE - 0.032).rod("frame", 0.007, 2 * PLATE + 0.02, WHEEL[0], WHEEL[1], 0);
        Group standing = robot.part(World.LAUNCHER, tower);
        Solid disc = new Solid().rod("rubber", WHEEL[2], 0.05, 0, 0, 0).rod("frame", WHEEL[2] * 0.66, 0.053, 0, 0, 0);
        for (int i = 0; i < 5; i++) disc.at(chain(turn(i * 72, Rotate.Z_AXIS), move(WHEEL[2] * 0.42, 0, 0))).rod("hole", 0.006, 0.0538, 0, 0, 0);
        Group spinning = robot.part(World.LAUNCHER, disc);
        spinning.getTransforms().addAll(move(WHEEL[0], WHEEL[1], 0), wheel);

        // The feeding wheel: paddles on both sides of the ball
        Solid paddles = new Solid().rod("hub", 0.01, 0.12, 0, 0, 0);
        for (int side : new int[] {-1, 1}) for (int k = 0; k < 4; k++) paddles.at(chain(move(0, 0, side * 0.05), turn(k * 90, Rotate.Z_AXIS))).box("wheel", FEEDER[2], 0.014, 0.012, FEEDER[2] / 2, 0, 0, 0.005);
        Group feeding = robot.part(World.FEEDER, paddles);
        feeding.getTransforms().addAll(move(FEEDER[0], FEEDER[1], 0), feeder);
        robot.node.getChildren().addAll(ramp.build(robot.paint), rolling, motor, standing, spinning, feeding);

        // A small upright roller in each front corner
        for (int i = 0; i < 2; i++) {
            Solid corner = new Solid();
            for (int k = 0; k < 4; k++) corner.at(turn(k * 90, Rotate.Y_AXIS)).box("rubber", 0.022, 0.03, 0.009, 0.013, 0, 0, 0.004);
            corner.at(turn(90, Rotate.X_AXIS)).rod("hub", 0.01, 0.05, 0, 0, 0);
            Group turning = robot.part(i == 0 ? World.LEFT_CORNER : World.RIGHT_CORNER, corner);
            turning.getTransforms().addAll(move(LENGTH / 2 + 0.008, 0.062, (i == 0 ? -1 : 1) * 0.138), corners[i]);
            robot.node.getChildren().add(turning);
        }
    }

    private static final double[] TOP_END = LauncherShape.TOP;

    @Override public void show(RobotState state) {
        intake.setAngle(Math.toDegrees(state.intake()) % 360);
        wheel.setAngle(-Math.toDegrees(state.launcher()) % 360);
        feeder.setAngle(Math.toDegrees(state.feeder()) % 360);
        corners[0].setAngle(-Math.toDegrees(state.intake()) % 360);
        corners[1].setAngle(Math.toDegrees(state.intake()) % 360);
    }
}
