package rookieroute.sim;

/**
 * A goBILDA Pinpoint: it adds up its own position from two wheels and a gyroscope, with the offsets the program gave it. Its
 * wheels are 100 mm left of the robot's middle and 60 mm behind it. Registers and bits are the ones in GoBildaPinpointDriver.
 */
final class Pinpoint {
    static final int CONTROL = 4, X = 8, Y = 9, HEADING = 10, TICKS = 14, X_OFFSET = 15, Y_OFFSET = 16, YAW = 17;
    private static final double X_POD = 0.1, Y_POD = -0.06, POD_TICKS = 19.89436789, CALIBRATION = 0.25;
    private double xOffset, yOffset, ticksPerMm = POD_TICKS, xSign = 1, ySign = 1, yaw = 1, x, y, heading, vx, vy, turn, xTicks, yTicks, busy;

    void step(double forward, double left, double turning, double seconds) {
        double fx = (forward - turning * X_POD) * 1000 * POD_TICKS * seconds, fy = (left + turning * Y_POD) * 1000 * POD_TICKS * seconds;
        xTicks += fx * xSign;
        yTicks += fy * ySign;
        if (busy > 0) { busy = Math.max(0, busy - seconds); return; }
        double seen = turning * yaw, f = fx * xSign / ticksPerMm + seen * seconds * xOffset, l = fy * ySign / ticksPerMm - seen * seconds * yOffset, middle = heading + seen * seconds / 2;
        double dx = f * Math.cos(middle) - l * Math.sin(middle), dy = f * Math.sin(middle) + l * Math.cos(middle);
        x += dx;
        y += dy;
        heading += seen * seconds;
        vx = dx / seconds;
        vy = dy / seconds;
        turn = seen;
    }

    double[] read() { return new double[] {busy > 0 ? 2 : 1, Math.round(xTicks), Math.round(yTicks), x, y, heading, vx, vy, turn}; }

    void write(int register, double value) {
        switch (register) {
            case CONTROL -> {
                int bits = (int) value;
                if ((bits & 3) != 0) busy = CALIBRATION;
                if ((bits & 2) != 0) x = y = heading = xTicks = yTicks = 0;
                if ((bits & 4) != 0) ySign = -1;
                if ((bits & 8) != 0) ySign = 1;
                if ((bits & 16) != 0) xSign = -1;
                if ((bits & 32) != 0) xSign = 1;
            }
            case X -> x = value;
            case Y -> y = value;
            case HEADING -> heading = value;
            case TICKS -> ticksPerMm = value;
            case X_OFFSET -> xOffset = value;
            case Y_OFFSET -> yOffset = value;
            case YAW -> yaw = value;
            default -> { }
        }
    }
}
