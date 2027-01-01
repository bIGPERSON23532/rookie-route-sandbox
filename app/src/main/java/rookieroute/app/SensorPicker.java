package rookieroute.app;

import java.util.List;
import java.util.function.BiConsumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotSetup.Place;
import rookieroute.sim.RobotSetup.Type;

/** Asks which sensor to add and where it goes. */
final class SensorPicker {
    private static final List<Type> ALL = List.of(Type.DISTANCE, Type.COLOR, Type.TOUCH, Type.CAMERA, Type.PINPOINT);

    private SensorPicker() {}

    static boolean hasRoom(RobotSetup setup) { return ALL.stream().anyMatch(type -> !setup.freePlaces(type).isEmpty()); }

    static void show(StackPane root, RobotSetup setup, BiConsumer<Type, Place> add) {
        Popup popup = new Popup(root);
        ToggleGroup types = new ToggleGroup();
        ToggleGroup[] places = new ToggleGroup[1];
        HBox sensors = new HBox(10), spots = new HBox(10);
        Label more = Ui.label("", "soft", "small");
        for (Type type : ALL) if (!setup.freePlaces(type).isEmpty()) sensors.getChildren().add(Ui.choice(types, null, title(type), about(type), type));
        for (Type type : ALL) if (setup.freePlaces(type).isEmpty()) {
            ToggleButton full = Ui.choice(types, null, title(type), "No place left for one", type);
            full.setDisable(true);
            sensors.getChildren().add(full);
        }
        Runnable draw = () -> {
            Type type = (Type) types.getSelectedToggle().getUserData();
            places[0] = new ToggleGroup();
            spots.getChildren().clear();
            for (Place place : setup.freePlaces(type)) spots.getChildren().add(Ui.choice(places[0], null, place.label, about(setup, type, place), place));
            // A space keeps the line's room, so the card doesn't jump
            more.setText(type == Type.COLOR ? (setup.kind().launches ? "Balls" : "Blocks") + " get colors while the robot has a color sensor."
                    : type == Type.CAMERA ? "While the robot has a camera, " + (setup.kind().launches ? "balls" : "blocks") + " get colors and four AprilTags stand around the field." + (setup.kind().mecanum ? " New file has an example that drives to a tag." : "") : " ");
        };
        types.selectedToggleProperty().addListener((o, was, is) -> { if (is != null) draw.run(); });
        draw.run();
        Button go = Ui.button("Add sensor", () -> {
            popup.close();
            add.accept((Type) types.getSelectedToggle().getUserData(), (Place) places[0].getSelectedToggle().getUserData());
        }, "primary");
        HBox buttons = new HBox(12, go, Ui.button("Cancel", popup::close, "glass"));
        buttons.setAlignment(Pos.CENTER_LEFT);
        spots.setMinWidth(770); // room for four, so the card keeps its size
        popup.show((ToggleButton) types.getSelectedToggle(), Ui.label("Add a sensor", "title"), new VBox(8, Ui.label("Sensor", "heading"), sensors), new VBox(8, Ui.label("Where", "heading"), spots, more), buttons);
    }

    private static String title(Type type) { return switch (type) { case DISTANCE -> "Distance"; case COLOR -> "Color"; case CAMERA -> "Camera"; case PINPOINT -> "Pinpoint"; default -> "Touch"; }; }
    private static String about(Type type) { return switch (type) { case DISTANCE -> "How far away something is"; case COLOR -> "What color something is"; case CAMERA -> "Finds AprilTags and colors"; case PINPOINT -> "Where the robot is"; default -> "A button something presses"; }; }

    private static String about(RobotSetup setup, Type type, Place place) {
        return switch (place) {
            case FRONT_UP -> "Looks up at the HIVES";
            case FRONT -> type == Type.DISTANCE || type == Type.CAMERA ? "Looks ahead" : type == Type.COLOR ? "Sees what is close ahead" : setup.kind().hasArm ? "Lift the claw to reach walls" : "Pressed when you hit something";
            case BACK -> type == Type.DISTANCE || type == Type.CAMERA ? "Looks behind" : "Pressed when you back up";
            case INSIDE -> "Measures where the robot is";
            case LEFT -> "Looks to the left";
            case RIGHT -> "Looks to the right";
            case ARM_DOWN -> "Pressed when the arm is down";
            case CLAW -> "Sees the block you hold";
            case NEXT_BALL -> "Sees the ball you launch next";
        };
    }
}
