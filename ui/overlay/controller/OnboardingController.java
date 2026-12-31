package overlay.controller;

import java.io.IOException;
import java.util.prefs.BackingStoreException;
import javafx.concurrent.Task;
import overlay.model.OverlayPreferences;
import overlay.service.RequirementsService;
import overlay.view.OnboardingView;
import overlay.view.OverlayView;

/** A skipped, cancelled or unsuccessful check must never mark setup complete. */
public final class OnboardingController {
    private final OverlayView overlay;
    private final OverlayPreferences preferences;
    private OnboardingView card;
    private final RequirementsService requirements;
    private Task<Void> active;

    /**
     * Creates onboarding behavior for the overlay.
     *
     * @param overlay overlay view
     * @param requirements system requirement checker
     * @param preferences persisted setup state
     */
    public OnboardingController(OverlayView overlay, RequirementsService requirements, OverlayPreferences preferences) {
        this.overlay = overlay;
        this.requirements = requirements;
        this.preferences = preferences;
    }

    /**
     * Shows onboarding unless setup was previously completed.
     *
     * @param mac whether macOS-specific checks should be offered
     */
    public void showIfNeeded(boolean mac) {
        if (preferences.setupComplete()) return;
        card = new OnboardingView(mac);
        card.testButton().setOnAction(event -> test());
        card.skipButton().setOnAction(event -> {
            if (active != null) {
                cancel();
            } else {
                overlay.showWorkspace();
            }
        });
        overlay.showOnboarding(card);
    }

    private void test() {
        if (active != null) return;
        card.checking();
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws IOException {
                requirements.check();
                return null;
            }
        };
        active = task;
        task.setOnSucceeded(event -> {
            if (active != task) return;
            active = null;
            try {
                preferences.completeSetup();
                card.passed();
                card.testButton().setOnAction(click -> overlay.showWorkspace());
            } catch (BackingStoreException | SecurityException error) {
                card.failed("Checks passed, but Naqal couldn’t save your preference. Try again or choose Not now.");
            }
        });
        task.setOnFailed(event -> {
            if (active != task) return;
            active = null;
            Throwable error = task.getException();
            card.failed(error instanceof IOException && error.getMessage() != null
                    ? error.getMessage() : "Couldn’t check your setup. Verify the settings and local router.");
        });
        Thread worker = new Thread(task, "naqal-setup");
        worker.setDaemon(true);
        worker.start();
    }

    /** Cancels an active setup check. */
    public boolean checking() { return active != null; }

    public void cancel() {
        if (active != null) {
            active.cancel();
            card.failed("Check cancelled. Try again or continue.");
            active = null;
        }
    }
}
