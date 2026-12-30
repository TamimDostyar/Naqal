package naqalBuddy.services.downloader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

import naqalBuddy.Base.ReadSystemFiles;

/**
 * Resolves and downloads the GGUF model configured for Naqal.
 *
 * <p>The downloader checks both the Hugging Face cache and
 * {@code ~/.naqal/models}. Downloads are written to a partial file and moved
 * into place only after completion.</p>
 */
public class FetchReq {
    private static final String MODEL_URL =
            "https://huggingface.co/%s/resolve/main/%s?download=true";

    private final Path huggingFaceHub;
    private final Path modelDirectory;
    private final Map<String, Object> settings;

    /**
     * Creates a downloader using standard local cache and model directories.
     *
     * @throws IOException if settings/settings.json cannot be read or parsed
     */
    public FetchReq() throws IOException {
        this(
                Paths.get(System.getProperty("user.home"), ".cache", "huggingface", "hub"),
                Paths.get(System.getProperty("user.home"), ".naqal", "models"),
                readSettings()
        );
    }

    /**
     * Creates a downloader with explicit paths and settings.
     *
     * @param huggingFaceHub Hugging Face cache directory
     * @param modelDirectory directory for downloaded model files
     * @param settings model settings
     */
    FetchReq(Path huggingFaceHub, Path modelDirectory, Map<String, Object> settings) {
        this.huggingFaceHub = huggingFaceHub;
        this.modelDirectory = modelDirectory;
        this.settings = settings;
    }

    /**
     * Reports whether the configured model is missing.
     *
     * @return {@code true} when no cached repository or downloaded model is available
     * @throws IOException if required settings are missing or invalid
     */
    public boolean requirementsMissing() throws IOException {
        return !isModelAvailable();
    }

    /**
     * Checks for the configured repository in the Hugging Face cache or a downloaded model file.
     *
     * @return {@code true} if either local location indicates the model is available
     * @throws IOException if required settings are missing or invalid
     */
    boolean isModelAvailable() throws IOException {
        String repository = requiredSetting("modelRepo");
        String fileName = requiredSetting("modelFile");
        Path cachedRepository = huggingFaceHub.resolve(
                "models--" + repository.replace("/", "--"));
        Path downloadedModel = modelDirectory.resolve(fileName);
        return Files.isDirectory(cachedRepository)
                || (Files.isRegularFile(downloadedModel) && Files.size(downloadedModel) > 0);
    }

    /**
     * Downloads the configured model unless it is already available.
     *
     * @throws IOException if settings are invalid or the download cannot complete
     */
    public void fetchReq() throws IOException {
        if (isModelAvailable()) {
            return;
        }

        String repository = requiredSetting("modelRepo");
        String fileName = requiredSetting("modelFile");
        Files.createDirectories(modelDirectory);

        String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");
        URL url = new URL(String.format(MODEL_URL, repository, encodedFileName));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(120000);
        connection.setRequestProperty("User-Agent", "Naqal");

        Path destination = modelDirectory.resolve(fileName);
        Path partial = modelDirectory.resolve(fileName + ".part");
        try (InputStream input = connection.getInputStream();
                OutputStream output = Files.newOutputStream(partial)) {
            byte[] buffer = new byte[64 * 1024];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            Files.move(partial, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.deleteIfExists(partial);
            throw new IOException("Failed to download " + fileName + " from " + repository + ".", e);
        } finally {
            connection.disconnect();
        }
    }

    /**
     * Reads and validates a required string setting.
     *
     * @param key setting name
     * @return the trimmed setting value
     * @throws IOException if the value is missing, blank, or an invalid model file path
     */
    private String requiredSetting(String key) throws IOException {
        Object value = settings.get(key);
        if (!(value instanceof String) || ((String) value).trim().isEmpty()) {
            throw new IOException("Missing '" + key + "' in settings/settings.json.");
        }
        String result = ((String) value).trim();
        if ("modelFile".equals(key) && (result.contains("/") || result.contains("\\"))) {
            throw new IOException("'modelFile' must be a file name.");
        }
        return result;
    }

    /**
     * Loads the {@code NaqalSettings} object from the application settings file.
     *
     * @return a copy of settings with string keys
     * @throws IOException if the settings object is unavailable or malformed
     */
    private static Map<String, Object> readSettings() throws IOException {
        HashMap<String, Object> fileContent = new ReadSystemFiles().systenSettings();
        Object rawSettings = fileContent.get("NaqalSettings");
        if (!(rawSettings instanceof Map<?, ?>)) {
            throw new IOException("NaqalSettings is missing from settings/settings.json.");
        }

        Map<?, ?> values = (Map<?, ?>) rawSettings;
        Map<String, Object> settings = new HashMap<>();
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            if (entry.getKey() instanceof String) {
                settings.put((String) entry.getKey(), entry.getValue());
            }
        }
        return settings;
    }
}
