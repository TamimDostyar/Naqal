package overlay;

import javafx.application.Application;
import overlay.model.OverlayPreferences;
import overlay.platform.ScreenCapture;

/** Set the Dock policy before JavaFX initializes AppKit. */
public final class Launcher {
    public static void main(String[] args) {
        if (ScreenCapture.IS_MAC && !OverlayPreferences.USER.showDock()) {
            System.setProperty("glass.taskbarApplication", "false");
        }
        Application.launch(NaqalApplication.class, args);
    }
}
