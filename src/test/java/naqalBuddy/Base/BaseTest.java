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
    public void systenSettingsReadsSettingsFileContents() throws Exception {
        ReadSystemFiles files = new ReadSystemFiles();

        var path = java.nio.file.Files.createTempFile("naqal-fixture", ".json");
        HashMap<String, Object> result;
        try {
            java.nio.file.Files.writeString(path, """
                    {"NaqalSettings":{"modelName":"fixture","context":1024}}
                    """);
            result = files.settings(path);
        } finally {
            java.nio.file.Files.deleteIfExists(path);
        }
        HashMap<?, ?> settings = (HashMap<?, ?>) result.get("NaqalSettings");

        assertEquals("fixture", settings.get("modelName"));
        assertEquals(1024, settings.get("context"));
    }
}
