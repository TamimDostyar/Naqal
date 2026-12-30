package naqalBuddy;


import naqalBuddy.Base.ReadSystemFiles;
import naqalBuddy.configuration.Config;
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
        new Generative().ensureRequirements();

        Config configuration = new Config();
        ReadSystemFiles readFiles = new ReadSystemFiles();

        readFiles.readPaths();
        configuration.readData();
        System.out.println("hello world");
    }
}