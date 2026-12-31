package overlay.controller;

import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import overlay.model.OverlayModel;
import overlay.model.OverlayPreferences;
import overlay.platform.MacDock;
import overlay.platform.MacWindows;
import overlay.platform.PanelInput;
import overlay.platform.ScreenCapture;
import overlay.view.OverlayView;

/** Owns popup placement, dragging, minimize behavior and macOS window settings. */
public final class WindowController {
    private final Stage stage;
    private final Popup panel;
    private final OverlayModel model;
    private final OverlayView view;
    private double offsetX;
    private double offsetY;

    /**
     * Creates a window controller for the transparent owner stage and popup.
     *
     * @param stage transparent owner stage
     * @param panel overlay popup
     * @param model shared overlay state
     * @param view overlay view
     */
    public WindowController(Stage stage, Popup panel, OverlayModel model, OverlayView view) {
        this.stage = stage;
        this.panel = panel;
        this.model = model;
        this.view = view;
    }

    /** Initializes the owner stage, popup, controls, and platform integrations. */
    public void show() {
        // The transparent owner keeps the popup alive and handles minimize/restore.
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle("Naqal");
        stage.getIcons().add(OverlayView.APP_ICON);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        var owner = new Scene(new Group(), 1, 1, Color.TRANSPARENT);
        owner.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE), this::minimize);
        stage.setScene(owner);

        panel.setAutoHide(false);
        panel.setHideOnEscape(false);
        panel.setAnchorLocation(Popup.AnchorLocation.WINDOW_TOP_LEFT);
        panel.getContent().add(view);
        stage.iconifiedProperty().addListener((property, old, minimized) -> {
            if (minimized) panel.hide();
            else panel.show(stage, panel.getAnchorX(), panel.getAnchorY());
        });

        connectHeader();
        if (ScreenCapture.IS_MAC) configureMac();
        else view.composer().prompt().setOnMousePressed(event -> stage.requestFocus());

        var bounds = Screen.getPrimary().getVisualBounds();
        stage.show();
        panel.show(stage, bounds.getMinX() + (bounds.getWidth() - view.getPrefWidth()) / 2,
                bounds.getMinY() + 60);
    }

    private void connectHeader() {
        var header = view.header();
        header.themeButton().setOnAction(event -> {
            var dark = model.darkModeProperty();
            dark.set(!dark.get());
        });
        header.closeButton().setOnAction(event -> stage.close());
        header.minimizeButton().setOnAction(event -> minimize());
        header.grip().setOnMousePressed(event -> {
            offsetX = event.getScreenX() - panel.getX();
            offsetY = event.getScreenY() - panel.getY();
        });
        header.grip().setOnMouseDragged(event -> {
            panel.setAnchorX(event.getScreenX() - offsetX);
            panel.setAnchorY(event.getScreenY() - offsetY);
        });
    }

    private void minimize() {
        if (model.showDockProperty().get()) stage.setIconified(true);
        else model.collapsedProperty().set(!model.collapsedProperty().get());
    }

    private void configureMac() {
        new PanelInput(panel, view, view.composer().prompt());
        panel.setOnShown(event -> updateCapturePolicy());
        model.limitCaptureProperty().addListener((property, old, limit) -> updateCapturePolicy());

        MacDock dock = new MacDock();
        stage.setOnShown(event -> syncDock(dock));
        view.header().dockToggle().setOnAction(event -> {
            if (model.showDockProperty().get()) model.collapsedProperty().set(false);
            OverlayPreferences.USER.saveDock(model.showDockProperty().get());
            syncDock(dock);
        });
    }

    private void syncDock(MacDock dock) {
        boolean requested = model.showDockProperty().get();
        try {
            dock.apply(requested, actual -> {
                updateCapturePolicy();
                if (requested != actual) {
                    model.showDockProperty().set(actual);
                    model.collapsedProperty().set(false);
                    model.captureNoticeProperty().set("macOS couldn’t change Dock visibility.");
                }
            });
        } catch (RuntimeException | LinkageError error) {
            view.header().dockToggle().setDisable(true);
            view.header().dockToggle().setAccessibleHelp("Dock control unavailable");
            System.err.println("[Naqal] Dock setting unavailable: " + error);
        }
    }

    private void updateCapturePolicy() {
        if (!panel.isShowing()) return;
        boolean limit = model.limitCaptureProperty().get();
        try {
            if (MacWindows.limitCapture(limit)) {
                model.captureNoticeProperty().set(limit ? "Recorders may still show Naqal." : "Capture exclusion is off.");
                return;
            }
        } catch (RuntimeException | LinkageError error) {
            System.err.println("[Naqal] Window sharing unavailable: " + error);
        }
        model.captureNoticeProperty().set("Couldn’t verify the macOS sharing setting.");
    }
}
