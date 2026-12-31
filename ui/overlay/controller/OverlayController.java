package overlay.controller;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.stage.Stage;
import naqalBuddy.configuration.Config;
import naqalBuddy.configuration.LocalEndpointPolicy;
import naqalBuddy.services.api.ModelFailure;
import overlay.model.OverlayModel;
import overlay.platform.CaptureService;
import overlay.service.AnswerService;
import overlay.view.AnswerView;
import overlay.view.OverlayView;

/** Serializes capture, inference and formatting. Only the FX thread commits results. */
public final class OverlayController implements AutoCloseable {
    private final OverlayModel model;
    private final OverlayView view;
    private final AnswerService answers;
    private final CaptureService capture;
    private final Stage stage;
    private final ArrayDeque<Map<String,String>> history = new ArrayDeque<>();
    private final ExecutorService worker = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(2), r -> daemon(r, "naqal-request"));
    private final ScheduledExecutorService timer =
            Executors.newSingleThreadScheduledExecutor(r -> daemon(r, "naqal-deadline"));
    private ScheduledFuture<?> deadline;
    private volatile long generation;
    private volatile Thread active;
    private boolean stopping;
    private String submitted;

    private static Thread daemon(Runnable job, String name) {
        var thread = new Thread(job, name);
        thread.setDaemon(true);
        return thread;
    }

    public OverlayController(OverlayModel model, OverlayView view, Stage stage,
                             AnswerService answers, CaptureService capture) {
        this.model = model;
        this.view = view;
        this.answers = answers;
        this.capture = capture;
        this.stage = stage;
        view.composer().sendButton().setOnAction(e -> submit());
        view.composer().stopButton().setOnAction(e -> cancel());
        view.captureButton().setOnAction(e -> answerScreen());
        view.header().clearButton().setOnAction(e -> clear());
        model.history.addListener((p, old, enabled) -> { if (!enabled) history.clear(); });
    }

    private long start() {
        long id = ++generation;
        deadline = timer.schedule(() -> Platform.runLater(() -> {
            if (id == generation && model.busyProperty().get()) stop(true);
        }), 120, TimeUnit.SECONDS);
        return id;
    }

    private void submit() {
        String question = model.startQuestion();
        if (question.isBlank()) return;
        submitted = question;
        model.promptProperty().set("");
        var context = List.copyOf(history);
        long id = start();
        run(id, () -> AnswerView.parse(answers.ask(question, context)), this::finish);
    }

    private void answerScreen() {
        if (!model.startCapture()) return;
        long id = start();
        try { LocalEndpointPolicy.validate(Config.current().getURL()); }
        catch (IllegalArgumentException e) { fail(ModelFailure.CONFIG.message); return; }
        var overlay = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        run(id, () -> {
            try (var frame = capture.captureCurrent(overlay)) {
                later(id, model::reading);
                return AnswerView.parse(answers.answerScreen(frame, () -> later(id, model::transcribed)));
            }
        }, this::finish);
    }

    private boolean valid(long id) { return id == generation && !model.hidden() && !stopping; }
    private void later(long id, Runnable action) {
        Platform.runLater(() -> { if (valid(id)) action.run(); });
    }

    private <T> void run(long id, Callable<T> action, Consumer<T> success) {
        worker.execute(() -> {
            active = Thread.currentThread();
            try {
                if (generation != id) return;
                answers.onPartial(text -> later(id, () -> model.stream(text)));
                T result = action.call();
                later(id, () -> success.accept(result));
            } catch (IOException error) {
                later(id, () -> fail(error.getMessage()));
            } catch (OutOfMemoryError error) {
                later(id, () -> fail(ModelFailure.MEMORY.message));
            } catch (Exception | LinkageError error) {
                later(id, () -> fail("Request failed. Check setup and try again."));
            } finally {
                answers.release();
                active = null;
            }
        });
    }

    private void finish(AnswerView.Result result) {
        deadline.cancel(false);
        if (submitted != null && model.history.get() && submitted.length() + result.text().length() <= 4000) {
            history.add(Map.of("role","user","content",submitted));
            history.add(Map.of("role","assistant","content",result.text()));
            while (history.size() > 6 || history.stream().mapToInt(m -> m.get("content").length()).sum() > 6000) {
                history.removeFirst();
                history.removeFirst();
            }
        }
        submitted = null;
        model.health.set("Local · connected");
        model.finish(result.text());
        view.answer.show(result);
    }

    private void restoreDraft() {
        if (submitted != null && model.promptProperty().get().isBlank()) model.promptProperty().set(submitted);
        submitted = null;
    }
    private void fail(String reason) {
        deadline.cancel(false);
        restoreDraft();
        if (ModelFailure.OFFLINE.message.equals(reason)) model.health.set("Server offline");
        model.fail(reason == null ? "Request failed." : reason);
    }
    public void cancel() { stop(false); }
    private void stop(boolean timedOut) {
        if (!model.busyProperty().get() || stopping) return;
        stopping = true;
        ++generation;
        deadline.cancel(false);
        model.cancelling();
        Thread thread = active;
        if (thread != null) thread.interrupt();
        answers.cancel();
        // Queue a barrier. Future.cancel alone can complete before native OCR has returned.
        worker.execute(() -> Platform.runLater(() -> {
            stopping = false;
            restoreDraft();
            if (timedOut && !model.hidden()) model.fail(ModelFailure.TIMEOUT.message);
            else model.idle();
        }));
    }
    public void clear() {
        submitted = null;
        cancel();
        history.clear();
        model.clear();
    }
    @Override public void close() {
        ++generation;
        worker.shutdownNow();
        timer.shutdownNow();
        answers.cancel();
        history.clear();
    }
}
