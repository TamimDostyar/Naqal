package naqalBuddy.services.api;

import naqalBuddy.services.downloader.FetchReq;
import java.io.IOException;

/**
 * Provides configuration access and model-requirement checks to generative services.
 */
class GenerativeSetup {
    private final FetchReq fetchReq;

    /**
     * Creates a service using paths and settings resolved from the local system.
     *
     * @throws IOException if settings cannot be read
     */
    public GenerativeSetup() throws IOException {
        this(new FetchReq());
    }

    /**
     * Creates the setup wrapper with a supplied model-requirement checker.
     *
     * @param fetchReq model availability and download service
     */
    GenerativeSetup(FetchReq fetchReq) {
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
}
