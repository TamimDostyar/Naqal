package naqalBuddy.services.api;

import java.io.IOException;
import java.util.HashMap;

import naqalBuddy.services.downloader.FetchReq;

/**
 * Coordinates model requirements and future generative AI operations.
 */
public class Generative {
    private final FetchReq fetchReq;

    /**
     * Creates a service using paths and settings resolved from the local system.
     *
     * @throws IOException if settings cannot be read
     */
    public Generative() throws IOException {
        this(new FetchReq());
    }

    Generative(FetchReq fetchReq) {
        this.fetchReq = fetchReq;
    }

    /**
     * Reports whether the configured model or a cache entry is missing.
     *
     * @return {@code true} when the model is not available locally
     * @throws IOException if settings are invalid or inaccessible
     */
    public boolean requirementsMissing() throws IOException {
        return fetchReq.requirementsMissing();
    }

    /**
     * Downloads the configured model when it is not already available.
     *
     * @throws IOException if settings are invalid or the download fails
     */
    public void ensureRequirements() throws IOException {
        if (requirementsMissing()) {
            fetchReq.fetchReq();
        }
    }

    /**
     * Returns system-reader results.
     *
     * @return an empty result map until system reading is implemented
     */
    public HashMap<String, String> systemReader() {
        return new HashMap<>();
    }

    /**
     * Reports whether vision support is available.
     *
     * @return {@code true} in the current implementation
     */
    public boolean isVisionWorking() {
        return true;
    }

    /**
     * Returns merged vision and local-model results.
     *
     * @return an empty result map until merging is implemented
     */
    public HashMap<String, String> mergeWithVision() {
        return new HashMap<>();
    }
}
