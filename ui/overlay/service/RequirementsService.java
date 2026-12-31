package overlay.service;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import naqalBuddy.Base.Base;
import naqalBuddy.configuration.Config;
import naqalBuddy.services.downloader.FetchReq;
import overlay.platform.ScreenCapture;

/** First-run diagnostics. No downloads, model inference or desktop screenshots. */
public class RequirementsService {
    /**
     * Checks settings, skill content, local router presets, vision support, and capture permission.
     *
     * <p>The check does not download models, capture the desktop, or run inference.</p>
     *
     * @throws IOException if a required setting or system capability is unavailable
     */
    public void check() throws IOException {
        Config config = new Config();
        if (blank(config.getModelName()) || blank(config.getVisionModelName()) || blank(config.getURL())
                || !(config.getMaxToken() instanceof Number context) || context.intValue() <= 0) {
            throw new IOException("Check modelName, visionModel, url and context in settings/settings.json.");
        }
        Path skill = Path.of(new Base().skillDir(), "baseSkill.md");
        if (!Files.isReadable(skill) || Files.readString(skill).isBlank()) {
            throw new IOException("Restore the skill file at " + skill + ".");
        }

        try {
            if (new FetchReq().requirementsMissing()) {
                throw new IOException("Check the router presets for " + config.getModelName() + " and "
                        + config.getVisionModelName() + ". The vision model needs image input support.");
            }
        } catch (ConnectException | HttpTimeoutException error) {
            throw new IOException("Start the local llama.cpp router and check the URL in settings/settings.json.", error);
        } catch (IllegalArgumentException error) {
            throw new IOException("Check the local router URL in settings/settings.json.", error);
        }

        if (!ScreenCapture.hasPermission()) {
            throw new IOException("Allow the app that launches Naqal in System Settings → Privacy & Security → "
                    + "Screen & System Audio Recording, then restart it and test again.");
        }
    }

    private static boolean blank(Object setting) {
        return !(setting instanceof String value) || value.isBlank();
    }
}
