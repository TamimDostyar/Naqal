package overlay.controller;

import javafx.application.Platform;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.Test;
import overlay.model.OverlayModel;
import overlay.model.OverlayPreferences;
import overlay.platform.MacBridge;
import overlay.platform.ScreenCapture;
import overlay.service.AnswerService;
import overlay.service.RequirementsService;
import overlay.view.OverlayView;
import java.util.*;
import java.util.concurrent.*;
import java.util.prefs.Preferences;
import static org.junit.Assert.*;

public class WindowIT {
    private static void fx(Runnable action) throws Exception {
        var job = new FutureTask<>(action, null);
        Platform.runLater(job);
        job.get(8, TimeUnit.SECONDS);
    }

    @Test public void keyboardCancelAndHide() throws Exception {
        var node = Preferences.userRoot().node("/naqal-test-" + UUID.randomUUID());
        var prefs = new OverlayPreferences(node);
        prefs.saveDock(true);
        var model = new OverlayModel("fixture", true);
        var completed = new CountDownLatch(1);
        var expanded = new CountDownLatch(1);
        var started = new CountDownLatch(1);
        var stopped = new CountDownLatch(1);
        var captureBounds = new CompletableFuture<javafx.geometry.Rectangle2D>();
        var service = new AnswerService() {
            @Override public String ask(String text, List<Map<String,String>> history) {
                if (text.equals("pending draft")) return "**Example**\n\n```java\nint x = 42;\n```";
                started.countDown();
                try { Thread.sleep(30000); } catch (InterruptedException cancelled) { return "late"; }
                return "unexpected";
            }
        };
        class App {
            Stage stage;
            OverlayView view;
            OverlayController requests;
            WindowController window;
        }
        App app = new App();
        Platform.startup(() -> Platform.setImplicitExit(false));
        try {
            fx(() -> {
                app.stage = new Stage();
                app.view = new OverlayView(model, ScreenCapture.IS_MAC);
                app.requests = new OverlayController(model, app.view, app.stage, service, bounds -> {
                    captureBounds.complete(bounds);
                    throw new java.io.IOException("No capture in the UI test");
                });
                var onboarding = new OnboardingController(app.view, new RequirementsService(), prefs);
                app.window = new WindowController(app.stage, model, app.view, app.requests, onboarding, prefs);
                app.window.show();
                app.stage.getScene().heightProperty().addListener((p, old, height) -> {
                    if (height.doubleValue() > 410 && !model.answerProperty().get().isBlank()) expanded.countDown();
                });
                model.phaseProperty().addListener((p, old, phase) -> {
                    if (phase == OverlayModel.Phase.IDLE) {
                        stopped.countDown();
                        if (!model.answerProperty().get().isBlank()) completed.countDown();
                    }
                });
            });
            fx(() -> {
                assertTrue(app.stage.isShowing());
                assertTrue(app.stage.getHeight() > 180);
                assertTrue(app.view.composer().prompt().getWidth() > 80);
                var field = app.view.composer().prompt();
                field.requestFocus();
                field.setText("line one");
                field.end();
                field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, true,false,false,false));
                assertEquals("line one\n", field.getText());
                field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false,false,false,false));
                field.setText("pending draft");
                assertTrue(model.busyProperty().get());
            });
            assertTrue(started.await(5, TimeUnit.SECONDS));
            fx(() -> app.view.composer().stopButton().fire());
            assertTrue(stopped.await(5, TimeUnit.SECONDS));
            fx(() -> {
                assertEquals("pending draft", model.promptProperty().get());
                assertEquals("", model.answerProperty().get());
                app.view.composer().sendButton().fire();
            });
            assertTrue(completed.await(5, TimeUnit.SECONDS));
            assertTrue("Window never expanded for the answer", expanded.await(3, TimeUnit.SECONDS));
            if (ScreenCapture.IS_MAC) {
                fx(() -> {
                    app.view.composer().prompt().setText("draft while sharing");
                    assertTrue(app.view.header().dockToggle().isSelected());
                    app.view.header().dockToggle().fire();
                });
                // Wait for MacDock to verify the activation policy and persist its result.
                for (int i = 0; i < 50 && prefs.showDock(); i++) Thread.sleep(100);
                fx(() -> {
                    assertFalse(prefs.showDock());
                    assertFalse(model.showDockProperty().get());
                    assertTrue(app.stage.isShowing());
                    assertFalse(app.stage.isIconified());
                    assertFalse(model.hidden());
                    assertEquals("draft while sharing", model.promptProperty().get());
                    assertTrue(model.answerProperty().get().contains("42"));
                    app.view.header().dockToggle().fire();
                });
                for (int i = 0; i < 50 && !prefs.showDock(); i++) Thread.sleep(100);
                fx(() -> {
                    assertTrue(prefs.showDock());
                    assertTrue(model.showDockProperty().get());
                    assertTrue(app.stage.isShowing());
                    assertEquals("draft while sharing", model.promptProperty().get());
                });
            }
            fx(() -> { app.view.applyCss(); app.view.layout(); });
            fx(() -> {
                assertTrue(model.answerProperty().get().contains("42"));
                if (Boolean.getBoolean("naqal.renderFixture")) {
                    var image = app.stage.getScene().snapshot(null);
                    int w = (int)image.getWidth(), h = (int)image.getHeight();
                    var pixels = new int[w*h];
                    image.getPixelReader().getPixels(0,0,w,h,javafx.scene.image.PixelFormat.getIntArgbInstance(),pixels,0,w);
                    var out = new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    out.setRGB(0,0,w,h,pixels,0,w);
                    try { javax.imageio.ImageIO.write(out, "png", new java.io.File("target/fixture.png")); }
                    catch (java.io.IOException e) { throw new AssertionError(e); }
                }
                if (ScreenCapture.IS_MAC) {
                    assertTrue(MacBridge.available());
                    assertFalse(MacBridge.displays().isEmpty());
                    // A running installation can already own the default global shortcut.
                    for (String alternative : List.of("J", "K")) {
                        if (!app.view.settings.move.isDisabled()) break;
                        app.window.togglePresentation();
                        assertFalse(model.hidden());
                        app.view.settings.shortcut.setValue(alternative);
                    }
                    assertFalse("Native shortcut registration failed", app.view.settings.move.isDisabled());
                    assertFalse(model.notice.get().contains("Hide unavailable"));
                    {
                        app.window.togglePresentation();
                        assertTrue(model.hidden());
                        assertFalse(app.stage.isShowing());
                        assertFalse(model.startCapture());
                        assertEquals("", model.startQuestion());
                        app.window.togglePresentation();
                        assertTrue(app.stage.isShowing());
                        assertFalse(model.hidden());
                        assertFalse(app.stage.isIconified());
                        assertEquals("draft while sharing", model.promptProperty().get());
                        assertTrue(model.answerProperty().get().contains("42"));
                    }
                    app.view.captureButton().fire();
                    assertEquals(OverlayModel.Phase.CAPTURING, model.phaseProperty().get());
                }
            });
            if (ScreenCapture.IS_MAC) assertTrue(captureBounds.get(5, TimeUnit.SECONDS).getWidth() > 0);
        } finally {
            fx(() -> {
                if (app.requests != null) app.requests.close();
                if (app.window != null) app.window.close();
                if (app.stage != null) app.stage.hide();
            });
            Platform.exit();
            node.removeNode();
        }
    }
}
