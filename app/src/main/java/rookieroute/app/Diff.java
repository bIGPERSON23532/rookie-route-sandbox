package rookieroute.app;

import java.util.ArrayList;
import java.util.List;

/** Compares two texts line by line. */
final class Diff {
    private Diff() {}

    enum Sort { SAME, ADDED, REMOVED }
    record Line(Sort sort, String text) {}

    /** Longer than this, the changed part is shown as all removed and all added. */
    private static final long LARGEST = 9_000_000;

    /** The lines of both, with the removed ones before the added ones. */
    static List<Line> of(String before, String after) {
        List<String> a = lines(before), b = lines(after);
        List<Line> all = new ArrayList<>();
        int start = 0, end = 0;
        while (start < a.size() && start < b.size() && a.get(start).equals(b.get(start))) all.add(new Line(Sort.SAME, a.get(start++)));
        while (end < a.size() - start && end < b.size() - start && a.get(a.size() - 1 - end).equals(b.get(b.size() - 1 - end))) end++;
        middle(a.subList(start, a.size() - end), b.subList(start, b.size() - end), all);
        for (String line : a.subList(a.size() - end, a.size())) all.add(new Line(Sort.SAME, line));
        return all;
    }

    private static List<String> lines(String text) { return text.isEmpty() ? List.of() : List.of(text.split("\n", -1)); }

    private static void middle(List<String> a, List<String> b, List<Line> all) {
        if ((long) a.size() * b.size() > LARGEST) {
            for (String line : a) all.add(new Line(Sort.REMOVED, line));
            for (String line : b) all.add(new Line(Sort.ADDED, line));
            return;
        }
        // How many lines the rest of both have in common, from each pair of places
        int[][] common = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) for (int j = b.size() - 1; j >= 0; j--) common[i][j] = a.get(i).equals(b.get(j)) ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1]);
        int i = 0, j = 0;
        while (i < a.size() || j < b.size()) {
            if (i < a.size() && j < b.size() && a.get(i).equals(b.get(j))) { all.add(new Line(Sort.SAME, a.get(i++))); j++; }
            else if (i < a.size() && (j == b.size() || common[i + 1][j] >= common[i][j + 1])) all.add(new Line(Sort.REMOVED, a.get(i++)));
            else all.add(new Line(Sort.ADDED, b.get(j++)));
        }
    }
}
