package rookieroute.app;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** The settings, in a card over the window. A change counts at once, so there is nothing to save. */
final class SettingsPanel {
    private static final double WIDTH = 580;

    private final StackPane root;
    private final Settings settings;
    /** Makes the window follow the settings. */
    private final Runnable apply;
    private final Runnable testSound;
    private final Popup popup;
    private final VBox rows = new VBox();
    private final Map<Pad.Input, Button> keys = new EnumMap<>(Pad.Input.class);
    /** The one waiting for a new key, or null. */
    private Pad.Input waiting;

    private SettingsPanel(StackPane root, Settings settings, Runnable apply, Runnable testSound) {
        this.root = root;
        this.settings = settings;
        this.apply = apply;
        this.testSound = testSound;
        popup = new Popup(root);
    }

    static void show(StackPane root, Settings settings, Runnable apply, Runnable testSound) { new SettingsPanel(root, settings, apply, testSound).show(); }

    private void show() {
        rows.getStyleClass().add("settings");
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefWidth(WIDTH);
        scroll.setMinHeight(0);
        Button done = Ui.button("Done", popup::close, "primary");
        HBox end = new HBox(12, done, Ui.gap(), Ui.button("Put everything back", () -> { settings.reset(); apply.run(); draw(); }, "glass"));
        end.setAlignment(Pos.CENTER_LEFT);
        draw();
        popup.onEscape(() -> { if (waiting == null) return false; wait(null); return true; });
        popup.show(done, Ui.label("Settings", "title"), scroll, end);
        // Before any button sees it, because Space or Enter could be the new key.
        rows.addEventFilter(KeyEvent.KEY_PRESSED, this::pressed);
        rows.addEventFilter(KeyEvent.KEY_RELEASED, e -> { if (waiting != null) e.consume(); });
    }

    private void draw() {
        waiting = null;
        List<Node> all = new ArrayList<>();
        all.add(heading("Look"));
        all.add(row("Theme", null, choice(Settings.Theme.values(), t -> t.label, settings.theme(), settings::setTheme)));

        all.add(heading("Code"));
        all.add(row("Text size", "Ctrl + and Ctrl − work too", slider("Text size", Settings.SMALLEST, Settings.LARGEST, settings.codeSize(), n -> n + " px", settings::setCodeSize, () -> {})));
        all.add(check("Suggest code while I type", "When off, Ctrl + Space still opens the list", settings.suggests(), settings::setSuggests));
        all.add(check("Close brackets and quotes for me", null, settings.closesBrackets(), settings::setClosesBrackets));
        all.add(check("Wrap long lines", null, settings.wraps(), settings::setWraps));

        all.add(heading("Sound"));
        Slider[] volume = new Slider[1];
        Node loud = slider("Volume", 0, 100, settings.volume(), n -> n + "%", settings::setVolume, testSound, volume);
        volume[0].setDisable(!settings.sound());
        all.add(check("Sounds", null, settings.sound(), on -> { settings.setSound(on); volume[0].setDisable(!on); apply.run(); testSound.run(); }));
        all.add(row("Volume", null, loud));

        all.add(heading("Field"));
        all.add(row("Camera when a project opens", null, choice(FieldView.Camera.values(), c -> c.label, settings.camera(), settings::setCamera)));
        all.add(check("Camera glides", "Turn this off if moving views make you dizzy", settings.glides(), settings::setGlides));
        all.add(check("Red trail behind the robot", null, settings.showsTrail(), settings::setShowsTrail));

        all.add(heading("Camera"));
        all.add(check("Use this computer's camera", "Your program sees it in place of the field. Nothing is saved or sent", settings.laptopCamera(), settings::setLaptopCamera));

        all.add(heading("Gamepad"));
        all.add(row("Dead zone", "Raise it if the robot creeps by itself", slider("Dead zone", 0, Settings.LARGEST_DEAD_ZONE, settings.deadZone(), n -> n + "%", settings::setDeadZone, () -> {})));

        all.add(heading("Keyboard as gamepad 1"));
        all.add(Ui.label("Press a key's box, then the new key. If it is taken, the two swap.", "soft", "small"));
        all.add(keyGrid());
        rows.getChildren().setAll(all);
    }

    /* ---- Keys ---- */

    private Node keyGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(7);
        Pad.Input[] inputs = Pad.Input.values();
        int half = (inputs.length + 1) / 2;
        for (int i = 0; i < inputs.length; i++) {
            Pad.Input input = inputs[i];
            Button key = Ui.button("", () -> wait(waiting == input ? null : input), "set-key");
            keys.put(input, key);
            Label name = Ui.label(input.label, "soft");
            name.setMinWidth(130);
            grid.add(name, i / half * 2, i % half);
            grid.add(key, i / half * 2 + 1, i % half);
        }
        drawKeys();
        return grid;
    }

    private void drawKeys() {
        Map<Pad.Input, KeyCode> now = settings.keys();
        keys.forEach((input, button) -> {
            boolean waits = input == waiting;
            button.setText(waits ? "Press a key" : Pad.nameOf(now.get(input)));
            button.setAccessibleText("Key for " + input.label);
            button.getStyleClass().remove("waiting");
            if (waits) button.getStyleClass().add("waiting");
        });
    }

    private void wait(Pad.Input next) { waiting = next; drawKeys(); }

    private void pressed(KeyEvent e) {
        if (waiting == null) return;
        e.consume();
        if (!Pad.allows(e.getCode())) return;
        settings.setKey(waiting, e.getCode());
        wait(null);
        apply.run();
    }

    /* ---- Pieces ---- */

    private static Label heading(String text) { return Ui.label(text, "heading", "settings-heading"); }

    private static Node row(String text, String about, Node control) {
        VBox words = new VBox(1, Ui.label(text));
        if (about != null) words.getChildren().add(Ui.label(about, "dim", "small"));
        words.setAlignment(Pos.CENTER_LEFT);
        HBox row = new HBox(16, words, Ui.gap(), control);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("settings-row");
        return row;
    }

    private Node check(String text, String about, boolean on, Consumer<Boolean> set) {
        CheckBox box = new CheckBox();
        box.setAccessibleText(text);
        box.setSelected(on);
        box.selectedProperty().addListener((o, was, is) -> { set.accept(is); apply.run(); });
        Node row = row(text, about, box);
        row.setOnMouseClicked(e -> { if (e.getTarget() != box) box.fire(); }); // the words count too
        box.setOnMouseClicked(e -> e.consume());
        return row;
    }

    private <T> Node choice(T[] options, java.util.function.Function<T, String> name, T now, Consumer<T> set) {
        HBox all = new HBox();
        all.getStyleClass().add("tabs");
        all.setMinWidth(HBox.USE_PREF_SIZE);
        for (T option : options) {
            Button button = Ui.button(name.apply(option), null, "tab");
            if (option.equals(now)) button.getStyleClass().add("chosen");
            button.setOnAction(e -> {
                set.accept(option);
                all.getChildren().forEach(n -> n.getStyleClass().remove("chosen"));
                button.getStyleClass().add("chosen");
                apply.run();
            });
            all.getChildren().add(button);
        }
        return all;
    }

    private Node slider(String what, int least, int most, int now, IntFunction<String> name, IntConsumer set, Runnable letGo, Slider... made) {
        Slider slider = new Slider(least, most, now);
        slider.setAccessibleText(what);
        slider.setBlockIncrement(1);
        Label value = Ui.label(name.apply(now), "soft");
        value.setMinWidth(48);
        int[] last = {now};
        slider.valueProperty().addListener((o, was, is) -> {
            int next = (int) Math.round(is.doubleValue());
            if (next == last[0]) return;
            last[0] = next;
            value.setText(name.apply(next));
            set.accept(next);
            apply.run();
            if (!slider.isValueChanging() && !slider.isPressed()) letGo.run();
        });
        slider.setOnMouseReleased(e -> letGo.run());
        if (made.length > 0) made[0] = slider;
        HBox both = new HBox(12, slider, value);
        both.setAlignment(Pos.CENTER_RIGHT);
        both.setMinWidth(HBox.USE_PREF_SIZE);
        return both;
    }
}
