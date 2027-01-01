package com.qualcomm.robotcore.hardware;

import android.app.Activity;
import android.content.Context;
import com.qualcomm.hardware.lynx.LynxModule;
import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;
import ftcsim.SimVoltageSensor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class HardwareMap {
    public DeviceMapping<DcMotor> dcMotor = new DeviceMapping<DcMotor>(DcMotor.class);
    public DeviceMapping<Servo> servo = new DeviceMapping<Servo>(Servo.class);

    public DeviceMapping<CRServo> crservo = new DeviceMapping<CRServo>(CRServo.class);
    public DeviceMapping<TouchSensor> touchSensor = new DeviceMapping<TouchSensor>(TouchSensor.class);
    public DeviceMapping<ColorSensor> colorSensor = new DeviceMapping<ColorSensor>(ColorSensor.class);
    public DeviceMapping<VoltageSensor> voltageSensor = new DeviceMapping<VoltageSensor>(VoltageSensor.class);

    public final Context appContext = new Activity((Placeholder) null) {};

    private final Map<String, HardwareDevice> devices = new HashMap<String, HardwareDevice>();

    public HardwareMap() {
        put("Control Hub", new SimVoltageSensor());
    }

    public <T> T get(Class<? extends T> classOrInterface, String deviceName) {
        T result = tryGet(classOrInterface, deviceName);
        if (classOrInterface.isAnnotationPresent(Placeholder.class)) {
            throw new NotInSimulatorException(classOrInterface.getSimpleName());
        }
        if (result == null) {
            throw new IllegalArgumentException(String.format(
                    "Unable to find a hardware device with name \"%s\" and type %s",
                    deviceName, classOrInterface.getSimpleName()));
        }
        return result;
    }

    public <T> T tryGet(Class<? extends T> classOrInterface, String deviceName) {
        HardwareDevice device = devices.get(deviceName.trim());
        return classOrInterface.isInstance(device) ? classOrInterface.cast(device) : null;
    }

    /** Every device of this kind, in the order of their names. */
    public <T> List<T> getAll(Class<? extends T> classOrInterface) {
        List<T> all = new ArrayList<T>();
        for (HardwareDevice device : new TreeMap<String, HardwareDevice>(devices).values()) {
            if (classOrInterface.isInstance(device)) all.add(classOrInterface.cast(device));
        }
        // Many teams' programs set up every hub in a loop, which does no harm when there is none.
        if (classOrInterface.isAnnotationPresent(Placeholder.class) && classOrInterface != LynxModule.class) {
            throw new NotInSimulatorException(classOrInterface.getSimpleName());
        }
        return all;
    }

    public HardwareDevice get(String deviceName) {
        HardwareDevice device = devices.get(deviceName.trim());
        if (device == null) {
            throw new IllegalArgumentException(
                    String.format("Unable to find a hardware device with name \"%s\"", deviceName));
        }
        return device;
    }

    public void put(String deviceName, HardwareDevice device) {
        devices.put(deviceName.trim(), device);
        if (device instanceof DcMotor) {
            dcMotor.put(deviceName, (DcMotor) device);
        }
        if (device instanceof Servo) {
            servo.put(deviceName, (Servo) device);
        }
        if (device instanceof CRServo) {
            crservo.put(deviceName, (CRServo) device);
        }
        if (device instanceof TouchSensor) {
            touchSensor.put(deviceName, (TouchSensor) device);
        }
        if (device instanceof ColorSensor) {
            colorSensor.put(deviceName, (ColorSensor) device);
        }
        if (device instanceof VoltageSensor) {
            voltageSensor.put(deviceName, (VoltageSensor) device);
        }
    }

    public class DeviceMapping<DEVICE_TYPE extends HardwareDevice> implements Iterable<DEVICE_TYPE> {
        private final Map<String, DEVICE_TYPE> map = new TreeMap<String, DEVICE_TYPE>();
        private final Class<DEVICE_TYPE> deviceTypeClass;

        public DeviceMapping(Class<DEVICE_TYPE> deviceTypeClass) {
            this.deviceTypeClass = deviceTypeClass;
        }

        public Class<DEVICE_TYPE> getDeviceTypeClass() {
            return deviceTypeClass;
        }

        public DEVICE_TYPE get(String deviceName) {
            DEVICE_TYPE device = map.get(deviceName.trim());
            if (device == null) {
                throw new IllegalArgumentException(String.format(
                        "Unable to find a hardware device with the name \"%s\"", deviceName));
            }
            return device;
        }

        public void put(String deviceName, DEVICE_TYPE device) {
            map.put(deviceName.trim(), device);
        }

        public boolean contains(String deviceName) {
            return map.containsKey(deviceName.trim());
        }

        @Override
        public Iterator<DEVICE_TYPE> iterator() {
            return new ArrayList<DEVICE_TYPE>(map.values()).iterator();
        }

        public int size() {
            return map.size();
        }
    }
}
