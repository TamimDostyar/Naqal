package overlay.controller;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.stage.Popup;
import javafx.util.Duration;
import overlay.model.OverlayModel;
import overlay.platform.ScreenCapture;
import overlay.service.AnswerService;
import overlay.view.OverlayView;

/** Handles typed questions, screenshot requests and cancellation on the JavaFX thread. */
public final class OverlayController {
    private final OverlayModel model;
    private final Popup panel;
    private final AnswerService answers;
    private final ScreenCapture screen;
    private final PauseTransition repaintDelay = new PauseTransition(Duration.millis(180));
    private Task<String> request;

    /**
     * Connects overlay controls to model requests and screen capture.
     *
     * @param model shared overlay state
     * @param view popup view
     * @param panel owning popup
     * @param answers text and vision answer service
     * @param screen display-capture service
     */
    public OverlayController(OverlayModel model, OverlayView view, Popup panel,
                             AnswerService answers, ScreenCapture screen) {
        this.model = model;
        this.panel = panel;
        this.answers = answers;
        this.screen = screen;

        view.composer().prompt().setOnAction(event -> submit());
        view.composer().sendButton().setOnAction(event -> submit());
        view.composer().stopButton().setOnAction(event -> cancel());
        view.captureButton().setOnAction(event -> captureScreen());
        view.header().clearButton().setOnAction(event -> {
            cancel();
            model.clear();
        });
        repaintDelay.setOnFinished(event -> readScreen());
    }

    private void submit() {
        String question = model.startQuestion();
        if (question.isEmpty()) return;
        runRequest(progress -> answers.ask(question));
    }

    private void captureScreen() {
        if (!model.startCapture()) return;
        // Give the desktop compositor time to repaint before taking one screenshot.
        panel.setOpacity(0);
        repaintDelay.playFromStart();
    }

    private void readScreen() {
        BufferedImage image;
        try {
            if (!panel.isShowing()) {
                cancel();
                return;
            }
            image = screen.capture(panel);
        } catch (SecurityException error) {
            model.finish("Allow the app running Naqal in System Settings → Privacy & Security → "
                    + "Screen & System Audio Recording. Restart it, return to your browser and retry.");
            return;
        } catch (RuntimeException | LinkageError error) {
            model.finish("Couldn’t capture the active display. Bring your browser to the front and retry.");
            System.err.println("[Naqal] Screen capture failed: " + error);
            return;
        } finally {
            panel.setOpacity(1);
        }
        model.reading();
        runRequest(progress -> answers.answerScreen(image, progress));
    }

    @FunctionalInterface
    private interface Request {
        String run(Runnable onTranscribed) throws IOException;
    }

    private void runRequest(Request action) {
        Task<String> task = new Task<>() {
            @Override
            protected String call() throws IOException {
                return action.run(() -> Platform.runLater(() -> {
                    if (request == this) model.transcribed();
                }));
            }
        };
        request = task;
        task.setOnSucceeded(event -> finish(task, task.getValue()));
        task.setOnFailed(event -> finish(task, null));
        Thread worker = new Thread(task, "naqal-question");
        worker.setDaemon(true);
        worker.start();
    }

    private void finish(Task<String> task, String result) {
        // A cancelled request can finish after a new request has started.
        if (request != task) return;
        request = null;
        model.finish(result == null ? "No answer received. Check your model server and settings, then try again." : result);
    }

    /**
     * Cancels any repaint delay or active worker and restores idle state.
     */
    public void cancel() {
        repaintDelay.stop();
        panel.setOpacity(1);
        if (request != null) {
            request.cancel();
            request = null;
        }
        model.finish("");
    }
}
