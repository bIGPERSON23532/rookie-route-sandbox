package rookieroute.logs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Tables of text: one column for the time and one for each thing, or the three columns Timestamp, Key and Value. */
final class Csv {
    private Csv() {}

    static void read(String text, LogFile.Builder found) throws IOException {
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        String first = text.lines().filter(l -> !l.isBlank()).findFirst().orElse("");
        char split = first.contains("\t") ? '\t' : first.contains(";") && !first.contains(",") ? ';' : ',';
        List<List<String>> rows = rows(text, split);
        if (rows.size() < 2) throw new IOException("This isn't a WPILOG, RLOG or CSV file");
        List<String> head = rows.get(0);
        if (head.size() < 2 || head.stream().allMatch(h -> number(h, split) != null)) throw new IOException("The first line of a CSV file has to name its columns");
        boolean list = head.size() == 3 && head.get(1).strip().equalsIgnoreCase("key") && head.get(2).strip().equalsIgnoreCase("value");
        int timeAt = 0;
        for (int i = head.size() - 1; i >= 0; i--) if (head.get(i).strip().toLowerCase(Locale.ROOT).matches("(time ?stamp|time|t|seconds|elapsed|runtime|loop ?time).*")) timeAt = i;
        double unit = head.get(timeAt).toLowerCase(Locale.ROOT).matches(".*(ms|milli).*") ? 1e-3 : head.get(timeAt).toLowerCase(Locale.ROOT).matches(".*(nano|\\bns\\b).*") ? 1e-9 : head.get(timeAt).toLowerCase(Locale.ROOT).matches(".*(micro|\\bus\\b).*") ? 1e-6 : 1;
        boolean any = false;
        for (List<String> row : rows.subList(1, rows.size())) {
            Double time = timeAt < row.size() ? number(row.get(timeAt), split) : null;
            if (time == null) continue;
            any = true;
            if (list) { if (row.size() > 2) value(row.get(1), time * unit, row.get(2), split, found); continue; }
            for (int i = 0; i < Math.min(head.size(), row.size()); i++) if (i != timeAt && !head.get(i).isBlank()) value(head.get(i).strip(), time * unit, row.get(i), split, found);
        }
        if (!any) throw new IOException("No column of this file has times in it");
    }

    private static void value(String name, double time, String text, char split, LogFile.Builder found) {
        String value = text.strip();
        if (value.isEmpty() || value.equalsIgnoreCase("null")) return;
        Double number = number(value, split);
        if (number != null) found.number(name, time, number);
        else if (value.matches("(?i)true|false")) found.number(name, time, value.equalsIgnoreCase("true") ? 1 : 0);
        else if (value.matches("\\[[-\\d.eE;, ]*]")) { String[] parts = value.substring(1, value.length() - 1).split("[;,]"); double[] all = new double[parts.length]; try { for (int i = 0; i < all.length; i++) all[i] = Double.parseDouble(parts[i].strip()); } catch (NumberFormatException broken) { return; } found.numbers(name, time, all); }
        else found.text(name, time, value);
    }
    private static Double number(String text, char split) {
        String value = split == ';' ? text.strip().replace(',', '.') : text.strip(); // such files often have decimal commas
        if (!value.matches("[-+]?(\\d+\\.?\\d*|\\.\\d+)([eE][-+]?\\d+)?|NaN")) return null;
        return Double.valueOf(value);
    }

    private static List<List<String>> rows(String text, char split) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? text.charAt(i) : '\n';
            if (quoted && i < text.length()) { if (c != '"') cell.append(c); else if (i + 1 < text.length() && text.charAt(i + 1) == '"') { cell.append(c); i++; } else quoted = false; }
            else if (c == '"') quoted = true;
            else if (c == split || c == '\n') {
                row.add(cell.toString());
                cell.setLength(0);
                if (c == '\n') { if (row.size() > 1 || !row.get(0).isBlank()) rows.add(row); row = new ArrayList<>(); }
            } else if (c != '\r') cell.append(c);
        }
        return rows;
    }

    static String write(LogFile.Recording run) {
        StringBuilder out = new StringBuilder("Timestamp");
        for (String name : run.poses.keySet()) for (String part : new String[] {"x", "y", "heading"}) out.append(',').append(quote(name + "/" + part));
        for (String name : run.numbers.keySet()) out.append(',').append(quote(name));
        for (String name : run.texts.keySet()) out.append(',').append(quote(name));
        for (int i = 0; i < run.times.length; i++) {
            out.append('\n').append(String.format(Locale.ROOT, "%.3f", run.times[i]));
            for (Map.Entry<String, double[]> e : run.poses.entrySet()) for (int n = 0; n < 3; n++) out.append(',').append((float) e.getValue()[i * 3 + n]);
            for (double[] values : run.numbers.values()) out.append(',').append((float) values[i]);
            for (String[] values : run.texts.values()) out.append(',').append(quote(values[i]));
        }
        return out.append('\n').toString();
    }
    private static String quote(String text) { return text.matches("[\\w /.\\[\\]-]*") ? text : '"' + text.replace("\"", "\"\"") + '"'; }
}
