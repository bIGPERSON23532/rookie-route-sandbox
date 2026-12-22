package ftcsim;

import com.qualcomm.robotcore.hardware.TouchSensor;

public class SimTouchSensor extends SimSensor implements TouchSensor {
    public SimTouchSensor(String name, RobotBridge bridge) { super(name, bridge); }

    @Override
    public boolean isPressed() {
        SimClock.read(bridge);
        return bridge.isTouched(name);
    }

    @Override public double getValue() { return isPressed() ? 1 : 0; }
    @Override public String getDeviceName() { return "Simulated touch sensor"; }
}
