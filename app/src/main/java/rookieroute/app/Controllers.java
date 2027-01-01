package rookieroute.app;

import com.studiohartman.jamepad.Configuration;
import com.studiohartman.jamepad.ControllerManager;
import com.studiohartman.jamepad.ControllerState;

/**
 * Real gamepads. The first one plugged in is gamepad1 and the second gamepad2. As on a real Driver Station, Start + A
 * makes a gamepad number 1 and Start + B number 2. A thread of its own reads them, so a slow driver can't hold up the window.
 */
final class Controllers {
    private static final int MOST = 4;
    /** Sticks rest a little off the middle. Movement smaller than this doesn't count. */
    private volatile double deadZone = Settings.USUAL_DEAD_ZONE / 100.0;

    /** What a gamepad is doing, in RobotBridge.readGamepad1's layout, and its name. */
    record Held(double[] state, String name) {}

    /** Which player each gamepad is: 1, 2, or 0 for none. */
    static final class Players {
        private final int[] player = new int[MOST];

        void update(int gamepad, boolean connected, boolean start, boolean a, boolean b) {
            if (!connected) { player[gamepad] = 0; return; }
            if (player[gamepad] == 0) player[gamepad] = holder(1) < 0 ? 1 : holder(2) < 0 ? 2 : 0;
            if (start && a) take(gamepad, 1);
            else if (start && b) take(gamepad, 2);
        }
        private void take(int gamepad, int number) {
            if (player[gamepad] == number) return;
            int before = holder(number);
            if (before >= 0) player[before] = player[gamepad]; // they swap
            player[gamepad] = number;
        }
        /** Which gamepad is this player's, or -1. */
        int holder(int number) { for (int i = 0; i < MOST; i++) if (player[i] == number) return i; return -1; }
    }

    private final Held[] held = new Held[2];
    /** Steps a program sent, as RobotBridge.rumble() has them, until the thread that owns the gamepads takes them. */
    private final int[][] asked = new int[2][];
    void rumble(int player, int[] steps) { synchronized (asked) { asked[player - 1] = steps; } }
    private volatile boolean closed;

    /** Starts looking for gamepads. If this computer can't, the keyboard still works. */
    void start() {
        Thread thread = new Thread(this::read, "gamepads");
        thread.setDaemon(true);
        thread.start();
    }

    private void read() {
        ControllerManager manager;
        try {
            Configuration settings = new Configuration();
            settings.maxNumControllers = MOST;
            manager = open(settings);
        } catch (Throwable cannot) { // also when Windows blocks the library
            System.err.println("Gamepads are off: " + cannot);
            return;
        }
        Players players = new Players();
        ControllerState[] states = new ControllerState[MOST];
        int[][] steps = new int[2][];
        int[] step = new int[2];
        long[] until = new long[2];
        while (!closed) {
            for (int p = 0; p < 2; p++) {
                synchronized (asked) { if (asked[p] != null) { steps[p] = asked[p]; step[p] = 0; until[p] = 0; asked[p] = null; } }
                long now = System.nanoTime() / 1_000_000;
                if (steps[p] == null || now < until[p]) continue;
                boolean over = step[p] + 2 >= steps[p].length;
                int large = over ? 0 : steps[p][step[p]], small = over ? 0 : steps[p][step[p] + 1], length = over ? 0 : steps[p][step[p] + 2] < 0 ? 10 * 60_000 : steps[p][step[p] + 2];
                int pad = players.holder(p + 1);
                try { if (pad >= 0) manager.getControllerIndex(pad).doVibration(large / 255f, small / 255f, length); } catch (com.studiohartman.jamepad.ControllerUnpluggedException gone) { /* nobody feels it */ }
                until[p] = now + length;
                step[p] += 3;
                if (over) steps[p] = null;
            }
            for (int i = 0; i < MOST; i++) {
                ControllerState s = states[i] = manager.getState(i);
                players.update(i, s.isConnected, s.start, s.a, s.b);
            }
            synchronized (held) {
                for (int p = 0; p < 2; p++) {
                    int from = players.holder(p + 1);
                    held[p] = from < 0 ? null : new Held(translate(states[from]), states[from].controllerType);
                }
            }
            try { Thread.sleep(8); } catch (InterruptedException e) { break; }
        }
        manager.quitSDLGamepad();
    }

    void close() { closed = true; }
    void setDeadZone(double part) { deadZone = part; }

    private static ControllerManager open(Configuration settings) {
        ControllerManager manager = new ControllerManager(settings, "/rookieroute/app/gamepads.txt"); // extra gamepads can be described there
        manager.initSDLGamepad();
        return manager;
    }

    /** Whether the gamepad library loads on this computer. */
    static boolean works() {
        try { open(new Configuration()).quitSDLGamepad(); return true; } catch (Throwable cannot) { return false; }
    }

    /** Player 1 or 2's gamepad, or null if there is none. */
    Held player(int number) { synchronized (held) { return held[number - 1]; } }

    private double[] translate(ControllerState s) {
        boolean[] buttons = {s.a, s.b, s.x, s.y, s.dpadUp, s.dpadDown, s.dpadLeft, s.dpadRight, s.lb, s.rb, s.leftStickClick, s.rightStickClick, s.start, s.back, s.guide};
        return layOut(s.leftStickX, s.leftStickY, s.rightStickX, s.rightStickY, s.leftTrigger, s.rightTrigger, buttons, deadZone);
    }

    /** A stick pushed up is negative, both here and on a robot. */
    static double[] layOut(double leftX, double leftY, double rightX, double rightY, double leftTrigger, double rightTrigger, boolean[] buttons, double deadZone) {
        double[] state = {leftX, leftY, rightX, rightY, leftTrigger, rightTrigger, 0};
        for (int i = 0; i < 6; i++) state[i] = rest(state[i], deadZone);
        for (int i = 0; i < buttons.length; i++) if (buttons[i]) state[6] += 1 << i;
        return state;
    }

    private static double rest(double value, double deadZone) {
        double size = Math.abs(value);
        return size <= deadZone ? 0 : Math.signum(value) * Math.min(1, (size - deadZone) / (1 - deadZone));
    }

    /** Two ways to hold the same gamepad, such as the keyboard and a real one. */
    static double[] join(double[] a, double[] b) {
        double[] both = new double[7];
        for (int i = 0; i < 6; i++) both[i] = Math.max(-1, Math.min(1, a[i] + b[i]));
        both[6] = (int) a[6] | (int) b[6];
        return both;
    }
}
