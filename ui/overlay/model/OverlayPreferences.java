package overlay.model;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Keep the original preference location across frontend package changes. */
public final class OverlayPreferences {
    public static final OverlayPreferences USER = new OverlayPreferences(Preferences.userRoot().node("/overlay"));
    private static final String SETUP_COMPLETE = "naqalSetupComplete";
    private static final boolean INSTALLED = System.getProperty("jpackage.app-path") != null;
    private static final String DOCK_KEY = INSTALLED ? "installedShowDock" : "showDock";
    private final Preferences store;

    public OverlayPreferences(Preferences store) {
        this.store = store;
    }

    public boolean setupComplete() {
        return store.getBoolean(SETUP_COMPLETE, false);
    }

    public void completeSetup() throws BackingStoreException {
        store.putBoolean(SETUP_COMPLETE, true);
        try {
            store.flush();
        } catch (BackingStoreException | SecurityException error) {
            store.remove(SETUP_COMPLETE);
            throw error;
        }
    }

    public boolean darkMode() {
        return store.getBoolean("darkMode", false);
    }

    public void saveDarkMode(boolean enabled) {
        store.putBoolean("darkMode", enabled);
    }

    public boolean showDock() {
        return store.getBoolean(DOCK_KEY, INSTALLED);
    }

    public void saveDock(boolean visible) {
        store.putBoolean(DOCK_KEY, visible);
    }
}
