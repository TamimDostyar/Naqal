package naqalBuddy.configuration;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import naqalBuddy.Base.ReadSystemFiles;

public class ConfigTest {
    @Test
    public void loadsTemperatureFromSettings() {
        HashMap<String, Object> settingsOutput = new ReadSystemFiles().systenSettings();
        Map<?, ?> settings = (Map<?, ?>) settingsOutput.get("NaqalSettings");
        Config config = new Config();

        assertNotNull(settings.get("temperature"));
        assertEquals(settings.get("temperature"), config.getTemperature());
        assertEquals(settings.get("context"), config.getMaxToken());
        assertEquals(
                settings.get("reasoning_budget_tokens"),
                config.getReasoning_budget_tokens()
        );
    }
}
