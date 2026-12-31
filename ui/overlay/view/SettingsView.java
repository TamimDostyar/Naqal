package overlay.view;

import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import overlay.model.OverlayModel;

/** Opacity, privacy, and macOS capture controls. */
final class SettingsView extends VBox {
    private final Slider opacity = new Slider(25, 96, 68);

    SettingsView(OverlayModel model, boolean mac) {
        super(12);
        Label hint = new Label(mac ? "Active app’s display" : "Captures this display");
        hint.setId("hint");
        opacity.setAccessibleText("Background opacity");
        opacity.setPrefWidth(108);
        Label level = new Label();
        level.textProperty().bind(opacity.valueProperty().asString("%.0f%%"));
        level.setMinWidth(33);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(8, hint, spacer, new Label("Opacity"), opacity, level);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setId("footer");
        getChildren().add(footer);
        if (mac) getChildren().add(privacyRow(model));
    }

    private HBox privacyRow(OverlayModel model) {
        var limit = new SwitchButton("Limit capture");
        limit.selectedProperty().bindBidirectional(model.limitCaptureProperty());
        Label notice = new Label();
        notice.textProperty().bind(model.captureNoticeProperty());
        notice.setWrapText(true);
        notice.setMinWidth(0);
        HBox row = new HBox(8, limit, notice);
        row.setId("privacy");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    ReadOnlyDoubleProperty opacityPercent() { return opacity.valueProperty(); }
}
