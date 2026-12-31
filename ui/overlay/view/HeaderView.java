package overlay.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.image.ImageView;
import overlay.model.OverlayModel;

/** Header controls for dragging, theme, clearing, minimizing, closing, and Dock visibility. */
public final class HeaderView extends HBox {
    private static final String MOON = "M8 1 A7 7 0 1 0 15 8 A6 6 0 0 1 8 1 Z";
    private static final String SUN = "M12 8 A4 4 0 1 1 4 8 A4 4 0 1 1 12 8 "
            + "M8 0 V1.5 M8 14.5 V16 M0 8 H1.5 M14.5 8 H16 "
            + "M2.3 2.3 l1 1 M12.7 12.7 l1 1 M2.3 13.7 l1 -1 M12.7 3.3 l1 -1";
    private final Button theme = new IconButton("Switch to dark mode", MOON);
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
            dock.setId("dock");
            String help = "Off keeps Naqal open and requests capture exclusion.\n"
                    + "Full-screen sharing can still show Naqal. Share a tab or another window.";
            dock.setAccessibleHelp(help);
            dock.setTooltip(new Tooltip(help));
            dock.selectedProperty().bindBidirectional(model.showDockProperty());
            getChildren().add(dock);
        }
        theme.setId("theme");
        model.darkModeProperty().addListener((property, old, dark) -> updateThemeButton(dark));
        updateThemeButton(model.darkModeProperty().get());
        getChildren().addAll(theme, clear, minimize, close);
        model.showDockProperty().addListener(observable -> updateMinimize(model));
        model.collapsedProperty().addListener(observable -> updateMinimize(model));
        updateMinimize(model);
    }

    private void updateThemeButton(boolean dark) {
        theme.setAccessibleText(dark ? "Switch to light mode" : "Switch to dark mode");
        ((SVGPath) theme.getGraphic()).setContent(dark ? SUN : MOON);
    }

    private void updateMinimize(OverlayModel model) {
        boolean collapsed = model.collapsedProperty().get();
        String action = collapsed ? "Expand" : "Collapse";
        minimize.setAccessibleText(model.showDockProperty().get() ? "Minimize" : action);
        minimize.getGraphic().setRotate(collapsed ? 90 : 0);
    }

    /** @return the draggable title region */
    public HBox grip() { return grip; }
    /** @return the theme-toggle button */
    public Button themeButton() { return theme; }
    /** @return the clear-answer button */
    public Button clearButton() { return clear; }
    /** @return the minimize or collapse button */
    public Button minimizeButton() { return minimize; }
    /** @return the close-button */
    public Button closeButton() { return close; }
    /** @return the macOS Dock visibility switch */
    public ToggleButton dockToggle() { return dock; }
}
