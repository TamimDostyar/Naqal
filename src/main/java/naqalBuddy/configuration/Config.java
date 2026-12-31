package naqalBuddy.configuration;

import java.util.Map;
import java.util.Collections;
import java.util.HashMap;
import naqalBuddy.Base.ReadSystemFiles;

/** Immutable settings for one application session. Credentials are stored separately. */
public final class Config {
    private static class Holder { static final Config INSTANCE = new Config(); }
    private final Map<String, Object> values;
    public static Config current() { return Holder.INSTANCE; }
    public Config() { this(new ReadSystemFiles().systenSettings()); }
    public Config(Map<?, ?> root) {
        Map<String, Object> copy = new HashMap<>();
        if (root != null && root.get("NaqalSettings") instanceof Map<?, ?> settings) {
            settings.forEach((key, value) -> {
                if (key instanceof String name && !name.equals("NAQAL_API_KEY")) copy.put(name, value);
            });
        }
        values = Collections.unmodifiableMap(copy);
    }
    public Map<String, Object> settings() { return values; }
    public String getModelName() { return string("modelName"); }
    public String getVisionModelName() { return string("visionModel"); }
    public String getURL() { return string("url"); }
    private String string(String key) { return values.get(key) instanceof String s ? s.strip() : ""; }
    public Object getTemperature() { return values.getOrDefault("temperature", 0.0); }
    public Object getReasoning_budget_tokens() { return values.getOrDefault("reasoning_budget_tokens", 256); }
    public boolean getStream() { return !Boolean.FALSE.equals(values.get("stream")); }
    public int getMaxToken() { return limit("textOutputTokens", limit("context", 2048)); }
    public int visionTokens() { return limit("visionOutputTokens", 1024); }
    private int limit(String key, int fallback) {
        if (!values.containsKey(key)) return fallback;
        Object raw = values.get(key);
        return raw instanceof Number n && n.intValue() > 0 && n.intValue() <= 32768 ? n.intValue() : 0;
    }
}
