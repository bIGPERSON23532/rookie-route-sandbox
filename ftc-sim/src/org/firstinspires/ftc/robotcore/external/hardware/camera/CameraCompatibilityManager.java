package org.firstinspires.ftc.robotcore.external.hardware.camera;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Workarounds for some real cameras. They are remembered, and do nothing to a simulated one. */
public abstract class CameraCompatibilityManager {
    public enum Quirk { RESET_ALT_SETTING_ON_RELEASE, AVOID_LIB_USB_RESET_DEVICE }

    private static final CameraCompatibilityManager ONLY = new CameraCompatibilityManager() {
        private final Map<String, List<Quirk>> quirks = new HashMap<String, List<Quirk>>();
        @Override public void addQuirk(int vid, int pid, Quirk quirk) {
            List<Quirk> known = getQuirks(vid, pid);
            if (!known.contains(quirk)) known.add(quirk);
            quirks.put(vid + ":" + pid, known);
        }
        @Override public void removeQuirk(int vid, int pid, Quirk quirk) {
            List<Quirk> known = getQuirks(vid, pid);
            known.remove(quirk);
            quirks.put(vid + ":" + pid, known);
        }
        @Override public List<Quirk> getQuirks(int vid, int pid) {
            List<Quirk> known = quirks.get(vid + ":" + pid);
            return known == null ? new ArrayList<Quirk>() : new ArrayList<Quirk>(known);
        }
    };

    public static CameraCompatibilityManager getInstance() { return ONLY; }

    public abstract void addQuirk(int vid, int pid, Quirk quirk);

    public abstract void removeQuirk(int vid, int pid, Quirk quirk);

    public abstract List<Quirk> getQuirks(int vid, int pid);
}
