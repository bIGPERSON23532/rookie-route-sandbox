package com.acmerobotics.dashboard.telemetry;

import com.acmerobotics.dashboard.canvas.Canvas;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TelemetryPacket {
    private final Map<String, String> data = new LinkedHashMap<String, String>();
    private final List<String> lines = new ArrayList<String>();
    private final Canvas canvas = new Canvas();

    public TelemetryPacket() {}

    public TelemetryPacket(boolean defaultField) {}

    public void put(String key, Object value) { data.put(key, String.valueOf(value)); }
    public void putAll(Map<String, Object> map) { for (Map.Entry<String, Object> each : map.entrySet()) put(each.getKey(), each.getValue()); }
    public void addLine(String line) { lines.add(line); }
    public void clearLines() { lines.clear(); }
    public long addTimestamp() { return 0; } // graphs already know robot time
    /** Drawn over the field. */
    public Canvas fieldOverlay() { return canvas; }
    /** Drawn below everything else. Here both are the same. */
    public Canvas field() { return canvas; }

    public String text() {
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, String> each : data.entrySet()) text.append(each.getKey()).append(" : ").append(each.getValue()).append('\n');
        for (String line : lines) text.append(line).append('\n');
        return text.toString();
    }
}
