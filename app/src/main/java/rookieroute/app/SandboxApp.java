package rookieroute.app;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.function.Consumer;
import javafx.application.Application;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public final class SandboxApp extends Application {
    /** For the screenshot tool. */
    static Consumer<SandboxWindow> afterStart = window -> {};
    private SandboxWindow window;

    @Override
    public void start(Stage stage) throws Exception {
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            new Alert(Alert.AlertType.ERROR, "This computer's graphics can't draw the 3D field. A flat view from above is planned.").showAndWait();
            Platform.exit();
            return;
        }
        for (String name : new String[] {"next-400", "next-600", "next-700", "mono-400", "mono-700", "doto-900"}) {
            try (InputStream font = getClass().getResourceAsStream("fonts/" + name + ".ttf")) { Font.loadFont(font, 16); }
        }
        for (int size : new int[] {16, 32, 48, 256}) stage.getIcons().add(new Image(getClass().getResourceAsStream("icon-" + size + ".png")));
        boolean speedTest = getParameters().getRaw().contains("--speed-test");
        String folder = getParameters().getNamed().get("projects"); // for trying things without touching the real projects
        window = new SandboxWindow(speedTest ? null : folder == null ? new Projects(Projects.defaultHome(), new Settings(Settings.defaultFile())) : new Projects(Path.of(folder), new Settings(Path.of(folder, "settings.properties"))));
        window.show(stage);
        if (speedTest) new SpeedTest(window, stage, getParameters().getNamed().get("report")).start();
        afterStart.accept(window);
    }

    @Override
    public void stop() {
        if (window != null) window.close();
    }
}
