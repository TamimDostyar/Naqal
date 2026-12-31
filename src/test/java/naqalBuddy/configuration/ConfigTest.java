package naqalBuddy.configuration;
import static org.junit.Assert.*;
import java.util.Map;
import org.junit.Test;

public class ConfigTest {
    @Test public void loadsIsolatedSettingsAndMigratesLegacyBudget() {
        var config = new Config(Map.of("NaqalSettings", Map.of("temperature", 0.2,
                "context", 350, "reasoning_budget_tokens", 32, "NAQAL_API_KEY", "fixture")));
        assertEquals(0.2, config.getTemperature());
        assertEquals(350, config.getMaxToken());
        assertEquals(32, config.getReasoning_budget_tokens());
        assertFalse(config.settings().containsKey("NAQAL_API_KEY"));
        assertEquals(1024, config.visionTokens());
    }
}
