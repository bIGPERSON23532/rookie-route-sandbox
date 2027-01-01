package rookieroute.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Which robot it is, the sensors someone added, and what everything on it is called: the robot's configuration. */
public record RobotSetup(Kind kind, Map<String, String> names, List<Sensor> sensors, Build build) {
    public RobotSetup(Kind kind, Map<String, String> names, List<Sensor> sensors) { this(kind, names, sensors, Build.USUAL); }
    public RobotSetup with(Build next) { return new RobotSetup(kind, names, sensors, next); }
    public enum Type {
        MOTOR("DcMotor", "Motors", 4), SERVO("Servo", "Servos", 6), SPINNING_SERVO("CRServo", "Servos", 6), IMU("IMU", "Sensors", 4),
        /* These can be added to any robot. */
        DISTANCE("DistanceSensor", "Sensors", 4), COLOR("ColorSensor", "Sensors", 4), TOUCH("TouchSensor", "Sensors", 8),
        /* On USB. Its number is the one in its name, Webcam 1 or 2. */
        CAMERA("WebcamName", "Cameras", 4), PINPOINT("GoBildaPinpointDriver", "Sensors", 4);
        /** The class code asks for. */
        public final String className;
        public final String heading;
        /** How many fit on one hub. */
        public final int ports;
        Type(String className, String heading, int ports) { this.className = className; this.heading = heading; this.ports = ports; }

        /** How many numbers the program gets from one of these each time it looks. */
        /** Whether code can ask for one of these with this class. */
        public boolean isA(String asked) {
            return switch (this) {
                case MOTOR -> asked.startsWith("DcMotor");
                case SPINNING_SERVO -> asked.equals("CRServo") || asked.equals("DcMotorSimple");
                case COLOR -> asked.equals("ColorSensor") || asked.equals("NormalizedColorSensor") || asked.equals("ColorRangeSensor") || asked.equals("DistanceSensor");
                case CAMERA -> asked.equals("WebcamName") || asked.equals("CameraName");
                default -> asked.equals(className);
            };
        }
        /** What it is plugged into. Two on the same kind of plug can't share a port. */
        private String plug() { return this == TOUCH ? "digital" : this == CAMERA ? "USB" : "I2C"; }
        public boolean isAdded() { return this == DISTANCE || this == COLOR || this == TOUCH || this == CAMERA || this == PINPOINT; }

        /** Where one of these can go on a robot. */
        public List<Place> places(Kind kind) {
            return switch (this) {
                case DISTANCE -> List.of(Place.FRONT, Place.BACK, Place.LEFT, Place.RIGHT);
                case COLOR -> kind.launches ? List.of(Place.NEXT_BALL) : kind.hasArm ? List.of(Place.CLAW, Place.FRONT) : List.of(Place.FRONT);
                case TOUCH -> kind == Kind.ARM ? List.of(Place.FRONT, Place.BACK, Place.ARM_DOWN) : List.of(Place.FRONT, Place.BACK);
                case CAMERA -> List.of(Place.FRONT, Place.FRONT_UP, Place.BACK);
                case PINPOINT -> List.of(Place.INSIDE);
                default -> List.of();
            };
        }
    }

    /** Where a sensor sits on the robot. */
    public enum Place {
        FRONT("Front"), FRONT_UP("Front, looking up"), BACK("Back"), LEFT("Left side"), RIGHT("Right side"), ARM_DOWN("Under the arm"), CLAW("In the claw"), NEXT_BALL("At the next ball"), INSIDE("Under the robot");
        public final String label;
        Place(String label) { this.label = label; }
        /** Two cameras can't be on the same post. */
        private Place spot() { return this == FRONT_UP ? FRONT : this; }
    }

    /** A sensor someone added. */
    public record Sensor(Device device, Place place) {}

    /** Something plugged into a hub. The id never changes. The first name is what it is called until someone renames it. */
    public record Device(String id, String firstName, Type type, int hub, int port) {}

    public enum Kind {
        TANK("Tank robot", false, false, false, device(World.LEFT, Type.MOTOR, 0), device(World.RIGHT, Type.MOTOR, 1)),
        ARM("Arm robot", true, true, false, device(World.FRONT_LEFT, Type.MOTOR, 0), device(World.BACK_LEFT, Type.MOTOR, 1), device(World.FRONT_RIGHT, Type.MOTOR, 2), device(World.BACK_RIGHT, Type.MOTOR, 3),
                device(World.ARM, Type.MOTOR, 4), device(World.CLAW, Type.SERVO, 0), device(World.IMU, Type.IMU, 0)),
        /** Its names are the ones in goBILDA's StarterBot code, so that code runs without changes. */
        LAUNCHER("Launcher robot", true, false, true, device(World.FRONT_LEFT, "left_front_drive", Type.MOTOR, 0), device(World.BACK_LEFT, "left_back_drive", Type.MOTOR, 1),
                device(World.FRONT_RIGHT, "right_front_drive", Type.MOTOR, 2), device(World.BACK_RIGHT, "right_back_drive", Type.MOTOR, 3), device(World.INTAKE, Type.MOTOR, 4), device(World.LAUNCHER, Type.MOTOR, 5),
                device(World.FEEDER, Type.SPINNING_SERVO, 0), device(World.LEFT_CORNER, Type.SPINNING_SERVO, 1), device(World.RIGHT_CORNER, Type.SPINNING_SERVO, 2), device(World.IMU, Type.IMU, 0)),
        /** The same with a lift and a claw beside the launcher, for the FLOWERS. */
        FORAGER("Launcher and lift robot", true, true, true, device(World.FRONT_LEFT, "left_front_drive", Type.MOTOR, 0), device(World.BACK_LEFT, "left_back_drive", Type.MOTOR, 1),
                device(World.FRONT_RIGHT, "right_front_drive", Type.MOTOR, 2), device(World.BACK_RIGHT, "right_back_drive", Type.MOTOR, 3), device(World.INTAKE, Type.MOTOR, 4), device(World.LAUNCHER, Type.MOTOR, 5), device(World.ARM, "lift", Type.MOTOR, 6),
                device(World.FEEDER, Type.SPINNING_SERVO, 0), device(World.LEFT_CORNER, Type.SPINNING_SERVO, 1), device(World.RIGHT_CORNER, Type.SPINNING_SERVO, 2), device(World.CLAW, Type.SERVO, 3), device(World.IMU, Type.IMU, 0));
        public final String label;
        public final boolean mecanum, hasArm;
        /** Has an intake and a launcher for balls. */
        public final boolean launches;
        public final List<Device> devices;
        /** Where its arm is, or null. */
        public ArmShape.Mount arm() { return !hasArm ? null : launches ? ArmShape.LIFT : ArmShape.MIDDLE; }
        Kind(String label, boolean mecanum, boolean hasArm, boolean launches, Device... devices) {
            this.label = label;
            this.mecanum = mecanum;
            this.hasArm = hasArm;
            this.launches = launches;
            this.devices = List.of(devices);
        }
    }

    private static Device device(String id, Type type, int index) { return device(id, id, type, index); }
    private static Device device(String id, String firstName, Type type, int index) { return new Device(id, firstName, type, index / type.ports, index % type.ports); }

    public RobotSetup { names = Map.copyOf(names); sensors = List.copyOf(sensors); }
    public static RobotSetup of(Kind kind) { return new RobotSetup(kind, Map.of(), List.of()); }

    public List<Device> devices() {
        if (sensors.isEmpty()) return kind.devices;
        List<Device> all = new ArrayList<>(kind.devices);
        for (Sensor sensor : sensors) all.add(sensor.device());
        return all;
    }

    /** The sensor this device is, or null if it came with the robot. */
    public Sensor sensor(Device device) { return sensors.stream().filter(s -> s.device().equals(device)).findFirst().orElse(null); }

    /** True if there is a color sensor or a camera, so the blocks and balls need colors. */
    public boolean seesColors() { return sensors.stream().anyMatch(s -> s.device().type() == Type.COLOR || s.device().type() == Type.CAMERA); }

    /** True if there is a camera, so the tags stand around the field. */
    public boolean hasCamera() { return sensors.stream().anyMatch(s -> s.device().type() == Type.CAMERA); }

    /** The places where one more sensor of this type can go. */
    public List<Place> freePlaces(Type type) { return type.places(kind).stream().filter(p -> sensors.stream().noneMatch(s -> s.place().spot() == p.spot() && s.device().type() == type)).toList(); }

    /** Adds a sensor with the name FTC's samples give it, or with a number after it if that name is taken. */
    public RobotSetup add(Type type, Place place) {
        String first = type == Type.CAMERA ? "Webcam" : type == Type.PINPOINT ? "pinpoint" : "sensor_" + type.name().toLowerCase(java.util.Locale.ROOT), id = type == Type.CAMERA ? "Webcam 1" : first;
        for (int i = 2; find(id) != null || hasId(id); i++) id = first + (type == Type.CAMERA ? " " : "_") + i;
        return add(id, type, place, firstFree(type));
    }

    private boolean hasId(String id) { return devices().stream().anyMatch(d -> d.id().equals(id)); }

    /** The first port that is left, counted over both hubs. The IMU uses I2C port 0, and a REV touch sensor only works on the odd digital ports. */
    private int firstFree(Type type) {
        int step = type == Type.TOUCH ? 2 : 1;
        for (int index = 1; ; index += step) if (isFree(type, index)) return index;
    }

    private boolean isFree(Type type, int index) {
        return sensors.stream().map(Sensor::device).noneMatch(d -> d.type().plug().equals(type.plug()) && d.hub() * d.type().ports + d.port() == index);
    }

    private RobotSetup add(String id, Type type, Place place, int index) {
        List<Sensor> next = new ArrayList<>(sensors);
        next.add(new Sensor(device(id, type, index), place));
        return new RobotSetup(kind, names, next, build);
    }

    public RobotSetup remove(Sensor sensor) {
        Map<String, String> left = new HashMap<>(names);
        left.remove(sensor.device().id());
        return new RobotSetup(kind, left, sensors.stream().filter(s -> !s.equals(sensor)).toList(), build);
    }

    /** Puts a sensor in another place. It keeps its name and port. */
    public RobotSetup move(Sensor sensor, Place place) { return new RobotSetup(kind, names, sensors.stream().map(s -> s.equals(sensor) ? new Sensor(s.device(), place) : s).toList(), build); }

    /** The added sensors as text to save, by id. */
    public Map<String, String> saved() {
        Map<String, String> saved = new HashMap<>();
        for (Sensor s : sensors) saved.put(s.device().id(), s.device().type() + " " + s.place() + " " + (s.device().hub() * s.device().type().ports + s.device().port()));
        return saved;
    }

    /** Puts saved sensors back, in the order of their ports. One that can't be read, or doesn't fit this robot, is left out. */
    public RobotSetup withSaved(Map<String, String> saved) {
        RobotSetup next = this;
        record Read(String id, Type type, Place place, int index) {}
        List<Read> all = new ArrayList<>();
        saved.forEach((id, text) -> {
            try {
                String[] words = text.split(" ");
                all.add(new Read(id, Type.valueOf(words[0]), Place.valueOf(words[1]), Integer.parseInt(words[2])));
            } catch (IllegalArgumentException | IndexOutOfBoundsException damaged) { /* left out */ }
        });
        all.sort(java.util.Comparator.comparing(Read::type).thenComparing(Read::index).thenComparing(Read::id));
        for (Read r : all) {
            boolean fits = r.type.isAdded() && r.index > 0 && r.index < 2 * r.type.ports && !next.hasId(r.id) && next.isFree(r.type, r.index) && next.freePlaces(r.type).contains(r.place);
            if (fits) next = next.add(r.id, r.type, r.place, r.index);
        }
        return next;
    }

    public String name(Device device) { return names.getOrDefault(device.id(), device.firstName()); }

    /** The device with this name, or null. */
    public Device find(String name) { return devices().stream().filter(d -> name(d).equals(name)).findFirst().orElse(null); }

    public RobotSetup rename(Device device, String name) {
        Map<String, String> next = new HashMap<>(names);
        next.put(device.id(), name);
        return new RobotSetup(kind, next, sensors, build);
    }

    /** What is wrong with a new name for this device, or null if it is fine. */
    public String problemWith(Device device, String name) {
        if (name.isEmpty()) return "Type a name.";
        if (name.contains("\"") || name.contains("\\")) return "A name can't contain \" or \\";
        Device other = find(name);
        return other == null || other.equals(device) ? null : "\"" + name + "\" is already used.";
    }
}
