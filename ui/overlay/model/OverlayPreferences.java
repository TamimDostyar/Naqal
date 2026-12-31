package overlay.model;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Keep the original preference location across frontend package changes. */
public final class OverlayPreferences {
    /** Shared preferences instance for the application. */
    public static final OverlayPreferences USER = new OverlayPreferences(Preferences.userRoot().node("/overlay"));
    private static final String SETUP_COMPLETE = "naqalSetupComplete";
    private static final boolean INSTALLED = System.getProperty("jpackage.app-path") != null;
    private static final String DOCK_KEY = INSTALLED ? "installedShowDock" : "showDock";
    private final Preferences store;

    /**
     * Creates a preferences wrapper around a Java preferences node.
     *
     * @param store preferences node used for persistence
     */
    public OverlayPreferences(Preferences store) {
        this.store = store;
    }

    /** @return whether onboarding checks have completed successfully */
    public boolean setupComplete() {
        return store.getBoolean(SETUP_COMPLETE, false);
    }

    /** Records successful onboarding completion.
     * @throws BackingStoreException if the preference cannot be flushed
     */
    public void completeSetup() throws BackingStoreException {
        store.putBoolean(SETUP_COMPLETE, true);
        try {
            store.flush();
        } catch (BackingStoreException | SecurityException error) {
            store.remove(SETUP_COMPLETE);
            throw error;
        }
    }

    /** @return whether dark mode is enabled */
    public boolean darkMode() {
        return store.getBoolean("darkMode", false);
    }

    /** Saves the dark-mode setting.
     * @param enabled desired state
     */
    public void saveDarkMode(boolean enabled) {
        store.putBoolean("darkMode", enabled);
    }

    /** @return whether the application should be shown in the macOS Dock */
    public boolean showDock() {
        return store.getBoolean(DOCK_KEY, INSTALLED);
    }

    /** Saves the macOS Dock visibility setting.
     * @param visible desired state
     */
    public void saveDock(boolean visible) {
        store.putBoolean(DOCK_KEY, visible);
    }

    public double number(String key, double fallback) {
        double value = store.getDouble(key, fallback);
        return Double.isFinite(value) ? value : fallback;
    }
    public String shortcut() { return store.get("hideKey", "H"); }
    public void saveShortcut(String value) { store.put("hideKey", value); }
    public void saveWindow(double x, double y, double width, double opacity, boolean expanded) {
        store.putDouble("x", x);
        store.putDouble("y", y);
        store.putDouble("width", width);
        store.putDouble("opacity", opacity);
        store.putDouble("expanded", expanded ? 1 : 0);
    }
}
