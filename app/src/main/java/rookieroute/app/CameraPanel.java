package rookieroute.app;

import ftcsim.RobotBridge;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.BoundingBox;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import rookieroute.sim.CameraView;
import rookieroute.sim.RobotSetup;

/** What the robot's camera sees, in a corner of the field, with what the code found drawn over it. Draws nothing while it is hidden or the camera is off. */
final class CameraPanel extends VBox {
    /** Milliseconds between pictures, so that a slow laptop can keep up. */
    private static final double BETWEEN = 1000 / 15.0;
    /** How high a label is, and about how wide one of its letters is. */
    private static final double LABEL = 17, LETTER = 7;
    private static final double SMALLEST = 176, LARGEST = 264;

    private final Settings settings;
    private final Label name = Ui.label("", "card-name", "small");
    private final Button hide = Ui.button("Hide", () -> setShown(false), "link", "small"), open = Ui.button("Show camera", () -> setShown(true), "glass");
    private final HBox top = new HBox(8, name, Ui.gap(), hide);
    private final Label off = Ui.label("Off. The picture is here while your code uses the camera.", "soft", "small", "camera-off");
    private final StackPane picture = new StackPane();
    private final Pane marks = new Pane();
    private RobotSetup setup;
    private FieldView lens;
    /** A picture the program made itself, from OpenCV or the laptop's camera. */
    private final javafx.scene.image.ImageView made = new javafx.scene.image.ImageView();
    private CameraView shown;
    private double since = BETWEEN, wide;

    CameraPanel(Settings settings, RobotSetup setup) {
        this.settings = settings;
        name.setWrapText(false);
        name.setMinWidth(0);
        hide.setAccessibleText("Hide the camera's picture");
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("camera-top");
        getStyleClass().add("camera-panel");
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        marks.setMouseTransparent(true);
        getChildren().addAll(top, off, picture);
        setSetup(setup);
    }

    void setSetup(RobotSetup next) {
        setup = next;
        lens = null; // made when there is something to show
        shown = null;
        picture.getChildren().clear();
        name.setText(setup.sensors().stream().map(RobotSetup.Sensor::device).filter(d -> d.type() == RobotSetup.Type.CAMERA).map(setup::name).findFirst().orElse(""));
        draw();
    }

    private void setShown(boolean on) { settings.setShowsCamera(on); draw(); }

    private void draw() {
        boolean on = settings.showsCamera();
        Ui.show(this, setup.hasCamera());
        if (on) getChildren().setAll(top, off, picture); else getChildren().setAll(open);
        getStyleClass().remove("folded");
        if (!on) getStyleClass().add("folded");
        Ui.show(off, shown == null);
        Ui.show(picture, shown != null);
    }

    /** Call every frame, with what the camera shows or null, and how wide the field is on screen. */
    void show(CameraView next, double milliseconds, double fieldWidth) {
        since += milliseconds;
        if (!setup.hasCamera() || !settings.showsCamera()) return;
        double fits = Math.round(Math.max(SMALLEST, Math.min(LARGEST, fieldWidth * 0.3)));
        if (fits != wide) resizeTo(fits);
        if (next == shown || next != null && shown != null && since < BETWEEN) return;
        boolean change = next == null || shown == null;
        since = 0;
        shown = next;
        if (change) draw();
        if (next == null) return;
        if (next.frame() != null) {
            var frame = next.frame();
            var image = new javafx.scene.image.WritableImage(frame.width(), frame.height());
            image.getPixelWriter().setPixels(0, 0, frame.width(), frame.height(), javafx.scene.image.PixelFormat.getByteRgbInstance(), frame.pixels(), 0, 3 * frame.width());
            made.setImage(image);
            made.setFitWidth(wide);
            made.setFitHeight(wide * RobotBridge.CAMERA_HEIGHT / RobotBridge.CAMERA_WIDTH);
            if (!picture.getChildren().contains(made)) picture.getChildren().setAll(made, marks);
            if (!name.getText().equals(next.name())) name.setText(next.name());
            drawMarks(next);
            return;
        }
        if (lens == null) lens = FieldView.fromRobot(setup);
        if (!picture.getChildren().contains(lens)) picture.getChildren().setAll(lens, marks);
        if (!name.getText().equals(next.name())) name.setText(next.name());
        lens.show(next);
        drawMarks(next);
    }

    private void resizeTo(double width) {
        wide = width;
        double high = width * RobotBridge.CAMERA_HEIGHT / RobotBridge.CAMERA_WIDTH;
        picture.setMinSize(width, high);
        picture.setMaxSize(width, high);
        off.setPrefWidth(width);
        top.setMaxWidth(width);
        marks.setClip(new Rectangle(width, high));
        if (shown != null) drawMarks(shown);
    }

    private void drawMarks(CameraView view) {
        marks.getChildren().clear();
        double scale = wide / RobotBridge.CAMERA_WIDTH;
        List<BoundingBox> taken = new ArrayList<>();
        List<Label> labels = new ArrayList<>(); // on top of all lines
        for (CameraView.Mark mark : view.marks()) {
            Polygon line = new Polygon();
            double left = Double.MAX_VALUE, top = Double.MAX_VALUE, bottom = 0;
            for (int i = 0; i < mark.corners().length; i += 2) {
                line.getPoints().addAll(mark.corners()[i] * scale, mark.corners()[i + 1] * scale);
                left = Math.min(left, mark.corners()[i] * scale);
                top = Math.min(top, mark.corners()[i + 1] * scale);
                bottom = Math.max(bottom, mark.corners()[i + 1] * scale);
            }
            line.setFill(null);
            line.setStroke(Color.rgb(mark.color() >> 16, mark.color() >> 8 & 0xFF, mark.color() & 0xFF));
            line.getStyleClass().add("mark");
            marks.getChildren().add(line);
            if (mark.label().isEmpty()) continue;
            // Above it, or below it if another label is there. With no room at all, it goes without.
            double width = 8 + LETTER * mark.label().length(), x = Math.max(0, Math.min(left, wide - width));
            for (double y : new double[] {Math.max(0, top - LABEL), bottom + 2}) {
                if (y + LABEL > marks.getClip().getLayoutBounds().getHeight() || taken.stream().anyMatch(t -> t.intersects(x, y, width, LABEL))) continue;
                taken.add(new BoundingBox(x, y, width, LABEL));
                Label label = new Label(mark.label());
                label.getStyleClass().add("mark-label");
                label.relocate(x, y);
                labels.add(label);
                break;
            }
        }
        marks.getChildren().addAll(labels);
    }

    CameraView shown() { return shown; }
}
