package overlay.controller;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import javafx.application.Platform;
import javafx.scene.control.Button;
import org.junit.Test;
import overlay.model.OverlayModel;
import overlay.model.OverlayPreferences;
import overlay.service.RequirementsService;
import overlay.view.OverlayView;

import static org.junit.Assert.*;

/** Run with mvn -Dtest=OnboardingIT test on a desktop with JavaFX available. */
public class OnboardingIT {
    @Test
    public void onlyAPassedCheckSkipsTheNextLaunch() throws Exception {
        var node = Preferences.userRoot().node("/naqal-test-" + UUID.randomUUID());
        var preferences = new OverlayPreferences(node);
        var retry = new CountDownLatch(1);
        var passed = new CountDownLatch(1);
        Platform.startup(() -> {});
        try {
            var checks = new RequirementsService() {
                int attempts;

                @Override
                public void check() throws IOException {
                    if (++attempts == 1) throw new IOException("Router unavailable");
                }
            };
            var view = new FutureTask<>(() -> new OverlayView(new OverlayModel("test", false), true));
            Platform.runLater(view);
            var overlay = view.get(5, TimeUnit.SECONDS);
            onFxThread(() -> { new javafx.scene.Scene(overlay); overlay.applyCss(); });
            var controller = new OnboardingController(overlay, checks, preferences);
            var immediateSuccess = new RequirementsService() {
                @Override public void check() {}
            };

            onFxThread(() -> {
                controller.showIfNeeded(true);
                ((Button) overlay.lookup("#skip-setup")).fire();
                assertFalse(preferences.setupComplete());
                assertNotNull(overlay.lookup("#capture"));

                var cancelled = new OnboardingController(overlay, immediateSuccess, preferences);
                cancelled.showIfNeeded(true);
                ((Button) overlay.lookup("#test-system")).fire();
                ((Button) overlay.lookup("#skip-setup")).fire();
                assertFalse(preferences.setupComplete());

                controller.showIfNeeded(true);
                Button test = (Button) overlay.lookup("#test-system");
                test.textProperty().addListener((property, old, label) -> {
                    if (label.equals("Test again")) retry.countDown();
                    if (label.equals("Open Naqal")) passed.countDown();
                });
                test.fire();
                assertTrue(test.isDisabled());
            });
            assertTrue(retry.await(5, TimeUnit.SECONDS));
            assertFalse(preferences.setupComplete());
            onFxThread(() -> ((Button) overlay.lookup("#test-system")).fire());
            assertTrue(passed.await(5, TimeUnit.SECONDS));

            onFxThread(() -> {
                ((Button) overlay.lookup("#test-system")).fire();
                assertNotNull(overlay.lookup("#capture"));
                var next = new OverlayView(new OverlayModel("test", false), true);
                new javafx.scene.Scene(next);
                next.applyCss();
                new OnboardingController(next, checks, new OverlayPreferences(node)).showIfNeeded(true);
                assertNull(next.lookup("#onboarding"));
                assertNotNull(next.lookup("#capture"));
            });
        } finally {
            Platform.exit();
            node.removeNode();
            Preferences.userRoot().flush();
        }
    }

    private static void onFxThread(Runnable action) throws Exception {
        var task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(5, TimeUnit.SECONDS);
    }
}
