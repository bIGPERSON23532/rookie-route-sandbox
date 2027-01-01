package rookieroute.app;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import rookieroute.game.Alliance;
import rookieroute.game.Match;
import rookieroute.game.Score;
import rookieroute.sim.MatchState;

/** Where the points come from, what happened, and which rules were broken. */
final class ScorePanel extends HBox {
    private final VBox points = new VBox(), events = new VBox();
    private final javafx.scene.control.ScrollPane scroll;
    private Object drawn = this;
    private int shown = -1;

    ScorePanel() {
        points.getStyleClass().add("rows");
        events.getStyleClass().add("rows");
        var left = Ui.scroll(points);
        scroll = Ui.scroll(events);
        left.setPrefWidth(330);
        left.setMinWidth(230);
        HBox.setHgrow(scroll, Priority.ALWAYS);
        setMinHeight(0);
        getStyleClass().add("score-panel");
        getChildren().addAll(left, scroll);
    }

    void show(MatchState match) {
        if (match == null) { if (drawn != null) { drawn = null; shown = -1; points.getChildren().setAll(Ui.label("Only the BIOBUZZ\u2122 field has a score.", "soft", "empty")); events.getChildren().clear(); } return; }
        Object now = List.of(match.red(), match.blue(), match.alliance());
        if (!now.equals(drawn)) {
            drawn = now;
            Score own = match.own();
            points.getChildren().clear();
            for (Score.Line line : own.lines()) points.getChildren().add(row(line.what() + (line.count() > 1 ? "  \u00d7 " + line.count() : ""), "+" + line.points(), false));
            if (own.lines().isEmpty()) points.getChildren().add(Ui.label("No points yet", "dim", "empty"));
            points.getChildren().add(Ui.label("Ranking points", "heading", "group"));
            points.getChildren().add(row("SWARM", Math.min(own.swarm(), Score.SWARM) + " of " + Score.SWARM + " points", own.swarm() >= Score.SWARM));
            points.getChildren().add(row("POLLINATOR 1", Math.min(own.tips(), Score.POLLINATOR_1) + " of " + Score.POLLINATOR_1 + " TIPS", own.tips() >= Score.POLLINATOR_1));
            points.getChildren().add(row("POLLINATOR 2", Math.min(own.tips(), Score.POLLINATOR_2) + " of " + Score.POLLINATOR_2 + " TIPS", own.tips() >= Score.POLLINATOR_2));
        }
        if (match.events().size() == shown) return;
        if (match.events().size() < shown || shown < 0) { events.getChildren().clear(); shown = 0; }
        for (Match.Event e : match.events().subList(shown, match.events().size())) {
            Label time = Ui.label(time(e.seconds()), "mono", "small", "dim"), text = Ui.label(e.rule() == null ? e.text() : e.rule().number + "  " + e.text(), e.rule() == null ? "plain" : "problem-text");
            time.setMinWidth(42);
            Label plus = Ui.label(e.points() > 0 ? "+" + e.points() : "", e.alliance() == Alliance.RED ? "red-side" : "blue-side");
            plus.setMinWidth(Label.USE_PREF_SIZE);
            HBox row = new HBox(8, time, text, Ui.gap(), plus);
            row.setAlignment(Pos.BASELINE_LEFT);
            row.getStyleClass().add("line");
            events.getChildren().add(row);
        }
        shown = match.events().size();
        javafx.application.Platform.runLater(() -> scroll.setVvalue(1));
    }
    static String time(double seconds) { int s = (int) seconds; return s / 60 + ":" + String.format("%02d", s % 60); }
    private static Node row(String what, String count, boolean done) {
        Label right = Ui.label(count, done ? "good" : "mono", "small");
        right.setMinWidth(Label.USE_PREF_SIZE);
        HBox row = new HBox(8, Ui.label(what), Ui.gap(), right);
        row.setAlignment(Pos.BASELINE_LEFT);
        row.getStyleClass().add("line");
        return row;
    }
}
