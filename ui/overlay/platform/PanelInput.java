package overlay.platform;

import com.sun.glass.ui.Window;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.css.PseudoClass;
import javafx.util.Duration;
import javafx.event.ActionEvent;
import javafx.scene.Parent;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.stage.Popup;

/** Let the nonactivating macOS panel accept keys only during explicit text editing. */
public final class PanelInput {
    private Window window;
    private boolean editing;

    /**
     * Enables explicit keyboard editing for a nonactivating macOS popup.
     *
     * @param popup overlay popup
     * @param overlay popup content
     * @param field text field that should receive keyboard input
     */
    public PanelInput(Popup popup, Parent overlay, TextField field) {
        var textPointer = PseudoClass.getPseudoClass("text-pointer");
        // AppKit may reset the system cursor before JavaFX delivers mouse-enter.
        // Keep the last outside shape and leave it unchanged throughout the hover.
        var cursor = new Timeline(new KeyFrame(Duration.millis(60), event -> {
            if (!overlay.isHover()) overlay.pseudoClassStateChanged(textPointer, MacWindows.hasTextCursor());
        }));
        cursor.setCycleCount(Timeline.INDEFINITE);
        popup.showingProperty().addListener((property, old, showing) -> {
            if (showing) cursor.play();
            else cursor.stop();
            if (!showing) {
                release();
                window = null;
            }
        });
        overlay.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (!field.isVisible() || field.getScene() == null || !field.contains(field.sceneToLocal(event.getSceneX(), event.getSceneY()))) {
                release();
                return;
            }
            if (editing || !findPanel()) return;
            window.setFocusable(true);
            if (window.requestFocus()) {
                editing = true;
                field.requestFocus();
            } else window.setFocusable(false);
        });
        field.addEventHandler(ActionEvent.ACTION, event -> release());
        field.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                release();
                event.consume();
            }
        });
        popup.focusedProperty().addListener((property, old, focused) -> {
            if (!focused) release();
        });
    }

    // JavaFX Popup has no public focusable property. Use the underlying Glass
    // panel, leaving the regular Stage and the foreground app alone.
    private boolean findPanel() {
        if (window == null) {
            window = Window.getWindowsClone().stream()
                    .filter(w -> w.isPopup() && w.getOwner() != null
                            && "Naqal".equals(w.getOwner().getTitle()))
                    .findFirst().orElse(null);
        }
        return window != null && window.getRawHandle() != 0;
    }

    private void release() {
        if (!editing) return;
        editing = false;
        if (window == null || window.getRawHandle() == 0) return;
        window.setFocusable(false);
        if (window.isFocused()) MacWindows.endEditing(window.getRawHandle());
    }
}
