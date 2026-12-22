package ftcsim;

import com.qualcomm.robotcore.hardware.DistanceSensor;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

public class SimDistanceSensor extends SimSensor implements DistanceSensor {
    public SimDistanceSensor(String name, RobotBridge bridge) { super(name, bridge); }

    @Override
    public double getDistance(DistanceUnit unit) {
        SimClock.read(bridge);
        return unit.fromMeters(bridge.getDistance(name));
    }

    @Override public String getDeviceName() { return "Simulated distance sensor"; }
}
