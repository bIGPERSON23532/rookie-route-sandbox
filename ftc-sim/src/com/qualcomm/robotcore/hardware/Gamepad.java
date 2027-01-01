package com.qualcomm.robotcore.hardware;

import com.qualcomm.robotcore.util.Range;
import ftcsim.NotInSimulatorException;
import ftcsim.RobotBridge;
import ftcsim.SimClock;
import java.util.ArrayList;

public class Gamepad {
    public static final float DEFAULT_TRIGGER_THRESHOLD = 0.5f;
    public static final int RUMBLE_DURATION_CONTINUOUS = -1;
    public static final int LED_DURATION_CONTINUOUS = -1;

    public volatile float left_stick_x = 0f;
    public volatile float left_stick_y = 0f;
    public volatile float right_stick_x = 0f;
    public volatile float right_stick_y = 0f;
    public volatile float left_trigger = 0f;
    public volatile float right_trigger = 0f;

    public volatile boolean dpad_up = false;
    public volatile boolean dpad_down = false;
    public volatile boolean dpad_left = false;
    public volatile boolean dpad_right = false;
    public volatile boolean a = false;
    public volatile boolean b = false;
    public volatile boolean x = false;
    public volatile boolean y = false;
    public volatile boolean guide = false;
    public volatile boolean start = false;
    public volatile boolean back = false;
    public volatile boolean left_bumper = false;
    public volatile boolean right_bumper = false;
    public volatile boolean left_stick_button = false;
    public volatile boolean right_stick_button = false;
    public volatile boolean circle = false;
    public volatile boolean cross = false;
    public volatile boolean triangle = false;
    public volatile boolean square = false;
    public volatile boolean share = false;
    public volatile boolean options = false;
    public volatile boolean touchpad = false;
    public volatile boolean ps = false;
    /** A browser can't say where a finger is on the touchpad, only that it was clicked. */
    public volatile boolean touchpad_finger_1 = false;
    public volatile boolean touchpad_finger_2 = false;
    public volatile float touchpad_finger_1_x = 0f;
    public volatile float touchpad_finger_1_y = 0f;
    public volatile float touchpad_finger_2_x = 0f;
    public volatile float touchpad_finger_2_y = 0f;
    public volatile boolean left_trigger_pressed = false;
    public volatile boolean right_trigger_pressed = false;

    private volatile float triggerThreshold = DEFAULT_TRIGGER_THRESHOLD;

    private Edges dpadUpEdges = new Edges();
    private Edges dpadDownEdges = new Edges();
    private Edges dpadLeftEdges = new Edges();
    private Edges dpadRightEdges = new Edges();
    private Edges aEdges = new Edges();
    private Edges bEdges = new Edges();
    private Edges xEdges = new Edges();
    private Edges yEdges = new Edges();
    private Edges guideEdges = new Edges();
    private Edges startEdges = new Edges();
    private Edges backEdges = new Edges();
    private Edges leftBumperEdges = new Edges();
    private Edges rightBumperEdges = new Edges();
    private Edges leftStickButtonEdges = new Edges();
    private Edges rightStickButtonEdges = new Edges();
    private Edges circleEdges = new Edges();
    private Edges crossEdges = new Edges();
    private Edges triangleEdges = new Edges();
    private Edges squareEdges = new Edges();
    private Edges shareEdges = new Edges();
    private Edges optionsEdges = new Edges();
    private Edges touchpadEdges = new Edges();
    private Edges psEdges = new Edges();
    private Edges leftTriggerEdges = new Edges();
    private Edges rightTriggerEdges = new Edges();

    public Gamepad() {}

    public void setTriggerThreshold(float threshold) { triggerThreshold = threshold; }

    public float getTriggerThreshold() { return triggerThreshold; }

    public boolean atRest() {
        return left_stick_x == 0f && left_stick_y == 0f
                && right_stick_x == 0f && right_stick_y == 0f
                && left_trigger == 0f && right_trigger == 0f;
    }

    public void copy(Gamepad gamepad) {
        left_stick_x = gamepad.left_stick_x;
        left_stick_y = gamepad.left_stick_y;
        right_stick_x = gamepad.right_stick_x;
        right_stick_y = gamepad.right_stick_y;
        left_trigger = gamepad.left_trigger;
        right_trigger = gamepad.right_trigger;
        dpad_up = gamepad.dpad_up;
        dpad_down = gamepad.dpad_down;
        dpad_left = gamepad.dpad_left;
        dpad_right = gamepad.dpad_right;
        a = gamepad.a;
        b = gamepad.b;
        x = gamepad.x;
        y = gamepad.y;
        guide = gamepad.guide;
        start = gamepad.start;
        back = gamepad.back;
        left_bumper = gamepad.left_bumper;
        right_bumper = gamepad.right_bumper;
        left_stick_button = gamepad.left_stick_button;
        right_stick_button = gamepad.right_stick_button;
        circle = gamepad.circle;
        cross = gamepad.cross;
        triangle = gamepad.triangle;
        square = gamepad.square;
        share = gamepad.share;
        options = gamepad.options;
        touchpad = gamepad.touchpad;
        ps = gamepad.ps;
        touchpad_finger_1 = gamepad.touchpad_finger_1;
        touchpad_finger_2 = gamepad.touchpad_finger_2;
        touchpad_finger_1_x = gamepad.touchpad_finger_1_x;
        touchpad_finger_1_y = gamepad.touchpad_finger_1_y;
        touchpad_finger_2_x = gamepad.touchpad_finger_2_x;
        touchpad_finger_2_y = gamepad.touchpad_finger_2_y;
        afterUpdate();
    }

    public void reset() { copy(new Gamepad()); }

    /** Refreshes everything that is worked out from the raw buttons. */
    void afterUpdate() {
        circle = b;
        cross = a;
        triangle = y;
        square = x;
        share = back;
        options = start;
        ps = guide;
        left_trigger_pressed = left_trigger >= triggerThreshold;
        right_trigger_pressed = right_trigger >= triggerThreshold;
        dpadUpEdges.update(dpad_up);
        dpadDownEdges.update(dpad_down);
        dpadLeftEdges.update(dpad_left);
        dpadRightEdges.update(dpad_right);
        aEdges.update(a);
        bEdges.update(b);
        xEdges.update(x);
        yEdges.update(y);
        guideEdges.update(guide);
        startEdges.update(start);
        backEdges.update(back);
        leftBumperEdges.update(left_bumper);
        rightBumperEdges.update(right_bumper);
        leftStickButtonEdges.update(left_stick_button);
        rightStickButtonEdges.update(right_stick_button);
        circleEdges.update(circle);
        crossEdges.update(cross);
        triangleEdges.update(triangle);
        squareEdges.update(square);
        shareEdges.update(share);
        optionsEdges.update(options);
        touchpadEdges.update(touchpad);
        psEdges.update(ps);
        leftTriggerEdges.update(left_trigger_pressed);
        rightTriggerEdges.update(right_trigger_pressed);
    }

    public void resetEdgeDetection() {
        dpadUpEdges = new Edges();
        dpadDownEdges = new Edges();
        dpadLeftEdges = new Edges();
        dpadRightEdges = new Edges();
        aEdges = new Edges();
        bEdges = new Edges();
        xEdges = new Edges();
        yEdges = new Edges();
        guideEdges = new Edges();
        startEdges = new Edges();
        backEdges = new Edges();
        leftBumperEdges = new Edges();
        rightBumperEdges = new Edges();
        leftStickButtonEdges = new Edges();
        rightStickButtonEdges = new Edges();
        circleEdges = new Edges();
        crossEdges = new Edges();
        triangleEdges = new Edges();
        squareEdges = new Edges();
        shareEdges = new Edges();
        optionsEdges = new Edges();
        touchpadEdges = new Edges();
        psEdges = new Edges();
        leftTriggerEdges = new Edges();
        rightTriggerEdges = new Edges();
    }

    public boolean dpadUpWasPressed() { return dpadUpEdges.wasPressed(); }
    public boolean dpadUpWasReleased() { return dpadUpEdges.wasReleased(); }
    public boolean dpadDownWasPressed() { return dpadDownEdges.wasPressed(); }
    public boolean dpadDownWasReleased() { return dpadDownEdges.wasReleased(); }
    public boolean dpadLeftWasPressed() { return dpadLeftEdges.wasPressed(); }
    public boolean dpadLeftWasReleased() { return dpadLeftEdges.wasReleased(); }
    public boolean dpadRightWasPressed() { return dpadRightEdges.wasPressed(); }
    public boolean dpadRightWasReleased() { return dpadRightEdges.wasReleased(); }
    public boolean aWasPressed() { return aEdges.wasPressed(); }
    public boolean aWasReleased() { return aEdges.wasReleased(); }
    public boolean bWasPressed() { return bEdges.wasPressed(); }
    public boolean bWasReleased() { return bEdges.wasReleased(); }
    public boolean xWasPressed() { return xEdges.wasPressed(); }
    public boolean xWasReleased() { return xEdges.wasReleased(); }
    public boolean yWasPressed() { return yEdges.wasPressed(); }
    public boolean yWasReleased() { return yEdges.wasReleased(); }
    public boolean guideWasPressed() { return guideEdges.wasPressed(); }
    public boolean guideWasReleased() { return guideEdges.wasReleased(); }
    public boolean startWasPressed() { return startEdges.wasPressed(); }
    public boolean startWasReleased() { return startEdges.wasReleased(); }
    public boolean backWasPressed() { return backEdges.wasPressed(); }
    public boolean backWasReleased() { return backEdges.wasReleased(); }
    public boolean leftBumperWasPressed() { return leftBumperEdges.wasPressed(); }
    public boolean leftBumperWasReleased() { return leftBumperEdges.wasReleased(); }
    public boolean rightBumperWasPressed() { return rightBumperEdges.wasPressed(); }
    public boolean rightBumperWasReleased() { return rightBumperEdges.wasReleased(); }
    public boolean leftStickButtonWasPressed() { return leftStickButtonEdges.wasPressed(); }
    public boolean leftStickButtonWasReleased() { return leftStickButtonEdges.wasReleased(); }
    public boolean rightStickButtonWasPressed() { return rightStickButtonEdges.wasPressed(); }
    public boolean rightStickButtonWasReleased() { return rightStickButtonEdges.wasReleased(); }
    public boolean circleWasPressed() { return circleEdges.wasPressed(); }
    public boolean circleWasReleased() { return circleEdges.wasReleased(); }
    public boolean crossWasPressed() { return crossEdges.wasPressed(); }
    public boolean crossWasReleased() { return crossEdges.wasReleased(); }
    public boolean triangleWasPressed() { return triangleEdges.wasPressed(); }
    public boolean triangleWasReleased() { return triangleEdges.wasReleased(); }
    public boolean squareWasPressed() { return squareEdges.wasPressed(); }
    public boolean squareWasReleased() { return squareEdges.wasReleased(); }
    public boolean shareWasPressed() { return shareEdges.wasPressed(); }
    public boolean shareWasReleased() { return shareEdges.wasReleased(); }
    public boolean optionsWasPressed() { return optionsEdges.wasPressed(); }
    public boolean optionsWasReleased() { return optionsEdges.wasReleased(); }
    public boolean touchpadWasPressed() { return touchpadEdges.wasPressed(); }
    public boolean touchpadWasReleased() { return touchpadEdges.wasReleased(); }
    public boolean psWasPressed() { return psEdges.wasPressed(); }
    public boolean psWasReleased() { return psEdges.wasReleased(); }
    public boolean leftTriggerWasPressed() { return leftTriggerEdges.wasPressed(); }
    public boolean leftTriggerWasReleased() { return leftTriggerEdges.wasReleased(); }
    public boolean rightTriggerWasPressed() { return rightTriggerEdges.wasPressed(); }
    public boolean rightTriggerWasReleased() { return rightTriggerEdges.wasReleased(); }

    public void setLedColor(double r, double g, double b, int durationMs) { throw missing("setLedColor()"); }

    public void runRumbleEffect(RumbleEffect effect) { send(effect.steps); }

    public void rumble(int durationMs) { rumble(1, 0, durationMs); }

    public void rumble(double rumble1, double rumble2, int durationMs) {
        RumbleEffect.Step step = RumbleEffect.step(rumble1, rumble2, durationMs == RUMBLE_DURATION_CONTINUOUS ? durationMs : Math.max(durationMs, 0));
        ArrayList<RumbleEffect.Step> steps = new ArrayList<RumbleEffect.Step>();
        steps.add(step);
        send(steps);
    }

    public void stopRumble() { rumble(0, 0, RUMBLE_DURATION_CONTINUOUS); }

    public void rumbleBlips(int count) {
        RumbleEffect.Builder builder = new RumbleEffect.Builder();
        for (int i = 0; i < count; i++) builder.addStep(1, 0, 250).addStep(0, 0, 100);
        runRumbleEffect(builder.build());
    }

    public boolean isRumbling() { return rumbleEnd == Long.MAX_VALUE || rumbleEnd > 0 && SimClock.nanoTime() / 1000000 < rumbleEnd; }

    /** Set by SimGamepad for the two that a driver holds. Copies shake nothing, as on a real robot. */
    RobotBridge bridge = null;
    int number = 0;
    /** In milliseconds. 0 when nothing shakes, Long.MAX_VALUE when it goes on until told otherwise. */
    private long rumbleEnd = 0;

    private void send(ArrayList<RumbleEffect.Step> steps) {
        int[] numbers = new int[steps.size() * 3];
        long total = 0;
        for (int i = 0; i < steps.size(); i++) {
            RumbleEffect.Step step = steps.get(i);
            numbers[i * 3] = step.large;
            numbers[i * 3 + 1] = step.small;
            numbers[i * 3 + 2] = step.duration;
            total += step.duration;
        }
        if (bridge != null) bridge.rumble(number, numbers);
        if (steps.size() == 1 && steps.get(0).duration == RUMBLE_DURATION_CONTINUOUS) {
            rumbleEnd = steps.get(0).large == 0 && steps.get(0).small == 0 ? 0 : Long.MAX_VALUE;
        } else {
            rumbleEnd = SimClock.nanoTime() / 1000000 + total;
        }
    }

    private static NotInSimulatorException missing(String method) {
        return new NotInSimulatorException("Gamepad." + method);
    }

    /** A row of rumbles. */
    public static class RumbleEffect {
        public static class Step {
            public int large;
            public int small;
            public int duration;
        }

        public int user;
        public final ArrayList<Step> steps;

        private RumbleEffect(ArrayList<Step> steps) { this.steps = steps; }

        static Step step(double rumble1, double rumble2, int durationMs) {
            Step step = new Step();
            step.large = (int) Math.round(Range.clip(rumble1, 0, 1) * 255);
            step.small = (int) Math.round(Range.clip(rumble2, 0, 1) * 255);
            step.duration = durationMs;
            return step;
        }

        public static class Builder {
            private final ArrayList<Step> steps = new ArrayList<Step>();

            public Builder addStep(double rumble1, double rumble2, int durationMs) {
                steps.add(step(rumble1, rumble2, Math.max(durationMs, 0)));
                return this;
            }

            public RumbleEffect build() { return new RumbleEffect(steps); }
        }
    }

    /** Remembers a press or release until it is asked about. */
    private static final class Edges {
        private boolean last = false;
        private boolean pressed = false;
        private boolean released = false;

        void update(boolean now) {
            if (!last && now) pressed = true;
            if (last && !now) released = true;
            last = now;
        }

        boolean wasPressed() {
            boolean result = pressed;
            pressed = false;
            return result;
        }

        boolean wasReleased() {
            boolean result = released;
            released = false;
            return result;
        }
    }
}
