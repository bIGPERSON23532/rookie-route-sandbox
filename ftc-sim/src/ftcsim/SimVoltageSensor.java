package ftcsim;

import com.qualcomm.robotcore.hardware.VoltageSensor;

/** The hub's own voltage sensor. The simulated battery never runs down. */
public class SimVoltageSensor extends SimSensor implements VoltageSensor {
    public SimVoltageSensor() { super("Control Hub", null); }

    @Override public double getVoltage() { return 12; }
    @Override public String getDeviceName() { return "Simulated voltage sensor"; }
}
