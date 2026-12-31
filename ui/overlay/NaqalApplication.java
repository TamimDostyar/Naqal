package overlay;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.stage.Stage;
import naqalBuddy.configuration.Config;
import overlay.controller.*;
import overlay.model.*;
import overlay.platform.ScreenCapture;
import overlay.service.*;
import overlay.view.OverlayView;

public final class NaqalApplication extends Application {
    private OverlayController requests;
    private OnboardingController onboarding;
    private WindowController window;
    private Task<String> check;

    @Override public void start(Stage stage) {
        boolean mac = ScreenCapture.IS_MAC;
        var preferences = OverlayPreferences.USER;
        var model = new OverlayModel(Config.current().getModelName(), !mac || preferences.showDock());
        model.darkModeProperty().set(preferences.darkMode());
        model.darkModeProperty().addListener((property, old, dark) -> preferences.saveDarkMode(dark));
        var view = new OverlayView(model, mac);
        var requirements = new RequirementsService();
        requests = new OverlayController(model, view, stage, new AnswerService(), new ScreenCapture());
        onboarding = new OnboardingController(view, requirements, preferences);
        onboarding.showIfNeeded(mac);
        view.settings.check.setOnAction(e -> {
            if (model.hidden()) return;
            view.settings.check.setDisable(true);
            model.health.set("Checking…");
            check = new Task<>() {
                @Override protected String call() throws Exception { return requirements.inspect(); }
            };
            var task = check;
            task.setOnSucceeded(event -> {
                if (!model.hidden()) {
                    model.health.set("Local · connected");
                    view.settings.diagnostics.setText(task.getValue());
                }
                view.settings.check.setDisable(false);
            });
            task.setOnFailed(event -> {
                if (!model.hidden()) {
                    model.health.set("Check setup");
                    view.settings.diagnostics.setText(task.getException() instanceof java.io.IOException
                            ? task.getException().getMessage() : "Local setup unavailable.");
                }
                view.settings.check.setDisable(false);
            });
            task.setOnCancelled(event -> view.settings.check.setDisable(false));
            Thread worker = new Thread(task, "naqal-check");
            worker.setDaemon(true);
            worker.start();
        });
        model.presentation.addListener(o -> { if (model.hidden() && check != null) check.cancel(); });
        Platform.setImplicitExit(false);
        window = new WindowController(stage, model, view, requests, onboarding);
        window.show();
    }

    @Override public void stop() {
        if (check != null) check.cancel();
        if (onboarding != null) onboarding.cancel();
        if (requests != null) requests.close();
        if (window != null) window.close();
    }
}
