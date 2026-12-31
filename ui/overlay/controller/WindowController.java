package overlay.controller;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.input.*;
import javafx.scene.paint.Color;
import javafx.stage.*;
import overlay.model.OverlayModel;
import overlay.model.OverlayPreferences;
import overlay.platform.MacDock;
import overlay.platform.MacBridge;
import overlay.platform.ScreenCapture;
import overlay.view.OverlayView;

/** A single ordinary focusable window owns all input. */
public final class WindowController implements AutoCloseable {
    private final Stage stage;
    private final OverlayModel model;
    private final OverlayView view;
    private final OverlayController requests;
    private final OnboardingController setup;
    private final OverlayPreferences prefs;
    private PresentationController presentation;
    private MacDock dock;
    private static final String SHARE_NOTE = "Full-screen shares can show Naqal. Share a tab or another window.";
    private double offsetX, offsetY;
    private boolean resizing;
    private final ListChangeListener<Screen> screens = change -> {
        if (presentation != null) presentation.changed();
        fit();
    };

    public WindowController(Stage stage, OverlayModel model, OverlayView view,
                            OverlayController requests, OnboardingController setup) {
        this(stage, model, view, requests, setup, OverlayPreferences.USER);
    }

    WindowController(Stage stage, OverlayModel model, OverlayView view,
                     OverlayController requests, OnboardingController setup, OverlayPreferences prefs) {
        this.prefs = prefs;
        this.stage = stage;
        this.model = model;
        this.view = view;
        this.requests = requests;
        this.setup = setup;
    }

    public void show() {
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setTitle("Naqal");
        stage.getIcons().add(OverlayView.APP_ICON);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        var scene = new Scene(view, Color.TRANSPARENT);
        stage.setScene(scene);
        var prompt = view.composer().prompt();
        model.editing.bind(stage.focusedProperty().and(prompt.focusedProperty())
                .and(model.collapsedProperty().not()).and(stage.showingProperty()));
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::key);
        connectHeader();
        var bounds = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.max(520, Math.min(750, prefs.number("width", 520))));
        stage.setHeight(320);
        stage.setX(prefs.number("x", bounds.getMinX() + (bounds.getWidth() - stage.getWidth()) / 2));
        stage.setY(prefs.number("y", bounds.getMinY() + 60));
        view.settings.opacity.setValue(prefs.number("opacity", 68));
        view.answer.expand.setSelected(prefs.number("expanded", 0) == 1);
        view.answer.expand.selectedProperty().addListener((p, old, value) -> {
            stage.setWidth(value ? 750 : 520);
            fit();
        });
        Runnable requestFit = () -> Platform.runLater(this::fit);
        view.content.getContent().layoutBoundsProperty().addListener(o -> requestFit.run());
        view.answer.visibleProperty().addListener(o -> requestFit.run());
        view.settings.details.visibleProperty().addListener(o -> requestFit.run());
        view.message.textProperty().addListener(o -> requestFit.run());
        model.phaseProperty().addListener(o -> requestFit.run());
        model.collapsedProperty().addListener(o -> Platform.runLater(this::fit));
        Screen.getScreens().addListener(screens);
        if (ScreenCapture.IS_MAC) {
            presentation = new PresentationController(stage, model, view, prefs, () -> {
                requests.cancel();
                setup.cancel();
            });
            dock = new MacDock();
            view.header().dockToggle().setOnAction(e -> syncDock());
            syncDock();
        }
        stage.setOnCloseRequest(e -> Platform.exit());
        stage.setOnShown(e -> {
            if (model.hidden()) { stage.hide(); return; }
            if (dock != null && !model.showDockProperty().get()) MacBridge.requestExclusion(true);
            Platform.runLater(this::fit);
        });
        stage.show();
        fit();
        view.requestFocus();
    }

    void togglePresentation() { if (presentation != null) presentation.toggle(); }

    private void connectHeader() {
        var header = view.header();
        header.themeButton().setOnAction(e -> model.darkModeProperty().set(!model.darkModeProperty().get()));
        header.closeButton().setOnAction(e -> Platform.exit());
        header.minimizeButton().setOnAction(e -> minimize());
        header.grip().setOnMousePressed(e -> {
            offsetX = e.getScreenX() - stage.getX();
            offsetY = e.getScreenY() - stage.getY();
        });
        header.grip().setOnMouseDragged(e -> {
            if (e.isPrimaryButtonDown()) place(e.getScreenX() - offsetX, e.getScreenY() - offsetY);
        });
    }

    private void key(KeyEvent e) {
        if (view.composer().composing()) return;
        if (e.getCode() == KeyCode.ESCAPE) {
            if (model.busyProperty().get()) requests.cancel();
            else if (setup.checking()) setup.cancel();
            else if (model.editing.get()) view.requestFocus();
            else if (view.settings.details.isVisible()) view.settings.details.setVisible(false);
            else minimize();
        } else if (e.isShortcutDown() && e.getCode() == KeyCode.L) {
            model.collapsedProperty().set(false);
            view.composer().prompt().requestFocus();
        } else if (e.isShortcutDown() && e.isShiftDown() && e.getCode() == KeyCode.BACK_SPACE) {
            requests.clear();
        } else if (e.isShortcutDown() && e.isShiftDown() && e.getCode() == KeyCode.C) {
            view.answer.copyAll();
        } else return;
        e.consume();
    }

    private void minimize() {
        if (model.showDockProperty().get()) stage.setIconified(true);
        else model.collapsedProperty().set(!model.collapsedProperty().get());
    }

    private void fit() {
        if (resizing || !stage.isShowing() || model.hidden()) return;
        resizing = true;
        try {
            view.applyCss();
            var body = (javafx.scene.layout.Region) view.content.getContent();
            double h = model.collapsedProperty().get() ? 0 : 16 + body.prefHeight(stage.getWidth() - 46);
            stage.setHeight(Math.ceil(view.header().prefHeight(-1) + 32 + h));
            place(stage.getX(), stage.getY());
        } finally { resizing = false; }
    }

    private void place(double x, double y) {
        var pinned = presentation == null ? null : presentation.pinned();
        if (pinned != null) {
            x = Math.max(pinned.x(), Math.min(x, pinned.x() + pinned.width() - stage.getWidth()));
            y = Math.max(pinned.y(), Math.min(y, pinned.y() + pinned.height() - stage.getHeight()));
        }
        var screens = pinned == null ? Screen.getScreensForRectangle(x + stage.getWidth()/2, y + 20, 1, 1)
                : Screen.getScreensForRectangle(pinned.x()+1, pinned.y()+1, 1, 1);
        if (pinned != null && screens.isEmpty()) { presentation.hide(); return; }
        Rectangle2D bounds = (screens.isEmpty() ? Screen.getPrimary() : screens.get(0)).getVisualBounds();
        if (pinned != null && !new Rectangle2D(pinned.x(), pinned.y(), pinned.width(), pinned.height()).contains(bounds)) {
            presentation.hide();
            return;
        }
        stage.setWidth(Math.min(stage.getWidth(), bounds.getWidth()));
        stage.setHeight(Math.min(stage.getHeight(), bounds.getHeight()));
        stage.setX(Math.max(bounds.getMinX(), Math.min(x, bounds.getMaxX()-stage.getWidth())));
        stage.setY(Math.max(bounds.getMinY(), Math.min(y, bounds.getMaxY()-stage.getHeight())));
    }

    private void syncDock() {
        boolean requested = model.showDockProperty().get();
        try {
            if (!requested && model.notice.get().isEmpty()) model.notice.set(SHARE_NOTE);
            if (requested && SHARE_NOTE.equals(model.notice.get())) model.notice.set("");
            dock.apply(requested, actual -> {
                boolean applied = MacBridge.requestExclusion(!actual);
                model.showDockProperty().set(actual);
                if (actual) model.collapsedProperty().set(false);
                if (requested == actual) prefs.saveDock(actual);
                else model.notice.set("macOS couldn’t change Dock visibility.");
                if (!actual && !applied) model.notice.set("Capture exclusion unavailable. Share a tab or another window.");
            });
        } catch (RuntimeException | LinkageError error) {
            view.header().dockToggle().setDisable(true);
            model.notice.set("Dock control unavailable.");
        }
    }

    @Override public void close() {
        Screen.getScreens().removeListener(screens);
        if (dock != null) dock.close();
        if (presentation != null) presentation.close();
        prefs.saveWindow(stage.getX(), stage.getY(), stage.getWidth(), view.settings.opacity.getValue(),
                view.answer.expand.isSelected());
    }
}
