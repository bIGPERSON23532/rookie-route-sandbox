package com.qualcomm.robotcore.hardware;

import java.util.HashMap;
import java.util.Map;

public class HardwareMap {
    public DeviceMapping<DcMotor> dcMotor = new DeviceMapping<DcMotor>(DcMotor.class);
    public DeviceMapping<Servo> servo = new DeviceMapping<Servo>(Servo.class);

    public DeviceMapping<CRServo> crservo = new DeviceMapping<CRServo>(CRServo.class);
    public DeviceMapping<TouchSensor> touchSensor = new DeviceMapping<TouchSensor>(TouchSensor.class);
    public DeviceMapping<ColorSensor> colorSensor = new DeviceMapping<ColorSensor>(ColorSensor.class);

    private final Map<String, HardwareDevice> devices = new HashMap<String, HardwareDevice>();

    public <T> T get(Class<? extends T> classOrInterface, String deviceName) {
        T result = tryGet(classOrInterface, deviceName);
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
    }

    public class DeviceMapping<DEVICE_TYPE extends HardwareDevice> {
        private final Map<String, DEVICE_TYPE> map = new HashMap<String, DEVICE_TYPE>();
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
    }
}
