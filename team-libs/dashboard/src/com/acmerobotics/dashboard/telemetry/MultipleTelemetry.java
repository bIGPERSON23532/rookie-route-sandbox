package com.acmerobotics.dashboard.telemetry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.firstinspires.ftc.robotcore.external.Func;
import org.firstinspires.ftc.robotcore.external.Telemetry;

/** Writes the same telemetry to several places, usually the Driver Station and the dashboard. */
public class MultipleTelemetry implements Telemetry {
    private final List<Telemetry> all;

    public MultipleTelemetry(Telemetry... telemetryList) { all = new ArrayList<Telemetry>(Arrays.asList(telemetryList)); }

    public void addTelemetry(Telemetry telemetry) { all.add(telemetry); }

    private Telemetry first() { return all.get(0); }

    @Override public Item addData(String caption, String format, Object... args) { Items items = new Items(); for (Telemetry each : all) items.all.add(each.addData(caption, format, args)); return items; }
    @Override public Item addData(String caption, Object value) { Items items = new Items(); for (Telemetry each : all) items.all.add(each.addData(caption, value)); return items; }
    @Override public <T> Item addData(String caption, Func<T> producer) { Items items = new Items(); for (Telemetry each : all) items.all.add(each.addData(caption, producer)); return items; }
    @Override public <T> Item addData(String caption, String format, Func<T> producer) { Items items = new Items(); for (Telemetry each : all) items.all.add(each.addData(caption, format, producer)); return items; }
    @Override public boolean removeItem(Item item) { for (int i = 0; i < all.size(); i++) all.get(i).removeItem(((Items) item).all.get(i)); return true; }
    @Override public void clear() { for (Telemetry each : all) each.clear(); }
    @Override public void clearAll() { for (Telemetry each : all) each.clearAll(); }
    @Override public Object addAction(Runnable action) { return first().addAction(action); }
    @Override public boolean removeAction(Object token) { return first().removeAction(token); }
    @Override public void speak(String text) { first().speak(text); }
    @Override public void speak(String text, String language, String country) { first().speak(text, language, country); }
    @Override public boolean update() { for (Telemetry each : all) each.update(); return true; }
    @Override public Line addLine() { return addLine(""); }
    @Override public Line addLine(String caption) { Lines lines = new Lines(); for (Telemetry each : all) lines.all.add(each.addLine(caption)); return lines; }
    @Override public boolean removeLine(Line line) { for (int i = 0; i < all.size(); i++) all.get(i).removeLine(((Lines) line).all.get(i)); return true; }
    @Override public boolean isAutoClear() { return first().isAutoClear(); }
    @Override public void setAutoClear(boolean autoClear) { for (Telemetry each : all) each.setAutoClear(autoClear); }
    @Override public int getMsTransmissionInterval() { return first().getMsTransmissionInterval(); }
    @Override public void setMsTransmissionInterval(int interval) { for (Telemetry each : all) each.setMsTransmissionInterval(interval); }
    @Override public String getItemSeparator() { return first().getItemSeparator(); }
    @Override public void setItemSeparator(String separator) { for (Telemetry each : all) each.setItemSeparator(separator); }
    @Override public String getCaptionValueSeparator() { return first().getCaptionValueSeparator(); }
    @Override public void setCaptionValueSeparator(String separator) { for (Telemetry each : all) each.setCaptionValueSeparator(separator); }
    @Override public void setDisplayFormat(DisplayFormat format) { for (Telemetry each : all) each.setDisplayFormat(format); }
    @Override public Log log() { return first().log(); }

    private static final class Items implements Item {
        final List<Item> all = new ArrayList<Item>();
        @Override public String getCaption() { return all.get(0).getCaption(); }
        @Override public Item setCaption(String caption) { for (Item each : all) each.setCaption(caption); return this; }
        @Override public Item setValue(String format, Object... args) { for (Item each : all) each.setValue(format, args); return this; }
        @Override public Item setValue(Object value) { for (Item each : all) each.setValue(value); return this; }
        @Override public <T> Item setValue(Func<T> producer) { for (Item each : all) each.setValue(producer); return this; }
        @Override public <T> Item setValue(String format, Func<T> producer) { for (Item each : all) each.setValue(format, producer); return this; }
        @Override public Item setRetained(Boolean retained) { for (Item each : all) each.setRetained(retained); return this; }
        @Override public boolean isRetained() { return all.get(0).isRetained(); }
        @Override public Item addData(String caption, String format, Object... args) { Items next = new Items(); for (Item each : all) next.all.add(each.addData(caption, format, args)); return next; }
        @Override public Item addData(String caption, Object value) { Items next = new Items(); for (Item each : all) next.all.add(each.addData(caption, value)); return next; }
        @Override public <T> Item addData(String caption, Func<T> producer) { Items next = new Items(); for (Item each : all) next.all.add(each.addData(caption, producer)); return next; }
        @Override public <T> Item addData(String caption, String format, Func<T> producer) { Items next = new Items(); for (Item each : all) next.all.add(each.addData(caption, format, producer)); return next; }
    }

    private static final class Lines implements Line {
        final List<Line> all = new ArrayList<Line>();
        @Override public Item addData(String caption, String format, Object... args) { Items next = new Items(); for (Line each : all) next.all.add(each.addData(caption, format, args)); return next; }
        @Override public Item addData(String caption, Object value) { Items next = new Items(); for (Line each : all) next.all.add(each.addData(caption, value)); return next; }
        @Override public <T> Item addData(String caption, Func<T> producer) { Items next = new Items(); for (Line each : all) next.all.add(each.addData(caption, producer)); return next; }
        @Override public <T> Item addData(String caption, String format, Func<T> producer) { Items next = new Items(); for (Line each : all) next.all.add(each.addData(caption, format, producer)); return next; }
    }
}
