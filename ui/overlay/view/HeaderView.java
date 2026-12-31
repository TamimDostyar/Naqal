package overlay.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.image.ImageView;
import overlay.model.OverlayModel;

public final class HeaderView extends HBox {
    private final HBox grip = new HBox(10);
    private final Button clear = new IconButton("Clear", "M1 6 L6 11 L1 16 M6 11 H12 A5 5 0 0 0 12 1 H8");
    private final Button minimize = new IconButton("Minimize", "M0 6 H12");
    private final Button close = new IconButton("Close Naqal", "M1 1 L12 12 M12 1 L1 12");
    private final ToggleButton dock = new SwitchButton("Show in Dock");

    HeaderView(OverlayModel model, boolean mac) {
        super(4);
        setAlignment(Pos.CENTER_LEFT);
        ImageView logo = new ImageView(OverlayView.APP_ICON);
        logo.setFitHeight(30);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        logo.setAccessibleText("Wizard icon by Magnific on Flaticon");
        Label title = new Label("Naqal", logo);
        title.setId("title");
        Label badge = new Label(model.modelName());
        badge.setId("model");
        badge.setMaxWidth(160);
        grip.getChildren().addAll(title, badge);
        grip.setAlignment(Pos.CENTER_LEFT);
        grip.setId("grip");
        HBox.setHgrow(grip, Priority.ALWAYS);
        getChildren().add(grip);
        if (mac) {
            dock.setId("detectable");
            dock.setAccessibleHelp("Show Naqal in the Dock and app switcher. Screen sharing is unaffected.");
            dock.selectedProperty().bindBidirectional(model.showDockProperty());
            getChildren().add(dock);
        }
        getChildren().addAll(clear, minimize, close);
        model.showDockProperty().addListener(observable -> updateMinimize(model));
        model.collapsedProperty().addListener(observable -> updateMinimize(model));
        updateMinimize(model);
    }

    private void updateMinimize(OverlayModel model) {
        boolean collapsed = model.collapsedProperty().get();
        String action = collapsed ? "Expand" : "Collapse";
        minimize.setAccessibleText(model.showDockProperty().get() ? "Minimize" : action);
        minimize.getGraphic().setRotate(collapsed ? 90 : 0);
    }

    public HBox grip() { return grip; }
    public Button clearButton() { return clear; }
    public Button minimizeButton() { return minimize; }
    public Button closeButton() { return close; }
    public ToggleButton dockToggle() { return dock; }
}
