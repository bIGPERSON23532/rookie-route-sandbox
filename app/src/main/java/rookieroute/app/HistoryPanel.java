package rookieroute.app;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** The older versions of a project's code: what going back to one would change, and the button to do it. */
final class HistoryPanel {
    interface Action { void goBack(Map<String, String> files) throws IOException; }

    private final History history;
    private final Map<String, String> now = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final VBox list = new VBox(2);
    private final HBox tabs = new HBox(4);
    private final ListView<Diff.Line> code = new ListView<>();
    private final Label about = Ui.label("", "soft", "small"), wrong = Ui.label("", "problem-text");
    private final Button back = Ui.button("Go back to this version", null, "primary");
    private final String openFile;
    private Map<String, String> chosen;

    private HistoryPanel(History history, Map<String, String> now, String openFile) { this.history = history; this.now.putAll(now); this.openFile = openFile; }

    static void show(StackPane root, History history, Map<String, String> now, String openFile, Action action) { new HistoryPanel(history, now, openFile).show(root, action); }

    private void show(StackPane root, Action action) {
        Popup popup = new Popup(root);
        Button close = Ui.button("Close", popup::close, "glass");
        List<History.Version> versions = List.of();
        try { versions = history.versions(); } catch (IOException e) { say("Your older versions can't be read. " + e.getMessage()); }
        if (versions.isEmpty()) {
            popup.show(close, Ui.label("History", "title"), wrong.getText().isEmpty() ? Ui.label("There are no older versions yet. The app keeps one when you send code to the robot, and every few minutes while you work.", "soft") : wrong, close);
            return;
        }

        LocalDate day = null;
        Button first = null, different = null;
        for (History.Version version : versions) {
            LocalDateTime at = LocalDateTime.ofInstant(Instant.ofEpochMilli(version.time()), ZoneId.systemDefault());
            if (!at.toLocalDate().equals(day)) {
                day = at.toLocalDate();
                Label heading = Ui.label(dayName(day, LocalDate.now()), "heading");
                if (first != null) heading.getStyleClass().add("next-heading");
                list.getChildren().add(heading);
            }
            Button row = row(version, at);
            list.getChildren().add(row);
            if (first == null) first = row;
            else if (different == null) different = row;
        }
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinWidth(230);
        scroll.setPrefWidth(230);

        code.getStyleClass().add("code-lines");
        code.setCellFactory(view -> new LineCell());
        code.setFocusTraversable(false);
        tabs.setAlignment(Pos.CENTER_LEFT);
        ScrollPane tabScroll = new ScrollPane(tabs);
        tabScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        tabScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        tabScroll.setMinHeight(40);
        VBox right = new VBox(8, tabScroll, code, about);
        VBox.setVgrow(code, Priority.ALWAYS);
        BorderPane both = new BorderPane(right, null, null, null, scroll);
        BorderPane.setMargin(scroll, new javafx.geometry.Insets(0, 20, 0, 0));
        both.setPrefSize(Math.min(1000, root.getWidth() - 140), Math.min(620, root.getHeight() - 250));

        back.setOnAction(e -> {
            try { action.goBack(chosen); popup.close(); }
            catch (IOException problem) { say("That didn't work. " + problem.getMessage()); }
        });
        HBox buttons = new HBox(12, back, close, wrong);
        buttons.setAlignment(Pos.CENTER_LEFT);
        // The newest one is often the code that is open, so start with one that isn't.
        first.fire();
        if (now.equals(chosen) && different != null) different.fire(); else different = first;
        popup.show(different, Ui.label("History", "title"), both, buttons);
    }

    private void say(String text) { wrong.setText(text); }

    private Button row(History.Version version, LocalDateTime at) {
        String time = at.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        Label name = Ui.label(time, "card-name"), why = Ui.label(version.why().label, "soft", "small");
        name.setWrapText(false);
        why.setWrapText(false);
        Button row = Ui.button(null, null, "choice");
        row.setGraphic(new VBox(name, why));
        row.setAccessibleText(time + ", " + version.why().label);
        row.setMaxWidth(Double.MAX_VALUE);
        row.setOnAction(e -> {
            list.getChildren().forEach(n -> n.getStyleClass().remove("chosen"));
            row.getStyleClass().add("chosen");
            choose(version);
        });
        return row;
    }

    private void choose(History.Version version) {
        say("");
        tabs.getChildren().clear();
        code.getItems().clear();
        chosen = null;
        try { chosen = history.read(version); } catch (IOException e) { say("This version can't be read. " + e.getMessage()); }
        boolean same = now.equals(chosen);
        back.setDisable(chosen == null || same);
        about.setText(chosen == null ? "" : same ? "This is the code you have now." : "+ comes back    − goes away. The code you have now is kept as a version first.");
        if (chosen == null) return;
        TreeSet<String> files = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        files.addAll(now.keySet());
        files.addAll(chosen.keySet());
        Button open = null;
        for (String file : files) {
            boolean changed = !java.util.Objects.equals(now.get(file), chosen.get(file));
            Button tab = Ui.button(file + (!changed ? "" : !chosen.containsKey(file) ? " −" : !now.containsKey(file) ? " +" : " ±"), null, "file-tab");
            tab.setOnAction(e -> {
                tabs.getChildren().forEach(n -> n.getStyleClass().remove("chosen"));
                tab.getStyleClass().add("chosen");
                compare(now.getOrDefault(file, ""), chosen.getOrDefault(file, ""));
            });
            tabs.getChildren().add(tab);
            boolean better = open == null || changed && (open.getUserData() == null || file.equalsIgnoreCase(openFile)) || same && file.equalsIgnoreCase(openFile);
            if (changed) tab.setUserData(true);
            if (better) open = tab;
        }
        open.fire();
    }

    private void compare(String current, String older) {
        List<Diff.Line> lines = Diff.of(current, older);
        code.setItems(FXCollections.observableArrayList(lines));
        int first = 0;
        while (first < lines.size() && lines.get(first).sort() == Diff.Sort.SAME) first++;
        code.scrollTo(first == lines.size() ? 0 : Math.max(0, first - 3));
    }

    static String dayName(LocalDate day, LocalDate today) {
        if (day.equals(today)) return "Today";
        if (day.equals(today.minusDays(1))) return "Yesterday";
        return day.format(DateTimeFormatter.ofPattern(day.getYear() == today.getYear() ? "MMMM d" : "MMMM d, yyyy", Locale.ENGLISH));
    }

    private static final class LineCell extends ListCell<Diff.Line> {
        @Override protected void updateItem(Diff.Line line, boolean empty) {
            super.updateItem(line, empty);
            getStyleClass().removeAll("added", "removed");
            if (empty || line == null) { setText(null); return; }
            setText((line.sort() == Diff.Sort.ADDED ? "+ " : line.sort() == Diff.Sort.REMOVED ? "− " : "  ") + line.text().replace("\t", "    "));
            if (line.sort() != Diff.Sort.SAME) getStyleClass().add(line.sort() == Diff.Sort.ADDED ? "added" : "removed");
        }
    }
}
