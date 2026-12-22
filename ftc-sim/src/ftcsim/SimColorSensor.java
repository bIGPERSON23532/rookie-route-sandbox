package ftcsim;

import com.qualcomm.robotcore.hardware.ColorRangeSensor;
import com.qualcomm.robotcore.hardware.I2cAddr;
import com.qualcomm.robotcore.hardware.Light;
import com.qualcomm.robotcore.hardware.NormalizedRGBA;
import com.qualcomm.robotcore.util.Range;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

/** Works like a REV Color Sensor V3: colors up close, and distances up to 6 inches. Its light is always on. */
public class SimColorSensor extends SimSensor implements ColorRangeSensor, Light {
    private static final float MOST = 65535;

    private final double[] state = new double[RobotBridge.COLOR_STATE_LENGTH];
    private float gain = 1;
    private I2cAddr address = I2cAddr.create7bit(0x52);

    public SimColorSensor(String name, RobotBridge bridge) { super(name, bridge); }

    private double read(int part) {
        SimClock.read(bridge);
        bridge.readColor(name, state);
        return state[part];
    }

    @Override public int red() { return (int) read(0); }
    @Override public int green() { return (int) read(1); }
    @Override public int blue() { return (int) read(2); }
    @Override public int alpha() { return (red() + green() + blue()) / 3; }
    @Override public int argb() { return getNormalizedColors().toColor(); }

    @Override
    public NormalizedRGBA getNormalizedColors() {
        read(0);
        NormalizedRGBA colors = new NormalizedRGBA();
        colors.red = Range.clip((float) state[0] * gain / MOST, 0f, 1f);
        colors.green = Range.clip((float) state[1] * gain / MOST, 0f, 1f);
        colors.blue = Range.clip((float) state[2] * gain / MOST, 0f, 1f);
        double average = (state[0] + state[1] + state[2]) / 3;
        colors.alpha = (float) (1 - MOST / (average * average + MOST));
        return colors;
    }

    @Override public float getGain() { return gain; }
    @Override public void setGain(float newGain) { gain = newGain; }
    @Override public double getDistance(DistanceUnit unit) { return unit.fromMeters(read(3)); }

    @Override public void enableLed(boolean enable) {} // the real one's light can't be switched off either
    @Override public boolean isLightOn() { return true; }
    @Override public I2cAddr getI2cAddress() { return address; }
    @Override public void setI2cAddress(I2cAddr newAddress) { address = newAddress; }

    @Override public double getLightDetected() { throw new NotInSimulatorException("getLightDetected()"); }
    @Override public double getRawLightDetected() { throw new NotInSimulatorException("getRawLightDetected()"); }
    @Override public double getRawLightDetectedMax() { throw new NotInSimulatorException("getRawLightDetectedMax()"); }
    @Override public String status() { return getDeviceName() + " on " + getConnectionInfo(); }
    @Override public String getDeviceName() { return "Simulated color sensor"; }
    @Override public void resetDeviceConfigurationForOpMode() { gain = 1; }
}
