package ftcsim;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.firstinspires.ftc.robotcore.external.Func;
import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * Formats and clears lines like the SDK's TelemetryImpl. The one difference is that every update()
 * is shown, where a real robot sends at most one every 250 ms.
 */
public class SimTelemetry implements Telemetry {
    private final RobotBridge bridge;
    private final DecimalFormat decimals = new DecimalFormat("0.####");
    private final List<Object> rows = new ArrayList<Object>();
    private boolean autoClear = true;
    private boolean clearOnAdd = false;
    private int msTransmissionInterval = 250;
    private String captionValueSeparator = " : ";
    private String itemSeparator = " | ";

    public SimTelemetry(RobotBridge bridge) { this.bridge = bridge; }

    @Override
    public boolean update() {
        StringBuilder text = new StringBuilder();
        for (Object row : rows) {
            if (text.length() > 0) text.append('\n');
            text.append(row);
        }
        bridge.setTelemetry(text.toString());
        clearOnAdd = autoClear;
        return true;
    }

    private void beforeAdd() {
        if (clearOnAdd) {
            clearOnAdd = false;
            clear();
        }
    }

    @Override
    public void clear() {
        for (Iterator<Object> i = rows.iterator(); i.hasNext();) {
            Object row = i.next();
            if (row instanceof SimLine) {
                SimLine line = (SimLine) row;
                removeUnretained(line.items);
                if (line.items.isEmpty()) i.remove();
            } else if (!((SimItem) row).isRetained()) {
                i.remove();
            }
        }
    }

    private static void removeUnretained(List<Object> items) {
        for (Iterator<Object> i = items.iterator(); i.hasNext();) {
            if (!((SimItem) i.next()).isRetained()) i.remove();
        }
    }

    @Override
    public void clearAll() {
        clearOnAdd = false;
        rows.clear();
    }

    private Item insert(List<Object> list, int index, String caption, Func<String> value, boolean producer) {
        SimItem item = new SimItem(list, caption, value, producer);
        list.add(index, item);
        return item;
    }

    private Func<String> formatted(final String format, final Object... args) {
        final String text = String.format(format, args);
        return new Func<String>() { @Override public String value() { return text; } };
    }

    private Func<String> plain(Object value) {
        final String text = value instanceof Double || value instanceof Float
                ? decimals.format(value) : value == null ? "" : value.toString();
        return new Func<String>() { @Override public String value() { return text; } };
    }

    private static <T> Func<String> produced(final String format, final Func<T> producer) {
        return new Func<String>() {
            @Override public String value() { return String.format(format, producer.value()); }
        };
    }

    @Override public Item addData(String caption, String format, Object... args) {
        beforeAdd();
        return insert(rows, rows.size(), caption, formatted(format, args), false);
    }

    @Override public Item addData(String caption, Object value) {
        beforeAdd();
        return insert(rows, rows.size(), caption, plain(value), false);
    }

    @Override public <T> Item addData(String caption, Func<T> valueProducer) {
        return addData(caption, "%s", valueProducer);
    }

    @Override public <T> Item addData(String caption, String format, Func<T> valueProducer) {
        beforeAdd();
        return insert(rows, rows.size(), caption, produced(format, valueProducer), true);
    }

    @Override public Line addLine() { return addLine(""); }

    @Override public Line addLine(String lineCaption) {
        beforeAdd();
        SimLine line = new SimLine(lineCaption);
        rows.add(line);
        return line;
    }

    @Override public boolean removeItem(Item item) {
        return item instanceof SimItem && ((SimItem) item).list.remove(item);
    }

    @Override public boolean removeLine(Line line) { return rows.remove(line); }
    @Override public boolean isAutoClear() { return autoClear; }
    @Override public void setAutoClear(boolean autoClear) { this.autoClear = autoClear; }
    @Override public int getMsTransmissionInterval() { return msTransmissionInterval; }
    @Override public void setMsTransmissionInterval(int interval) { msTransmissionInterval = interval; }
    @Override public String getItemSeparator() { return itemSeparator; }
    @Override public void setItemSeparator(String separator) { itemSeparator = separator; }
    @Override public String getCaptionValueSeparator() { return captionValueSeparator; }
    @Override public void setCaptionValueSeparator(String separator) { captionValueSeparator = separator; }

    @Override public void setNumDecimalPlaces(int min, int max) {
        decimals.setMinimumFractionDigits(min);
        decimals.setMaximumFractionDigits(max);
    }

    @Override public Object addAction(Runnable action) { throw missing("addAction()"); }
    @Override public boolean removeAction(Object token) { throw missing("removeAction()"); }
    @Override public void speak(String text) { throw missing("speak()"); }
    @Override public void speak(String text, String language, String country) { throw missing("speak()"); }
    @Override public void setDisplayFormat(DisplayFormat format) { throw missing("setDisplayFormat()"); }
    @Override public Log log() { throw missing("log()"); }

    private static NotInSimulatorException missing(String method) {
        return new NotInSimulatorException("telemetry." + method);
    }

    private final class SimLine implements Line {
        final String caption;
        final List<Object> items = new ArrayList<Object>();

        SimLine(String caption) { this.caption = caption; }

        @Override public Item addData(String caption, String format, Object... args) {
            beforeAdd();
            return insert(items, items.size(), caption, formatted(format, args), false);
        }

        @Override public Item addData(String caption, Object value) {
            beforeAdd();
            return insert(items, items.size(), caption, plain(value), false);
        }

        @Override public <T> Item addData(String caption, Func<T> valueProducer) {
            return addData(caption, "%s", valueProducer);
        }

        @Override public <T> Item addData(String caption, String format, Func<T> valueProducer) {
            beforeAdd();
            return insert(items, items.size(), caption, produced(format, valueProducer), true);
        }

        @Override public String toString() {
            StringBuilder text = new StringBuilder(caption);
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) text.append(itemSeparator);
                text.append(items.get(i));
            }
            return text.toString();
        }
    }

    private final class SimItem implements Item {
        final List<Object> list;
        private String caption;
        private Func<String> value;
        private boolean producer;
        private Boolean retained = null;

        SimItem(List<Object> list, String caption, Func<String> value, boolean producer) {
            this.list = list;
            this.caption = caption;
            this.value = value;
            this.producer = producer;
        }

        private Item set(Func<String> value, boolean producer) {
            this.value = value;
            this.producer = producer;
            return this;
        }

        private int next() { return list.indexOf(this) + 1; }

        @Override public String getCaption() { return caption; }
        @Override public Item setCaption(String caption) { this.caption = caption; return this; }
        @Override public Item setValue(String format, Object... args) { return set(formatted(format, args), false); }
        @Override public Item setValue(Object value) { return set(plain(value), false); }
        @Override public <T> Item setValue(Func<T> valueProducer) { return setValue("%s", valueProducer); }
        @Override public <T> Item setValue(String format, Func<T> valueProducer) {
            return set(produced(format, valueProducer), true);
        }
        @Override public Item setRetained(Boolean retained) { this.retained = retained; return this; }
        @Override public boolean isRetained() { return retained != null ? retained : producer; }

        @Override public Item addData(String caption, String format, Object... args) {
            beforeAdd();
            return insert(list, next(), caption, formatted(format, args), false);
        }

        @Override public Item addData(String caption, Object value) {
            beforeAdd();
            return insert(list, next(), caption, plain(value), false);
        }

        @Override public <T> Item addData(String caption, Func<T> valueProducer) {
            return addData(caption, "%s", valueProducer);
        }

        @Override public <T> Item addData(String caption, String format, Func<T> valueProducer) {
            beforeAdd();
            return insert(list, next(), caption, produced(format, valueProducer), true);
        }

        @Override public String toString() { return caption + captionValueSeparator + value.value(); }
    }
}
