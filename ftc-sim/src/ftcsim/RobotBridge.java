package ftcsim;

/**
 * Everything the fake FTC library needs from whatever is hosting it (browser, tests, desktop).
 * Methods with a body are for parts not every host simulates.
 */
public interface RobotBridge {
    int GAMEPAD_STATE_LENGTH = 7;
    int COLOR_STATE_LENGTH = 4;
    int PINPOINT_STATE_LENGTH = 9;
    /** The time of the picture, then these numbers for each of the most tags it can have. */
    int CAMERA_TAGS = 16, CAMERA_TAG_LENGTH = 7;
    /** The color of a last shape that isn't one: its numbers describe the whole scene, for a host that draws real pictures. See Pictures. */
    int CAMERA_SCENE = -1;
    /** Where the shapes start in readCamera(), and the size of the picture their corners are measured in. */
    int CAMERA_SHAPES = 1 + CAMERA_TAGS * CAMERA_TAG_LENGTH, CAMERA_WIDTH = 640, CAMERA_HEIGHT = 480;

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

    /**
     * Whether setMotorPower() means a part of the motor's top speed, which a hub holds with the encoder (RUN_USING_ENCODER),
     * instead of a part of the battery's voltage. A host may treat both the same.
     */
    default void setMotorRegulated(String deviceName, boolean regulated) {}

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

    /** What the motor does at zero power: hold still, or roll freely. It rolls freely until told otherwise. */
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

    /** Degrees a second the robot is turning to the left. */
    default double getTurnRate() {
        throw new NotInSimulatorException("IMU.getRobotAngularVelocity()");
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

    /** Changes a setting of a goBILDA Pinpoint. GoBildaPinpointDriver says which registers there are. */
    default void writePinpoint(String deviceName, int register, double value) {
        throw new NotInSimulatorException("GoBildaPinpointDriver");
    }

    /**
     * Fills in a Pinpoint's status (0 not ready, 1 ready, 2 calibrating), the counts of its X and Y pods, X and Y in
     * millimetres, the heading in radians, and the speeds of those three, a second.
     */
    /** What a program made of a camera's picture from this time: red, green and blue of each pixel, row by row. Only a host with real pictures gets it. */
    default void showFrame(String camera, int time, int width, byte[] pixels) {}

    default void readPinpoint(String deviceName, double[] state) {
        throw new NotInSimulatorException("GoBildaPinpointDriver");
    }

    /**
     * A camera's newest picture: its time in milliseconds, as getTimeMillis() counts, and then for each AprilTag
     * there is room for: its number (0 for no more tags), metres to the right, down and ahead from the camera to its middle, and how
     * it is turned, in radians: around the camera's down axis, then its own right axis, then its own forward axis. All
     * three are 0 for a tag straight in front that faces the camera. From CAMERA_SHAPES on come the colored things in it, the
     * farthest first: the color, as 0xRRGGBB, how many corners the shape has, and x and y of each corner in pixels. The
     * shapes have no dents, and can be partly outside the picture. Don't change the numbers.
     */
    default double[] readCamera(String deviceName) {
        throw new NotInSimulatorException("WebcamName");
    }

    /**
     * What processors draw over the picture a camera took at this time. CameraMarks describes the text. A time below 0
     * means the camera takes no more pictures.
     */
    default void showPicture(String deviceName, int time, String marks) {}

    boolean isStarted();

    boolean isStopRequested();

    /** Waits this long in the host's time (0 is one short loop). Returns early if a stop is requested. */
    void pause(int milliseconds);

    /**
     * Fills in left stick x and y, right stick x and y, left trigger, right trigger, then a bit mask
     * of buttons, lowest bit first: a, b, x, y, dpad up, down, left, right, left bumper, right bumper,
     * left stick button, right stick button, start, back, guide, touchpad. Pushing a stick up is negative y.
     */
    void readGamepad1(double[] state);

    /** The same for gamepad2. Left alone, nobody is holding it. */
    default void readGamepad2(double[] state) {}

    /**
     * Shakes gamepad 1 or 2. Each step has three numbers: the large motor and the small one, from 0 to 255, and
     * milliseconds, or -1 to go on until told otherwise. New steps take the place of the ones before.
     */
    default void rumble(int gamepad, int[] steps) {
        throw new NotInSimulatorException("Gamepad.rumble()");
    }

    /** Milliseconds of the host's time since the program was loaded. Moves on only while it waits. */
    int getTimeMillis();

    /** Replaces everything on the telemetry display. */
    void setTelemetry(String text);
}
