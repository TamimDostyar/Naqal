package overlay.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import naqalBuddy.Base.Base;
import naqalBuddy.configuration.Config;
import naqalBuddy.configuration.LocalEndpointPolicy;
import naqalBuddy.services.downloader.FetchReq;
import overlay.platform.MacBridge;
import overlay.platform.ScreenCapture;

/** Discovery is independent of screen privileges and never runs inference. */
public class RequirementsService {
    private final Config config = Config.current();
    public void check() throws IOException { inspect(); }

    public String inspect() throws IOException {
        if (config.getModelName().isBlank() || config.getMaxToken() <= 0)
            throw new IOException("Check modelName and textOutputTokens in settings.");
        var skill = Path.of(new Base().skillDir(), "baseSkill.md");
        if (!Files.isReadable(skill) || Files.readString(skill).isBlank())
            throw new IOException("Restore the base skill file and restart.");
        Map<String, Boolean> models;
        try {
            LocalEndpointPolicy.validate(config.getURL());
            models = new FetchReq().listModels(false);
        } catch (IllegalArgumentException e) {
            throw new IOException("Use an HTTP server on 127.0.0.1 or [::1].");
        } catch (IOException e) {
            throw new IOException(e.getMessage() != null && e.getMessage().contains("Keychain")
                    ? "Check the local server password in Keychain." : "Check the local server and its /models response.");
        }
        if (!models.containsKey(config.getModelName())) throw new IOException("Text model is not registered.");
        boolean vision = models.getOrDefault(config.getVisionModelName(), false);
        String capture = "unavailable";
        try {
            if (MacBridge.available()) capture = ScreenCapture.hasPermission() ? "permitted" : "permission needed";
        } catch (RuntimeException | LinkageError ignored) {}
        return "Text ready · Vision " + (vision ? "ready" : "unavailable") + " · Screen " + capture;
    }
}
