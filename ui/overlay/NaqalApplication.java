package overlay;

import javafx.application.Application;
import javafx.stage.Popup;
import javafx.stage.Stage;
import naqalBuddy.configuration.Config;
import overlay.controller.OnboardingController;
import overlay.controller.OverlayController;
import overlay.controller.WindowController;
import overlay.model.OverlayModel;
import overlay.model.OverlayPreferences;
import overlay.platform.ScreenCapture;
import overlay.service.AnswerService;
import overlay.service.RequirementsService;
import overlay.view.OverlayView;

/** Creates the MVC components once for the lifetime of the overlay. */
public final class NaqalApplication extends Application {
    @Override
    public void start(Stage stage) {
        boolean mac = ScreenCapture.IS_MAC;
        var preferences = OverlayPreferences.USER;
        boolean showDock = !mac || preferences.showDock();
        var model = new OverlayModel(String.valueOf(new Config().getModelName()), showDock);
        model.darkModeProperty().set(preferences.darkMode());
        model.darkModeProperty().addListener((property, old, dark) -> preferences.saveDarkMode(dark));
        var view = new OverlayView(model, mac);
        var panel = new Popup();
        var requests = new OverlayController(model, view, panel, new AnswerService(), new ScreenCapture());
        var onboarding = new OnboardingController(view, new RequirementsService(), preferences);
        onboarding.showIfNeeded(mac);
        stage.setOnHidden(event -> {
            onboarding.cancel();
            requests.cancel();
        });
        new WindowController(stage, panel, model, view).show();
    }
}
