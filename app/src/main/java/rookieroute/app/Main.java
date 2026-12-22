package rookieroute.app;

import javafx.application.Application;

/** Starts the app. A class of its own, because Java won't start a JavaFX class directly from a plain class path. */
public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length > 1 && args[0].equals("--self-check")) SelfCheck.run(args[1]);
        else Application.launch(SandboxApp.class, args);
    }
}
