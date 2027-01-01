package com.qualcomm.robotcore.eventloop.opmode;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.SimGamepad;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import ftcsim.SimTelemetry;

/** Simulator only, not part of the FTC SDK. Lives here to reach package-private state. */
public final class OpModeRunner {
    private OpModeRunner() {}

    public static void run(OpMode opMode, HardwareMap hardwareMap, RobotBridge bridge)
            throws InterruptedException {
        SimClock.use(bridge);
        opMode.bridge = bridge;
        opMode.hardwareMap = hardwareMap;
        opMode.gamepad1 = SimGamepad.connect(1, bridge);
        opMode.gamepad2 = SimGamepad.connect(2, bridge);
        opMode.telemetry = new SimTelemetry(bridge);
        opMode.refreshGamepad();
        opMode.resetRuntime(); // as the SDK does when Init is pressed
        try {
            opMode.run();
        } catch (OpMode.ForceStopException asked) {
            // terminateOpModeNow()
        }
    }
}
