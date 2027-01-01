package rookieroute.sim;

import java.util.List;
import java.util.Map;

/** The wheels and what they do to the robot: two sides of a tank drive, or four mecanum wheels. */
final class Wheels {
    static final double MAX_SPEED = 1.5;
    private static final double TANK_WIDTH = 0.38;
    /** Rollers slip, so a mecanum robot goes sideways more slowly than forward with the same power. */
    private static final double STRAFE_SPEED = 0.8;
    /** Metres from the middle to a mecanum wheel, along plus across. What turns the robot. */
    private static final double TURN_ARM = 0.36;
    /** How quickly wheels catch up with the power, and how slowly they stop when they roll freely, in seconds. */
    private static final double RESPONSE_TIME = 0.12, COAST_TIME = 0.6;

    private final boolean mecanum;
    /** Left then right, or front left, back left, front right, back right. */
    private final List<Motor> motors;
    /** Metres a second forward and to the robot's right, and radians a second to the left. */
    double forward, sideways, turn;

    /** Speed compared with a full battery, and how much faster the left side is than the right. */
    private final double battery, pull;
    private final Build build;

    Wheels(boolean mecanum, Map<String, Motor> all, Build build, double battery, double pull) {
        this.build = build;
        this.mecanum = mecanum;
        this.battery = battery;
        this.pull = pull;
        String[] ids = mecanum ? new String[] {World.FRONT_LEFT, World.BACK_LEFT, World.FRONT_RIGHT, World.BACK_RIGHT} : new String[] {World.LEFT, World.RIGHT};
        motors = java.util.stream.IntStream.range(0, ids.length).mapToObj(i -> new Motor(i < ids.length / 2 ? -1 : 1, build.fastest() * build.ticksPerMetre())).toList(); // the left side is mounted mirrored
        for (int i = 0; i < ids.length; i++) all.put(ids[i], motors.get(i));
    }

    void step(double seconds) {
        if (mecanum) {
            double fl = roll(motors.get(0), seconds), bl = roll(motors.get(1), seconds), fr = roll(motors.get(2), seconds), br = roll(motors.get(3), seconds);
            forward = (fl + bl + fr + br) / 4;
            sideways = (fl - bl - fr + br) / 4 * STRAFE_SPEED;
            turn = (fr + br - fl - bl) / 4 / (TURN_ARM + (build.length() + build.width()) / 2 - World.ROBOT_SIZE);
        } else {
            double left = roll(motors.get(0), seconds), right = roll(motors.get(1), seconds);
            forward = (left + right) / 2;
            sideways = 0;
            turn = (right - left) / (TANK_WIDTH + build.width() - World.ROBOT_SIZE);
        }
    }

    /** A wheel's speed after this step. Forward is positive. */
    private double roll(Motor m, double seconds) {
        m.correct(m.speed * m.mounting * build.ticksPerMetre(), seconds);
        double now = m.powerNow();
        double time = now == 0 && !m.brake ? COAST_TIME : RESPONSE_TIME * Math.max(0.6, build.drives()); // a fast gearing is slow to get going
        m.speed += (now * m.mounting * build.fastest() * battery * (1 - m.mounting * pull / 2) - m.speed) * (1 - Math.exp(-seconds / time));
        m.ticks += m.speed * m.mounting * build.ticksPerMetre() * seconds;
        return m.speed;
    }

    /** How far each wheel has rolled forward: front left, back left, front right, back right. */
    double[] rolled() {
        double[] rolled = new double[4];
        for (int i = 0; i < 4; i++) { Motor m = motors.get(mecanum ? i : i / 2); rolled[i] = m.ticks * m.mounting / build.ticksPerMetre(); }
        return rolled;
    }
}
