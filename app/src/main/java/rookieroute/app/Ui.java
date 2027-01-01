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
    static final String SQUARE_LINE = "M6.5 6.5h11v11h-11z", SQUARE = "M0 0h11v11h-11z";
    static final String MORE = "M0 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0ZM7 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0ZM14 2a2 2 0 1 0 4 0 2 2 0 1 0-4 0Z";
    static final String RIGHT = "M0 0 4.5 4.5 0 9", DOWN_LINE = "M6 9l6 6 6-6", UP_LINE = "M6 15l6-6 6 6", DOWN = "M0 0 4.5 4.5 9 0", UP = "M0 4.5 4.5 0 9 4.5", CROSS = "M0 0 9 9M9 0 0 9";

    /* Drawn with lines, on a square of 24. */
    static final String FILES = "M3.5 6.5h6l2 2h9v10h-17z", SEARCH = "M10.5 4.5a6 6 0 1 0 0 12 6 6 0 0 0 0-12zM15 15l5 5", STRUCTURE = "M5 4v14h6M5 9h6M14 7h6v4h-6zM14 16h6v4h-6z", HISTORY = "M4.5 12a7.5 7.5 0 1 1 2.4 5.5M4.5 17.5v-4h4M12 8v4.5l3 2",
            CHIP = "M7 7h10v10H7zM10 4v3M14 4v3M10 17v3M14 17v3M4 10h3M4 14h3M17 10h3M17 14h3", PROBLEMS = "M12 4 21 19.5H3zM12 10v4.5M12 17v.1", BUG = "M8 9.5a4 4 0 0 1 8 0v5a4 4 0 0 1-8 0zM9 6 7.5 4M15 6l1.5-2M8 10.5H4M8 14.5H4.5M16 10.5h4M16 14.5h3.5",
            TUNING = "M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4", LOG = "M5 6h14M5 10.5h10M5 15h14M5 19.5h7", PLUS = "M12 5v14M5 12h14", CLOSE = "M6.5 6.5l11 11M17.5 6.5l-11 11", PAUSE = "M8 5v14M16 5v14", RUN = "M7 4.5v15l12-7.5z", RESUME = "M5 5v14M9 5v14l11-7z",
            OVER = "M4 13a7.5 7.5 0 0 1 14.5-2.5M19 5.5v5.5h-5.5M12 17.5v.1", INTO = "M12 3.5v10M8 10l4 4 4-4M12 19v.1", OUT = "M12 14.5v-10M8 8l4-4 4 4M12 19v.1", TRASH = "M5 7h14M9.5 7V4.5h5V7M7 7l1 12.5h8L17 7", KEEP = "M5 5h11l3 3v11H5zM8.5 5v5h6V5M8.5 19v-5h7v5",
            SCREEN = "M4 5h16v11H4ZM9 20h6M12 16v4", RESET = "M5 5v5h5M5.5 10a7.5 7.5 0 1 1-1 4", SCORE = "M5 20V11M12 20V5M19 20v-6", GRAPH = "M4 4v16h16M7 15l4-5 3 3 5-7", FOLDER = "M3.5 6.5h6l2 2h9v10h-17z", ARROW = "M4 8h8V4l8 8-8 8v-4H4z", PHONE = "M7 3.5h10v17H7zM10.5 17.5h3";

    private Ui() {}

    /** A button that is only an icon. Its name and keys show on hover. */
    static Button tool(String icon, String name, String keys, Runnable action, String... classes) {
        Button button = button(null, action, "tool");
        button.getStyleClass().addAll(classes);
        button.setGraphic(icon(icon, "tool-icon", 0.75));
        button.setAccessibleText(name);
        button.setTooltip(new javafx.scene.control.Tooltip(keys == null ? name : name + " (" + keys + ")"));
        return button;
    }
    /** The line above a panel: its name, and what can be done with it. */
    static HBox bar(String name, Node... end) {
        Label title = label(name, "bar-title");
        title.setWrapText(false);
        HBox bar = new HBox(4, title, gap());
        bar.getChildren().addAll(end);
        bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        bar.getStyleClass().add("bar");
        return bar;
    }
    static javafx.scene.control.ScrollPane scroll(Node content) {
        javafx.scene.control.ScrollPane scroll = new javafx.scene.control.ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return scroll;
    }
    /** Marks which one of these is chosen. */
    static void choose(Node node, boolean on) { node.getStyleClass().remove("chosen"); if (on) node.getStyleClass().add("chosen"); }
    static <T> javafx.scene.control.ComboBox<T> combo(String name, java.util.List<T> all, T now, java.util.function.Function<T, String> text, java.util.function.Consumer<T> set) {
        javafx.scene.control.ComboBox<T> box = new javafx.scene.control.ComboBox<>();
        box.getItems().setAll(all);
        box.setConverter(new javafx.util.StringConverter<>() { @Override public String toString(T one) { return one == null ? "" : text.apply(one); } @Override public T fromString(String s) { return null; } });
        box.setValue(now);
        box.setAccessibleText(name);
        box.setVisibleRowCount(14);
        box.setOnAction(e -> { if (box.getValue() != null) set.accept(box.getValue()); });
        return box;
    }
    /** A few choices side by side, such as Red and Blue. */
    static <T> HBox segments(java.util.List<T> all, java.util.function.Function<T, String> name, T now, java.util.function.Consumer<T> set) {
        HBox row = new HBox();
        row.getStyleClass().add("segments");
        row.setMinWidth(Region.USE_PREF_SIZE);
        row.setMaxHeight(Region.USE_PREF_SIZE);
        for (T one : all) {
            Button button = button(name.apply(one), () -> set.accept(one), "segment");
            choose(button, one.equals(now));
            row.getChildren().add(button);
        }
        return row;
    }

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
        if (picture != null) choice.setPrefWidth(200); // the same for all of them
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
