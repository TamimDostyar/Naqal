package naqalBuddy.Base;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;

import org.junit.Test;

public class BaseTest {
    @Test
    public void stringToJsonReturnsParsedValues() {
        Base base = new Base();

        HashMap<String, Object> result = base.stringToJson("{\"name\":\"Naqal\",\"count\":2}");

        assertEquals("Naqal", result.get("name"));
        assertEquals(2, result.get("count"));
    }

    @Test
    public void systenSettingsReadsSettingsFileContents() {
        ReadSystemFiles files = new ReadSystemFiles();

        HashMap<String, Object> result = files.systenSettings();
        HashMap<?, ?> settings = (HashMap<?, ?>) result.get("NaqalSettings");

        assertEquals("Qwen2.5 Coder 7B Heretic", settings.get("modelName"));
        assertEquals(1024, settings.get("context"));
    }
}
