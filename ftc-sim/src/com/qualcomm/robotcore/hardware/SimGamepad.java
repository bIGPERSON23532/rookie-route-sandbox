package com.qualcomm.robotcore.hardware;

/** Simulator only, not part of the FTC SDK. Lives here to reach package-private state. */
public final class SimGamepad {
    private SimGamepad() {}

    /** Copies in a state array laid out as RobotBridge.readGamepad1 describes. */
    public static void update(Gamepad gamepad, double[] state) {
        gamepad.left_stick_x = (float) state[0];
        gamepad.left_stick_y = (float) state[1];
        gamepad.right_stick_x = (float) state[2];
        gamepad.right_stick_y = (float) state[3];
        gamepad.left_trigger = (float) state[4];
        gamepad.right_trigger = (float) state[5];
        int buttons = (int) state[6];
        gamepad.a = (buttons & 1) != 0;
        gamepad.b = (buttons & 1 << 1) != 0;
        gamepad.x = (buttons & 1 << 2) != 0;
        gamepad.y = (buttons & 1 << 3) != 0;
        gamepad.dpad_up = (buttons & 1 << 4) != 0;
        gamepad.dpad_down = (buttons & 1 << 5) != 0;
        gamepad.dpad_left = (buttons & 1 << 6) != 0;
        gamepad.dpad_right = (buttons & 1 << 7) != 0;
        gamepad.left_bumper = (buttons & 1 << 8) != 0;
        gamepad.right_bumper = (buttons & 1 << 9) != 0;
        gamepad.left_stick_button = (buttons & 1 << 10) != 0;
        gamepad.right_stick_button = (buttons & 1 << 11) != 0;
        gamepad.start = (buttons & 1 << 12) != 0;
        gamepad.back = (buttons & 1 << 13) != 0;
        gamepad.guide = (buttons & 1 << 14) != 0;
        gamepad.afterUpdate();
    }
}
