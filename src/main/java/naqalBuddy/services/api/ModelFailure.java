package naqalBuddy.services.api;

/** Safe, actionable failures. Never display raw model server bodies. */
public enum ModelFailure {
    OFFLINE("Local model server is offline. Start llama.cpp and retry."),
    AUTH("Authentication failed. Check the router password in Keychain."),
    KEYCHAIN("Naqal couldn’t read the local router password. Allow Keychain access and retry."),
    MODEL("Model or endpoint unavailable. Check local model settings."),
    BUSY("Local model server is busy. Try again shortly."),
    TIMEOUT("Request timed out. Check server load or use a smaller text model."),
    LIMIT("Input exceeds the available context size. Reduce the visible text or shorten the prompt."),
    TRUNCATED("The answer reached its output limit. Ask for a shorter answer or increase the token budget."),
    INVALID("Invalid model response. Check local model settings."),
    CONFIG("Check the local HTTP address, model names and token limits."),
    CANCELLED("Request cancelled."),
    MEMORY("Memory pressure. Close unused apps or use a smaller model.");

    public final String message;
    ModelFailure(String message) { this.message = message; }
    public static ModelFailure http(int status, String body) {
        if (status == 401 || status == 403) return AUTH;
        if (status == 404) return MODEL;
        if (status == 429 || status == 503) return BUSY;
        if (status == 408 || status == 504) return TIMEOUT;
        if (body.contains("exceeds the available context size") || body.contains("context_length_exceeded")) return LIMIT;
        if (body.contains("out of memory")) return MEMORY;
        return INVALID;
    }
    public static ModelFailure parse(String code) {
        try { return valueOf(code); }
        catch (IllegalArgumentException | NullPointerException ignored) { return INVALID; }
    }
}
