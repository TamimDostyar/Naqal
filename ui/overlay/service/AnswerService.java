package overlay.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import naqalBuddy.services.api.BaseReq;
import naqalBuddy.services.api.Generative;
import overlay.platform.MacTextRecognition;
import overlay.platform.ScreenCapture;

/** Blocking calls to Naqal's text and vision clients. */
public class AnswerService {
    /**
     * Sends a text question to the configured language model.
     *
     * @param question question text
     * @return successful model response, or {@code null} if no success value was returned
     */
    public String ask(String question) {
        var response = new BaseReq().getResponseFromLLM(question);
        return response.get("success") instanceof String answer ? answer : null;
    }

    /**
     * Transcribes a screenshot with the vision model and asks the text model for an answer.
     *
     * @param image screenshot to analyze
     * @param onTranscribed callback invoked after vision transcription completes
     * @return an answer or a user-facing failure message
     * @throws IOException if the PNG or vision request cannot be prepared
     */
    public String answerScreen(BufferedImage image, Runnable onTranscribed) throws IOException {
        byte[] png = encode(image);
        String screenText = "";
        if (ScreenCapture.IS_MAC) {
            try {
                screenText = MacTextRecognition.read(png);
            } catch (LinkageError | RuntimeException unavailable) {
                // The configured vision model remains available without Apple Vision.
            }
        }
        if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
        var result = new Generative().mergeVisionWithLLM("Answer the questions visible on this screen.",
                "data:image/png;base64," + Base64.getEncoder().encodeToString(png), onTranscribed, screenText);
        if (result.containsKey("success")) return result.get("success");
        String failure = result.getOrDefault("failure", "");
        if (failure.equals("Text model: Incomplete implementation")) {
            return "The model returned an incomplete solution. Try again with the full method signature visible.";
        }
        if (failure.endsWith("Request timed out")) {
            String stage = failure.startsWith("Vision model:") ? "Reading the screen" : "Generating the answer";
            return stage + " timed out. Check the model server and try again.";
        }
        if (failure.equals("Missing problem statement")) {
            return "I found the code but missed the instructions. Show the problem statement beside the editor.";
        }
        if (failure.equals("No readable question")) {
            return "I couldn’t find a question on the captured display. Check which window is active.";
        }
        if (failure.equals("Invalid answer")) {
            return "The model returned an unreadable answer. Please try again.";
        }
        return failure.startsWith("Vision model:")
                ? "Couldn’t read the screen. Check screen recording permission and the vision model."
                : "Couldn’t answer. Check the text model and server settings.";
    }

    private static byte[] encode(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            if (!ImageIO.write(image, "png", output)) throw new IOException("PNG encoder unavailable");
        }
        return bytes.toByteArray();
    }
}
