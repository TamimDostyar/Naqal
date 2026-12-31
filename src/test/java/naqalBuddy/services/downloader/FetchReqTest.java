package naqalBuddy.services.downloader;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FetchReqTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void reportsMissingModelWithoutDownloading() throws IOException {
        Path cache = Paths.get(temporaryFolder.getRoot().getAbsolutePath(), "hf-cache");
        FetchReq fetchReq = new FetchReq(cache, modelDirectory(), settings());

        assertFalse(fetchReq.isModelAvailable());
    }

    @Test
    public void reusesModelWhenItsHuggingFaceRepositoryIsCached() throws IOException {
        Path cache = Paths.get(temporaryFolder.getRoot().getAbsolutePath(), "hf-cache");
        Path cachedRepository = cache.resolve(
                "models--bartowski--Qwen2.5-Coder-7B-Instruct-GGUF");
        Files.createDirectories(cachedRepository);

        FetchReq fetchReq = new FetchReq(cache, modelDirectory(), settings());

        assertFalse(fetchReq.isModelAvailable());
        Path snapshot = Files.createDirectories(cachedRepository.resolve("snapshots/test-revision"));
        Files.writeString(snapshot.resolve(settings().get("modelFile").toString()), "GGUF");
        assertTrue(fetchReq.isModelAvailable());
    }

    @Test(expected = IOException.class)
    public void rejectsModelPathsThatEscapeTheModelDirectory() throws IOException {
        Map<String, Object> settings = settings();
        settings.put("modelFile", "../outside.gguf");
        FetchReq fetchReq = new FetchReq(
                Paths.get(temporaryFolder.getRoot().getAbsolutePath(), "hf-cache"),
                modelDirectory(), settings);

        fetchReq.requirementsMissing();
    }

    private Path modelDirectory() {
        return Paths.get(temporaryFolder.getRoot().getAbsolutePath(), "models");
    }

    private static Map<String, Object> settings() {
        Map<String, Object> settings = new HashMap<>();
        settings.put("modelRepo", "bartowski/Qwen2.5-Coder-7B-Instruct-GGUF");
        settings.put("modelFile", "Qwen2.5-Coder-7B-Instruct-Q4_K_M.gguf");
        return settings;
    }
}
