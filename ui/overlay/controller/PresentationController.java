package overlay.controller;

import java.util.List;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.stage.Window;
import overlay.model.OverlayModel;
import overlay.model.OverlayModel.Presentation;
import overlay.model.OverlayPreferences;
import overlay.platform.MacBridge;
import overlay.platform.MacBridge.Display;
import overlay.view.OverlayView;

/** Manual presentation controls. The recorder owns the choice of shared surface. */
public final class PresentationController implements AutoCloseable {
    private static final String SHORTCUT_ERROR =
            "Hide unavailable. Check the macOS bridge or choose another shortcut in Settings.";
    private final Stage stage;
    private final OverlayPreferences prefs;
    private final OverlayModel model;
    private final OverlayView view;
    private final Runnable stop;
    private final MacBridge.Event events;
    private Display pinned;
    private boolean registered;
    private boolean closed;

    PresentationController(Stage stage, OverlayModel model, OverlayView view, OverlayPreferences prefs, Runnable stop) {
        this.prefs = prefs;
        this.stage = stage;
        this.model = model;
        this.view = view;
        this.stop = stop;
        events = reason -> Platform.runLater(() -> {
            if (closed) return;
            if (reason == 0) toggle();
            else if (reason == 2 && pinned != null) hide();
            else changed();
        });
        var settings = view.settings;
        settings.move.setOnAction(e -> {
            if (pinned != null) {
                pinned = null;
                model.presentation.set(Presentation.NORMAL);
                settings.move.setText("Use display");
                model.notice.set("");
            } else pin(settings.displays.getValue());
        });
        settings.displays.setOnShowing(e -> refresh());
        settings.shortcut.disableProperty().bind(model.presentation.isNotEqualTo(Presentation.NORMAL));
        settings.shortcut.setValue(prefs.shortcut());
        settings.shortcut.setOnAction(e -> register());
        register();
        refresh();
    }

    private void register() {
        String letter = view.settings.shortcut.getValue();
        int key = switch (letter) { case "J" -> 38; case "K" -> 40; default -> 4; };
        var shortcuts = MacBridge.shortcut(key, events);
        registered = shortcuts.backslash() || shortcuts.alternate();
        view.settings.shortcutLabel.setText(shortcutLabel(shortcuts));
        view.settings.move.setDisable(!registered);
        if (shortcuts.alternate()) prefs.saveShortcut(letter);
        if (registered) {
            if (SHORTCUT_ERROR.equals(model.notice.get())) model.notice.set("");
        } else model.notice.set(SHORTCUT_ERROR);
    }

    static String shortcutLabel(MacBridge.Shortcuts shortcuts) {
        if (!shortcuts.backslash()) return shortcuts.alternate()
                ? "⌘\\ unavailable. Hide or restore with ⌘⇧⌥" : "Shortcuts unavailable. Try ⌘⇧⌥";
        return shortcuts.alternate() ? "Hide or restore   ⌘\\   or   ⌘⇧⌥" : "Hide or restore   ⌘\\   ·   Unavailable   ⌘⇧⌥";
    }

    static boolean safe(Display target, List<Display> displays) {
        return target != null && target.active() && !target.primary() && displays.contains(target)
                && displays.stream().noneMatch(Display::mirror)
                && displays.stream().anyMatch(d -> d.primary() && d.active());
    }
    private void refresh() {
        var displays = MacBridge.displays();
        view.settings.displays.getItems().setAll(displays.stream().filter(d -> safe(d, displays)).toList());
    }
    private void pin(Display display) {
        if (!registered || !safe(display, MacBridge.displays()) || display.width() < stage.getWidth()
                || display.height() < stage.getHeight()) {
            model.notice.set("Select an extended, unshared monitor large enough for Naqal.");
            return;
        }
        pinned = display;
        model.presentation.set(Presentation.SECONDARY);
        stage.setX(display.x() + (display.width() - stage.getWidth()) / 2);
        stage.setY(display.y() + (display.height() - stage.getHeight()) / 2);
        view.settings.move.setText("Unpin");
        model.notice.set("Separate display active. Share only the other display.");
    }
    void changed() {
        if (pinned != null && !safe(pinned, MacBridge.displays())) hide();
        refresh();
    }
    Display pinned() { return pinned; }
    void toggle() {
        if (!registered) return;
        if (!model.hidden()) { hide(); return; }
        model.presentation.set(Presentation.NORMAL);
        model.notice.set("");
        stage.setIconified(false);
        stage.show();
        stage.toFront();
        stage.requestFocus();
    }
    void hide() {
        if (model.hidden() || !registered) return;
        model.presentation.set(Presentation.HIDDEN);
        pinned = null;
        view.settings.move.setText("Use display");
        stop.run();
        for (Window window : List.copyOf(Window.getWindows())) window.hide();
    }
    @Override public void close() {
        closed = true;
        if (MacBridge.available()) MacBridge.shortcut(0, null);
    }
}
