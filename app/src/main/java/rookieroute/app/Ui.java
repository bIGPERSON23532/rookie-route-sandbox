package rookieroute.app;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** Small pieces every part of the window uses. */
final class Ui {
    static final String SLIDERS = "M4 7.5h9M19 7.5h1M4 16.5h1M11 16.5h9M16 5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5ZM8 14a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5Z";
    static final String PANEL = "M4 5h16v14H4ZM10 5v14", POP_OUT = "M10 6H5v13h13v-5M14 5h5v5M19 5l-8 8";
    static final String PLAY = "M0 0v13.6L11 6.8z";
    static final String SQUARE = "M0 0h11v11h-11z";
    static final String MORE = "M0 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0ZM7 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0ZM14 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0Z";
    static final String DOWN = "M0 0 4.5 4.5 9 0", UP = "M0 4.5 4.5 0 9 4.5", CROSS = "M0 0 9 9M9 0 0 9";

    private Ui() {}

    static Label label(String text, String... classes) {
        Label label = new Label(text);
        label.getStyleClass().addAll(classes);
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    static Button button(String text, Runnable action, String... classes) {
        Button button = new Button(text);
        button.getStyleClass().addAll(classes);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.setOnAction(e -> action.run());
        return button;
    }

    static SVGPath icon(String path, String styleClass, double scale) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add(styleClass);
        icon.setScaleX(scale);
        icon.setScaleY(scale);
        return icon;
    }

    static Region gap() {
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        return gap;
    }

    /** One of a few things to start with. The first one added is chosen. The picture may be null. */
    static ToggleButton choice(ToggleGroup group, Node picture, String title, String about, Object data) {
        Label name = label(title, "card-name"), more = label(about, "soft", "small");
        name.setWrapText(false);
        more.setWrapText(false);
        ToggleButton choice = new ToggleButton(null, picture == null ? new VBox(3, name, more) : new VBox(3, picture, name, more));
        choice.getStyleClass().setAll("button", "start-choice");
        choice.setAccessibleText(title);
        choice.setUserData(data);
        choice.setToggleGroup(group);
        choice.setMinWidth(Region.USE_PREF_SIZE);
        if (group.getToggles().size() == 1) {
            group.selectToggle(choice);
            group.selectedToggleProperty().addListener((o, was, is) -> { if (is == null) group.selectToggle(was); });
        }
        return choice;
    }

    static void show(Node node, boolean on) {
        node.setVisible(on);
        node.setManaged(on);
    }
}
