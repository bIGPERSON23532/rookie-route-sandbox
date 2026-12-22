package ftcsim;

/**
 * Everything the fake FTC library needs from whatever is hosting it (browser, tests, desktop).
 * Methods with a body are for parts not every host simulates.
 */
public interface RobotBridge {
    int GAMEPAD_STATE_LENGTH = 7;
    int COLOR_STATE_LENGTH = 4;

    /** Power after direction is applied, from -1 to 1. Also ends a runMotorToPosition(). */
    void setMotorPower(String deviceName, double power);

    /** Drives the motor to this many encoder ticks and holds it there, with at most this much power (0 to 1). */
    default void runMotorToPosition(String deviceName, int target, double power) {
        throw new NotInSimulatorException("RUN_TO_POSITION");
    }

    /**
     * Turns the motor at this many encoder ticks a second and corrects its speed with these numbers, the way a REV hub
     * does: power = (p * error + i * summed error + d * change of error + f * target) / 32767.
     */
    default void runMotorAtVelocity(String deviceName, double ticksPerSecond, double p, double i, double d, double f) {
        throw new NotInSimulatorException("DcMotorEx.setVelocity()");
    }

    /** Encoder ticks a second. Positive when the encoder counts up. */
    default double getMotorVelocity(String deviceName) {
        throw new NotInSimulatorException("DcMotorEx.getVelocity()");
    }

    /**
     * Encoder ticks, 0 when the program was loaded. A host that keeps the count between programs, as a real robot
     * does, starts from there instead. Counts up while positive power turns the motor.
     */
    default int getMotorPosition(String deviceName) {
        throw new NotInSimulatorException("DcMotor.getCurrentPosition()");
    }

    /** The program made the motor's current position its zero. Only for hosts that keep the count between programs. */
    default void motorEncoderReset(String deviceName) {}

    /** What the motor does at zero power: hold still, or roll freely. It holds until told otherwise. */
    default void setMotorBrake(String deviceName, boolean brake) {
        throw new NotInSimulatorException("DcMotor.setZeroPowerBehavior()");
    }

    /** Position after direction and range are applied, from 0 to 1. */
    default void setServoPosition(String deviceName, double position) {
        throw new NotInSimulatorException("Servo.setPosition()");
    }

    /** Power of a servo that keeps turning, after direction is applied, from -1 to 1. */
    default void setServoPower(String deviceName, double power) {
        throw new NotInSimulatorException("CRServo.setPower()");
    }

    /** Degrees the robot has turned to the left since the program was loaded. Keeps counting past 360. */
    default double getHeading() {
        throw new NotInSimulatorException("IMU");
    }

    /** Metres to the nearest thing in front of a distance sensor. */
    default double getDistance(String deviceName) {
        throw new NotInSimulatorException("DistanceSensor");
    }

    /** Whether something presses a touch sensor. */
    default boolean isTouched(String deviceName) {
        throw new NotInSimulatorException("TouchSensor");
    }

    /** Fills in how much red, green and blue light comes back, from 0 to 65535, and then the distance in metres. */
    default void readColor(String deviceName, double[] state) {
        throw new NotInSimulatorException("ColorSensor");
    }

    boolean isStarted();

    boolean isStopRequested();

    /** Waits this long in the host's time (0 is one short loop). Returns early if a stop is requested. */
    void pause(int milliseconds);

    /**
     * Fills in left stick x and y, right stick x and y, left trigger, right trigger, then a bit mask
     * of buttons, lowest bit first: a, b, x, y, dpad up, down, left, right, left bumper, right bumper,
     * left stick button, right stick button, start, back, guide. Pushing a stick up is negative y.
     */
    void readGamepad1(double[] state);

    /** The same for gamepad2. Left alone, nobody is holding it. */
    default void readGamepad2(double[] state) {}

    /** Milliseconds of the host's time since the program was loaded. Moves on only while it waits. */
    int getTimeMillis();

    /** Replaces everything on the telemetry display. */
    void setTelemetry(String text);
}
