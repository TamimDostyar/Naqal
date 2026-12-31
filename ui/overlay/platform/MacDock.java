package overlay.platform;

import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

/** AppKit activation policy for the current application. Call on the JavaFX thread. */
public final class MacDock {
    private final PauseTransition verify = new PauseTransition(Duration.millis(300));

    /**
     * Applies the requested Dock visibility and retries briefly until AppKit converges.
     *
     * @param requested desired Dock visibility
     * @param complete callback receiving the observed final visibility
     */
    public void apply(boolean requested, Consumer<Boolean> complete) {
        verify.stop();
        if (!requested) MacBridge.requestExclusion(true);
        reconcile(requested, 4, complete);
    }

    private void reconcile(boolean requested, int remaining, Consumer<Boolean> complete) {
        boolean current = MacWindows.dockVisible();
        if (remaining == 0) {
            complete.accept(current);
            return;
        }
        if (current != requested) {
            MacWindows.showDock(requested);
            // Changing the activation policy can reset AppKit window properties.
            if (!requested) MacBridge.requestExclusion(true);
        }
        verify.setOnFinished(event -> reconcile(requested, remaining - 1, complete));
        verify.playFromStart();
    }

    public void close() {
        verify.stop();
        MacBridge.requestExclusion(false);
    }
}
