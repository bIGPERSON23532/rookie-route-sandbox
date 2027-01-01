package rookieroute.sim;

/** A motor as its hub sees it. Positive power turns it the way its ticks count up. */
final class Motor {
    /** How hard RUN_TO_POSITION pushes as it gets close, per second. */
    private static final double HOLD_GAIN = 8;
    /** Full power in the numbers a REV hub corrects speeds with. */
    private static final double FULL = 32767;
    /** How often a hub adds up how wrong the speed is, each second. */
    private static final double SUMS_PER_SECOND = 20;

    /** p, i, d and f, as in PIDFCoefficients. */
    record Tuning(double p, double i, double d, double f) {}

    /** 1, or -1 if forward power moves the robot backward because of how it is mounted. */
    final int mounting;
    /** Ticks a second at full power. */
    final double fastest;
    double power;
    Integer target;
    /** Holds still at zero power. Motors roll freely until a program says otherwise. */
    boolean brake;
    /** Metres a second for a wheel, ticks a second for anything else. */
    double speed;
    double ticks;
    /** What ticks were at the last encoder reset. */
    int zero;
    /** The speed to hold in ticks a second, or null when a power was set. */
    private Double velocity;
    private Tuning tuning;
    private double summed, wrongBefore;

    Motor(int mounting, double fastest) { this.mounting = mounting; this.fastest = fastest; }

    void setPower(double power) { this.power = power; target = null; velocity = null; }
    void runTo(int target, double power) { this.power = power; this.target = target; velocity = null; }
    void holdVelocity(double ticksPerSecond, Tuning tuning) {
        if (velocity == null || velocity != ticksPerSecond) summed = 0;
        velocity = ticksPerSecond;
        this.tuning = tuning;
        target = null;
    }
    void off() { setPower(0); }

    /** Call once a step, with the speed now, before powerNow(). */
    void correct(double ticksPerSecond, double seconds) {
        if (velocity == null) return;
        double wrong = velocity - ticksPerSecond;
        summed = Math.max(-FULL, Math.min(FULL, summed + tuning.i * wrong * seconds * SUMS_PER_SECOND));
        double sum = tuning.p * wrong + summed + tuning.d * (wrong - wrongBefore) / (seconds * SUMS_PER_SECOND) + tuning.f * velocity;
        wrongBefore = wrong;
        power = Math.max(-1, Math.min(1, sum / FULL));
    }

    double powerNow() {
        if (target == null) return power;
        double limit = Math.abs(power);
        return Math.max(-limit, Math.min(limit, (target - ticks) * HOLD_GAIN / fastest));
    }
    boolean isOff() { return power == 0 && target == null; }
}
