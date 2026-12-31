package overlay;

import java.util.prefs.Preferences;
import javafx.application.Application;

/** Set the Dock policy before JavaFX initializes AppKit. */
public final class Launcher {
    static boolean showDock() {
        return Preferences.userNodeForPackage(Launcher.class).getBoolean("showDock", false);
    }

    static void saveDock(boolean visible) {
        Preferences.userNodeForPackage(Launcher.class).putBoolean("showDock", visible);
    }

    public static void main(String[] args) {
        if (ScreenAnswer.MAC && !showDock()) {
            System.setProperty("glass.taskbarApplication", "false");
        }
        Application.launch(NaqalApplication.class, args);
    }
}
