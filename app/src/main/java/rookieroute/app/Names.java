package rookieroute.app;

import java.util.HashMap;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import rookieroute.sim.RobotSetup;
import rookieroute.sim.RobotSetup.Device;

/** Renaming motors and servos, and offering to change the code to match. The hardware list and the configuration both use it. */
final class Names {
    interface Window {
        boolean codeUses(String hardwareName);
        void changeInCode(String hardwareName, String next);
        void renamed(RobotSetup setup);
    }

    private final Driver driver;
    private final Window window;
    /** Names the code may still use, by device. */
    private final Map<String, String> before = new HashMap<>();

    Names(Driver driver, Window window) { this.driver = driver; this.window = window; }

    /** Another project is open. */
    void forget() { before.clear(); }

    String of(Device device) { return driver.setup().name(device); }
    String problemWith(Device device, String name) { return driver.isBusy() ? "Press STOP first." : driver.setup().problemWith(device, name.strip()); }

    /** True if the device has a new name now. */
    boolean rename(Device device, String name) {
        String next = name.strip(), old = of(device);
        if (next.equals(old) || problemWith(device, next) != null) return false;
        before.putIfAbsent(device.id(), old);
        window.renamed(driver.setup().rename(device, next));
        return true;
    }

    /** The robot has another sensor, or one less, or one in another place. */
    void change(RobotSetup next) { if (!driver.isBusy()) window.renamed(next); }

    /** If the code still asks for the old name, a line that offers to change it. Otherwise null. */
    Node offer(Device device) {
        String old = before.get(device.id()), name = of(device);
        if (old == null || old.equals(name) || driver.setup().find(old) != null || !window.codeUses(old)) return null;
        VBox offer = new VBox(2, Ui.label("Your code still says \"" + old + "\".", "soft", "small"));
        offer.getChildren().add(Ui.button("Change the code", () -> { before.remove(device.id()); window.changeInCode(old, of(device)); }, "link", "small"));
        offer.getStyleClass().add("offer");
        return offer;
    }
}
