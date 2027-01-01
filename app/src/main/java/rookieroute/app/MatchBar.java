package rookieroute.app;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import rookieroute.sim.MatchState;

/** The scoreboard over the field: both alliances' points, and the MATCH's clock. */
final class MatchBar extends HBox {
    private final Label red = Ui.label("0", "points", "red"), blue = Ui.label("0", "points", "blue"), clock = Ui.label("", "match-clock"), phase = Ui.label("", "small", "soft");
    final Button nectar;

    MatchBar(Runnable enter) {
        VBox middle = new VBox(clock, phase);
        middle.setAlignment(Pos.CENTER);
        middle.getStyleClass().add("match-middle");
        nectar = Ui.button("", enter, "nectar");
        for (Label l : new Label[] {red, blue}) l.setMinWidth(USE_PREF_SIZE);
        getStyleClass().add("match-bar");
        setAlignment(Pos.CENTER);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setPickOnBounds(false);
        getChildren().addAll(red, middle, blue, nectar);
    }

    void show(MatchState match) {
        if (isVisible() != (match != null)) Ui.show(this, match != null);
        if (match == null) return;
        set(red, String.valueOf(match.red().total()));
        set(blue, String.valueOf(match.blue().total()));
        boolean practice = match.phase() == rookieroute.game.Match.Phase.PRACTICE;
        set(clock, practice ? "Practice" : ScorePanel.time(Math.ceil(match.clock())));
        set(phase, practice ? "no clock" : match.phase().label);
        int waiting = match.alliance() == rookieroute.game.Alliance.RED ? match.redWaiting() : match.blueWaiting();
        String text = "Enter NECTAR (N)  " + waiting + " left";
        if (!text.equals(nectar.getText())) nectar.setText(text);
        if (nectar.isDisabled() == match.mayEnter()) nectar.setDisable(!match.mayEnter());
    }
    private static void set(Label label, String text) { if (!label.getText().equals(text)) label.setText(text); }
}
