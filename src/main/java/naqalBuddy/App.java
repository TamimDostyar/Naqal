package naqalBuddy;


import naqalBuddy.services.api.Generative;
import java.io.IOException;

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
        Generative generative = new Generative();
        generative.ensureRequirements();
        System.out.println(generative.getVisionModel());
        System.out.println(generative.getURL());
        System.out.println("hello world");
    }
}