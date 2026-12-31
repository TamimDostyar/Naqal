package overlay;

import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import naqalBuddy.configuration.Config;
import naqalBuddy.services.api.BaseReq;

public final class NaqalApplication extends Application {
    @Override
    public void start(Stage stage) {
        var panel = new Popup();
        var overlay = new Overlay(stage, panel, String.valueOf(new Config().getModelName()), question -> {
            var response = new BaseReq().getResponseFromLLM(question);
            return response.get("success") instanceof String answer ? answer : null;
        }, new ScreenAnswer());
        showOverlay(stage, panel, overlay);
    }

    static void showOverlay(Stage stage, Popup panel, Overlay overlay) {
        // The owner routes keyboard events to the popup only when Naqal has focus.
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle("Naqal");
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        var owner = new Scene(new Group(), 1, 1, Color.TRANSPARENT);
        owner.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE),
                overlay::minimize);
        stage.setScene(owner);

        // OpenJFX implements Popup as a nonactivating NSPanel on macOS.
        panel.setAutoHide(false);
        panel.setHideOnEscape(false);
        panel.setAnchorLocation(Popup.AnchorLocation.WINDOW_TOP_LEFT);
        overlay.getStylesheets().add(NaqalApplication.class.getResource("overlay.css").toExternalForm());
        panel.getContent().add(overlay);
        var bounds = Screen.getPrimary().getVisualBounds();
        stage.show();
        panel.show(stage, bounds.getMinX() + (bounds.getWidth() - overlay.getPrefWidth()) / 2,
                bounds.getMinY() + 60);
        stage.iconifiedProperty().addListener((property, wasMinimized, minimized) -> {
            if (minimized) panel.hide();
            else panel.show(stage, panel.getAnchorX(), panel.getAnchorY());
        });
    }
}
