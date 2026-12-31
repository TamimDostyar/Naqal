package overlay;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.function.Function;

import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.input.MouseEvent;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;

final class Overlay extends VBox {
    private final Stage stage;
    private final Popup panel;
    private final Function<String, String> ask;
    private final TextField prompt = new TextField();
    private final AnswerView answer = new AnswerView();
    private final IconButton send = new IconButton("Send question", "M1 8 L8 1 L15 8 M8 1 V16", this::submit);
    private final IconButton stop = new IconButton("Stop request", "M1 1 H12 V12 H1 Z", this::cancel);
    private final ScreenAnswer screen;
    private final IconButton capture = new IconButton("Capture the entire target display and ask the configured models",
            "M0 5 H4 L6 2 H12 L14 5 H18 V16 H0 Z M12 10 A3 3 0 1 1 6 10 A3 3 0 1 1 12 10", this::captureScreen);
    private final ToggleButton dockToggle = new ToggleButton("Show in Dock");
    private final ToggleButton limitCapture = new ToggleButton("Limit capture");
    private final Label captureNotice = new Label();
    private final VBox body = new VBox(12);
    private Task<String> request;
    private double offsetX;
    private double offsetY;

    Overlay(Stage stage, Popup panel, String model, Function<String, String> ask, ScreenAnswer screen) {
        this.panel = panel;
        getStyleClass().add("overlay");
        this.screen = screen;
        this.stage = stage;
        this.ask = ask;
        setPrefWidth(470);
        setSpacing(12);
        prompt.setPromptText("Ask Naqal anything…");
        prompt.setAccessibleText("Question");
        prompt.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            stage.toFront();
            stage.requestFocus();
            prompt.requestFocus();
        });
        prompt.setOnAction(event -> submit());
        HBox.setHgrow(prompt, Priority.ALWAYS);
        send.setId("send");
        send.disableProperty().bind(prompt.textProperty().map(String::isBlank));
        send.managedProperty().bind(send.visibleProperty());
        stop.managedProperty().bind(stop.visibleProperty());
        stop.visibleProperty().bind(send.visibleProperty().not());
        HBox composer = new HBox(6, prompt, send, stop);
        composer.setId("composer");
        composer.setAlignment(Pos.CENTER_LEFT);

        capture.setId("capture");
        capture.setText("Answer screen");
        capture.setMaxWidth(Double.MAX_VALUE);
        capture.disableProperty().bind(prompt.disableProperty());

        Label hint = new Label(ScreenAnswer.MAC ? "Active app’s display" : "Captures this display");
        hint.setId("hint");
        Slider opacity = new Slider(25, 96, 68);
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
        opacity.valueProperty().addListener((property, previous, next) -> tint(next.doubleValue()));
        tint(opacity.getValue());
        body.getChildren().addAll(answer, capture, composer, footer);
        if (ScreenAnswer.MAC) {
            configureSwitch(limitCapture);
            limitCapture.setSelected(true);
            limitCapture.setOnAction(event -> updateCapturePolicy());
            captureNotice.setWrapText(true);
            captureNotice.setMinWidth(0);
            HBox privacy = new HBox(8, limitCapture, captureNotice);
            privacy.setId("privacy");
            privacy.setAlignment(Pos.CENTER_LEFT);
            body.getChildren().add(privacy);
            panel.setOnShown(event -> updateCapturePolicy());
        }
        body.managedProperty().bind(body.visibleProperty());
        getChildren().addAll(header(model), body);
    }

    private void tint(double percent) {
        setStyle("-fx-background-color: rgba(15, 20, 30, " + percent / 100 + ");");
    }

    private HBox header(String model) {
        SVGPath logo = new SVGPath();
        logo.setContent("M0 21 V0 H5 L16 13 V0 H21 V21 H16 L5 8 V21 Z");
        Label title = new Label("Naqal", logo);
        title.setId("title");
        Label badge = new Label(model);
        badge.setId("model");
        badge.setMaxWidth(160);
        HBox grip = new HBox(10, title, badge);
        grip.setAlignment(Pos.CENTER_LEFT);
        grip.setId("grip");
        HBox.setHgrow(grip, Priority.ALWAYS);
        grip.setOnMousePressed(event -> {
            offsetX = event.getScreenX() - panel.getX();
            offsetY = event.getScreenY() - panel.getY();
        });
        grip.setOnMouseDragged(event -> {
            panel.setAnchorX(event.getScreenX() - offsetX);
            panel.setAnchorY(event.getScreenY() - offsetY);
        });
        var minimize = new IconButton("Minimize", "M0 6 H12", this::minimize);
        HBox bar = new HBox(4, grip,
                new IconButton("Clear", "M1 6 L6 11 L1 16 M6 11 H12 A5 5 0 0 0 12 1 H8", () -> {
                    cancel();
                    prompt.clear();
                }),
                minimize,
                new IconButton("Close Naqal", "M1 1 L12 12 M12 1 L1 12", stage::close));
        bar.setAlignment(Pos.CENTER_LEFT);
        dockToggle.setSelected(true);
        if (ScreenAnswer.MAC) {
            configureDockToggle();
            bar.getChildren().add(1, dockToggle);
            Runnable update = () -> {
                String action = dockToggle.isSelected() ? "Minimize" : body.isVisible() ? "Collapse" : "Expand";
                minimize.setAccessibleText(action);
                minimize.getGraphic().setRotate(body.isVisible() ? 0 : 90);
            };
            dockToggle.selectedProperty().addListener(observable -> update.run());
            body.visibleProperty().addListener(observable -> update.run());
        }
        return bar;
    }

    private void updateCapturePolicy() {
        if (!panel.isShowing()) return;
        boolean limit = limitCapture.isSelected();
        try {
            if (MacWindows.limitCapture(limit)) {
                captureNotice.setText(limit ? "Recorders may still show Naqal." : "Capture exclusion is off.");
                return;
            }
        } catch (RuntimeException | LinkageError error) {
            System.err.println("[Naqal] Window sharing unavailable: " + error);
        }
        captureNotice.setText("Couldn’t verify the macOS sharing setting.");
    }

    private static void configureSwitch(ToggleButton control) {
        Region thumb = new Region();
        thumb.getStyleClass().add("switch-thumb");
        StackPane track = new StackPane(thumb);
        track.getStyleClass().add("switch-track");
        control.setGraphic(track);
        control.getStyleClass().add("switch");
        control.setMinWidth(Region.USE_PREF_SIZE);
        control.setFocusTraversable(false);
    }

    private void configureDockToggle() {
        configureSwitch(dockToggle);
        dockToggle.setId("detectable");
        dockToggle.setAccessibleHelp("Show Naqal in the Dock and app switcher. Screen sharing is unaffected.");
        try {
            MacDock dock = new MacDock();
            dockToggle.setSelected(Launcher.showDock());
            stage.setOnShown(event -> syncDock(dock));
            dockToggle.setOnAction(event -> {
                if (dockToggle.isSelected()) body.setVisible(true);
                Launcher.saveDock(dockToggle.isSelected());
                syncDock(dock);
            });
        } catch (RuntimeException | LinkageError error) {
            dockToggle.setDisable(true);
            dockToggle.setAccessibleHelp("Dock control unavailable");
            System.err.println("[Naqal] Dock setting unavailable: " + error);
        }
    }

    private void syncDock(MacDock dock) {
        boolean requested = dockToggle.isSelected();
        dock.apply(requested, actual -> {
            updateCapturePolicy();
            if (requested != actual) {
                dockToggle.setSelected(actual);
                body.setVisible(true);
                showAnswer("macOS couldn’t change Dock visibility. The switch shows the current state.");
            }
        });
    }

    void minimize() {
        if (dockToggle.isSelected()) stage.setIconified(true);
        else body.setVisible(!body.isVisible());
    }

    private void submit() {
        String question = prompt.getText().strip();
        if (question.isEmpty() || request != null) return;
        runRequest("Thinking…", progress -> ask.apply(question));
    }

    private void captureScreen() {
        if (request != null || panel.getOpacity() == 0) return;
        // Allow the desktop compositor to repaint before taking one screenshot.
        setDisable(true);
        panel.setOpacity(0);
        var delay = new PauseTransition(Duration.millis(180));
        delay.setOnFinished(event -> {
            BufferedImage image;
            try {
                if (!stage.isShowing() || stage.isIconified()) return;
                image = screen.capture(panel);
            } catch (SecurityException error) {
                showAnswer("Allow the app running Naqal in System Settings → Privacy & Security → "
                        + "Screen & System Audio Recording. Restart it, return to your browser and retry.");
                return;
            } catch (RuntimeException | LinkageError error) {
                showAnswer("Couldn’t capture the active display. Bring your browser to the front and retry.");
                System.err.println("[Naqal] Screen capture failed: " + error);
                return;
            } finally {
                panel.setOpacity(1);
                setDisable(false);
            }
            runRequest("Reading screen…", progress -> screen.answer(image, progress));
        });
        delay.play();
    }

    @FunctionalInterface
    private interface Request {
        String run(Runnable onTranscribed) throws IOException;
    }

    private void runRequest(String status, Request action) {
        showAnswer(status);
        prompt.setDisable(true);
        send.setVisible(false);
        request = new Task<>() {
            @Override
            protected String call() throws Exception {
                return action.run(() -> updateMessage("Thinking…"));
            }
        };
        Task<String> current = request;
        current.messageProperty().addListener((property, before, message) -> {
            if (current == request) showAnswer(message);
        });
        current.setOnSucceeded(event -> finish(current.getValue()));
        request.setOnFailed(event -> finish(null));
        Thread worker = new Thread(request, "naqal-question");
        worker.setDaemon(true);
        worker.start();
    }

    private void cancel() {
        if (request != null) {
            request.setOnSucceeded(null);
            request.setOnFailed(null);
            request.cancel();
        }
        finish("");
    }

    private void finish(String result) {
        request = null;
        send.setVisible(true);
        prompt.setDisable(false);
        showAnswer(result == null ? "No answer received. Check your model server and settings, then try again." : result);
    }

    private void showAnswer(String text) {
        answer.setAnswer(text);
    }
}
