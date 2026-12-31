package overlay.view;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import overlay.model.OverlayModel;
import overlay.platform.MacBridge;

public final class SettingsView extends VBox {
    public final Slider opacity = new Slider(25, 96, 68);
    public final Button check = new Button("Check setup");
    public final Button move = new Button("Use display");
    public final ComboBox<MacBridge.Display> displays = new ComboBox<>();
    public final ComboBox<String> shortcut = new ComboBox<>();
    public final Label shortcutLabel = new Label();
    public final Label diagnostics = new Label();
    public final CheckBox privateCopy = new CheckBox("Copy on this Mac only");
    public final VBox details = new VBox(8);

    SettingsView(OverlayModel model, boolean mac) {
        super(8);
        opacity.setAccessibleText("Background opacity");
        opacity.setPrefWidth(100);
        Label level = new Label();
        level.textProperty().bind(opacity.valueProperty().asString("%.0f%%"));
        level.setMinWidth(34);
        Label health = new Label();
        health.textProperty().bind(model.health);
        health.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(health, Priority.ALWAYS);
        Button toggle = new Button("Settings");
        toggle.setOnAction(e -> details.setVisible(!details.isVisible()));
        var footer = new HBox(7, health, new Label("Opacity"), opacity, level, toggle);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setId("footer");
        getChildren().addAll(footer, details);
        details.setVisible(false);
        details.managedProperty().bind(details.visibleProperty());
        var memory = new CheckBox("Remember recent typed questions until cleared");
        memory.selectedProperty().bindBidirectional(model.history);
        diagnostics.setWrapText(true);
        diagnostics.setMinWidth(0);
        details.getChildren().addAll(memory, check, diagnostics);
        if (mac) {
            shortcut.getItems().addAll("H", "J", "K");
            shortcut.setAccessibleText("Alternate hide and restore shortcut letter");
            privateCopy.setSelected(MacBridge.available());
            privateCopy.setDisable(!MacBridge.available());
            displays.setPromptText("Separate display");
            displays.setAccessibleText("Unshared secondary display");
            var monitors = new HBox(6, displays, move);
            monitors.visibleProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(displays.getItems()));
            monitors.managedProperty().bind(monitors.visibleProperty());
            details.getChildren().addAll(privateCopy,
                    new HBox(6, shortcutLabel, shortcut), monitors);
        }
    }
}
