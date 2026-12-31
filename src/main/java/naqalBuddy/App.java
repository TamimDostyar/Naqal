package naqalBuddy;


import naqalBuddy.services.api.Generative;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;

/**
 * Application entry point for Naqal.
 *
 * <p>Starts the application by ensuring that the configured model is available,
 * then reads the base skill and application configuration.</p>
 */
public class App {
    /**
     * Starts Naqal.
     *
     * @param args command-line arguments; currently unused
     * @throws IOException if settings cannot be read or the model cannot be prepared
     */
    public static void main(String[] args) throws IOException {
        // System.out.println("[Naqal] Starting...");
        // Generative generative = new Generative();

        // System.out.println("[Naqal] Checking model and router requirements...");
        // generative.ensureRequirements();
        // System.out.println("[Naqal] Model and router requirements are ready.");

        // Path assetFile = Paths.get("assets", "Test3.png").toAbsolutePath().normalize();
        // System.out.println("[Naqal] Reading test image...");
        // String imageData = "data:image/png;base64,"
        //         + Base64.getEncoder().encodeToString(Files.readAllBytes(assetFile));
        // System.out.println("[Naqal] Sending image for analysis and answer...");
        // HashMap<String, String> output =
        //         generative.mergeVisionWithLLM("Answer", imageData);
        // if (output.containsKey("failure")) {
        //     throw new IOException("Image analysis failed: " + output.get("failure"));
        // }
        // String answer = output.get("success");
        // System.out.println(answer);

        System.out.println("hello world baby!");

    }
}