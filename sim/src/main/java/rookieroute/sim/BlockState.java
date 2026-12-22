package rookieroute.sim;

/** Where a block is: its middle, z up, and how it is turned, as a quaternion. */
public record BlockState(double x, double y, double z, double qw, double qx, double qy, double qz) {
    BlockState toward(BlockState next, double part) {
        // A quaternion and its opposite are the same turn. Mix with the nearer one.
        double side = qw * next.qw + qx * next.qx + qy * next.qy + qz * next.qz < 0 ? -1 : 1;
        double w = RobotState.mix(qw, side * next.qw, part), a = RobotState.mix(qx, side * next.qx, part), b = RobotState.mix(qy, side * next.qy, part), c = RobotState.mix(qz, side * next.qz, part);
        double length = Math.sqrt(w * w + a * a + b * b + c * c);
        return new BlockState(RobotState.mix(x, next.x, part), RobotState.mix(y, next.y, part), RobotState.mix(z, next.z, part), w / length, a / length, b / length, c / length);
    }
}
