package overlay.service;

import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import naqalBuddy.services.api.Generative;
import org.junit.*;
import overlay.platform.CaptureService;
import overlay.platform.ScreenCapture;
import static org.junit.Assert.*;

/** Opt in with -Dnaqal.liveWindow=true on a Mac running the configured local models. */
public class LiveWindowIT {
    private static final String ARITHMETIC = "What is 17 plus 23? Reply with only the number.";
    private static boolean started;

    @BeforeClass public static void start() throws Exception {
        Assume.assumeTrue(Boolean.getBoolean("naqal.liveWindow"));
        assertTrue(ScreenCapture.IS_MAC);
        var ready = new CountDownLatch(1);
        Platform.startup(() -> { Platform.setImplicitExit(false); ready.countDown(); });
        started = true;
        assertTrue(ready.await(10, TimeUnit.SECONDS));
        assertTrue("Test runner needs screen recording permission", ScreenCapture.hasPermission());
        var compiler = new ProcessBuilder("xcrun", "swiftc", "-module-cache-path", "target/native/modules",
                "src/test/swift/PracticeWindow.swift", "-o", "target/native/PracticeWindow").inheritIO().start();
        assertEquals(0, compiler.waitFor());
    }

    @AfterClass public static void stop() {
        if (started) Platform.exit();
    }

    private CaptureService.Frame capture(String text) throws Exception {
        var capture = new ScreenCapture();
        var process = new ProcessBuilder("target/native/PracticeWindow", text).start();
        try {
            for (int attempt = 0; attempt < 20 && process.isAlive(); attempt++) {
                Thread.sleep(250);
                for (var window : capture.windows()) {
                    if (window.pid() == process.pid() && window.title().equals("Naqal QA " + process.pid())) {
                        Thread.sleep(250);
                        return capture.capture(new CaptureService.Target(window, null, 0, 0, 0, 0));
                    }
                }
            }
            throw new AssertionError("Practice window did not appear");
        } finally {
            process.destroy();
            if (!process.waitFor(2, TimeUnit.SECONDS)) process.destroyForcibly();
        }
    }

    private String answer(String question) throws Exception {
        var service = new AnswerService();
        try (var frame = capture(question)) {
            assertFalse("No native text recognized", frame.lines().isEmpty());
            return service.answerScreen(frame, () -> {}).strip();
        } finally {
            service.release();
        }
    }

    @Test public void arithmetic() throws Exception {
        assertEquals("40", answer(ARITHMETIC));
    }

    @Test public void currentDisplay() throws Exception {
        Assume.assumeTrue(Boolean.getBoolean("naqal.liveDisplay"));
        var capture = new ScreenCapture();
        var process = new ProcessBuilder("target/native/PracticeWindow", ARITHMETIC, "--display").start();
        var stage = new java.util.concurrent.CompletableFuture<javafx.stage.Stage>();
        var bounds = new java.util.concurrent.CompletableFuture<javafx.geometry.Rectangle2D>();
        try {
            boolean visible = false;
            for (int attempt = 0; attempt < 20 && process.isAlive() && !visible; attempt++) {
                Thread.sleep(250);
                visible = capture.windows().stream().anyMatch(w -> w.pid() == process.pid());
            }
            assertTrue("Practice desktop did not appear", visible);
            Platform.runLater(() -> {
                var overlay = new javafx.stage.Stage();
                stage.complete(overlay);
                var label = new javafx.scene.control.Label("OVERLAY MARKER 58321");
                label.setStyle("-fx-font-size: 30px;");
                overlay.setScene(new javafx.scene.Scene(label, 540, 170));
                overlay.setAlwaysOnTop(true);
                overlay.show();
                var main = javafx.stage.Screen.getPrimary().getBounds();
                overlay.setX(main.getMinX() + (main.getWidth() - 540) / 2);
                overlay.setY(main.getMinY() + (main.getHeight() - 170) / 2);
                bounds.complete(new javafx.geometry.Rectangle2D(overlay.getX(), overlay.getY(), 540, 170));
            });
            var location = bounds.get(5, TimeUnit.SECONDS);
            Thread.sleep(500);
            assertTrue(process.isAlive());
            try (var frame = capture.captureCurrent(location)) {
                assertTrue(frame.lines().stream().noneMatch(l -> l.text().contains("58321")));
                var lines = ScreenQuestions.focus(frame.lines());
                assertEquals(1, lines.size());
                assertTrue("Unexpected screen text", ARITHMETIC.equals(lines.get(0).text()));
                assertTrue(AnswerService.reliable(lines));
                process.destroy();
                stage.thenAccept(s -> Platform.runLater(s::hide));
                assertEquals("40", new AnswerService().answerScreen(frame, () -> {}).strip());
            }
        } finally {
            process.destroy();
            stage.thenAccept(s -> Platform.runLater(s::hide));
        }
    }

    @Test public void choices() throws Exception {
        assertEquals("Question 4: B. Mars", answer("Question 4\nWhich planet is known as the Red Planet?"
                + "\nA. Venus\nB. Mars\nC. Jupiter\nD. Neptune"));
    }

    @Test public void multipleQuestions() throws Exception {
        String result = answer("Answer both questions in order.\n1. What is 9 + 6?\n2. What is the capital of Italy?");
        assertTrue(result.matches("(?s).*\\b15\\b.*\\bRome\\b.*"));
    }

    @Test public void writing() throws Exception {
        assertEquals("The birds flew over the lake.", answer("Rewrite this in the past tense. "
                + "Only return the sentence.\nThe birds fly over the lake."));
    }

    @Test public void starterSignature() throws Exception {
        String result = answer("Given an integer n, return its square.\nUse Python.\nclass Solution:"
                + "\n    def square(self, n: int) -> int:");
        assertTrue(result.contains("class Solution:"));
        assertTrue(result.contains("def square(self, n: int) -> int:"));
        assertTrue(result.matches("(?s).*return\\s+n\\s*\\*\\s*(n|\\*\\s*2)\\b.*"));
    }

    @Test public void imageOnlyFallback() throws Exception {
        // Withhold Apple OCR to exercise vision even on a perfectly clear sample.
        String image;
        try (var frame = capture(ARITHMETIC)) {
            image = "data:image/png;base64," + Base64.getEncoder().encodeToString(frame.png(1280));
        }
        var result = new Generative().mergeVisionWithLLM("Answer the visible question.", image);
        assertNull(result.get("failure"));
        String transcript = result.get("vision");
        assertTrue("Practice transcription: " + transcript, transcript.endsWith(ARITHMETIC));
        assertFalse(transcript.contains("class Solution"));
        assertEquals("40", result.get("success").strip());
    }
}
