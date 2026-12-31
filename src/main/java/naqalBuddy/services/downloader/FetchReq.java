package naqalBuddy.services.downloader;

import com.fasterxml.jackson.databind.ObjectMapper;
import naqalBuddy.Base.ReadSystemFiles;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import naqalBuddy.configuration.Config;
/**
 * Locates or downloads configured GGUF model files and, when configured, registers
 * the text and vision presets with a local llama.cpp-compatible router.
 *
 * <p>Model files are searched in Naqal's model directory and the Hugging Face
 * cache before a download is attempted. Router-based setup also verifies that
 * the vision model advertises image input.</p>
 */
public class FetchReq {
    private static final String MODEL_URL =
            "https://huggingface.co/%s/resolve/main/%s?download=true";
    private static final String VISION_REPO = "ggml-org/Qwen3.5-0.8B-GGUF";
    private static final String VISION_FILE = "Qwen3.5-0.8B-Q4_0.gguf";
    private static final String PROJECTOR = "mmproj-Qwen3.5-0.8B-Q8_0.gguf";

    private final Path huggingFaceHub;
    private final Path modelDirectory;
    private final Map<?, ?> settings;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    Config configuration = new Config();
    /**
     * Creates a downloader using the default Hugging Face cache, Naqal model
     * directory, and settings file.
     *
     * @throws IOException if settings cannot be read
     */
    public FetchReq() throws IOException {
        this(Path.of(System.getProperty("user.home"), ".cache", "huggingface", "hub"),
             Path.of(System.getProperty("user.home"), ".naqal", "models"),
             readSettings());
    }

    /**
     * Creates a downloader with explicit cache paths and settings.
     *
     * @param huggingFaceHub Hugging Face hub cache directory
     * @param modelDirectory directory where downloaded model files are stored
     * @param settings model and router settings
     */
    FetchReq(Path huggingFaceHub, Path modelDirectory, Map<?, ?> settings) {
        this.huggingFaceHub = huggingFaceHub;
        this.modelDirectory = modelDirectory;
        this.settings = settings;
    }

    /**
     * Determines whether router-based preset registration is configured.
     *
     * @return {@code true} when both {@code visionModel} and {@code url} settings exist
     */
    private boolean useRouter() {
        return settings.containsKey("visionModel") && settings.containsKey("url");
    }

    /**
     * Checks whether the configured model requirements are missing.
     *
     * <p>Without router settings, this checks for the configured text model file.
     * With router settings, it checks that the text model is registered and the
     * vision model is registered with image-input support. A cached file alone
     * does not make a model addressable by the router.</p>
     *
     * @return {@code true} if any required model or router preset is unavailable
     * @throws IOException if settings are invalid or the router cannot be queried
     */
    public boolean requirementsMissing() throws IOException {
        if (!useRouter()) return !isModelAvailable();
        Map<String, Boolean> models = listModels(false);
        return !models.containsKey(requiredSetting("modelName"))
                || !models.getOrDefault(requiredSetting("visionModel"), false);
    }

    /**
     * Checks whether the configured text model file exists in local model storage
     * or a Hugging Face snapshot.
     *
     * @return {@code true} if a non-empty model file is available
     * @throws IOException if the repository or file setting is invalid
     */
    boolean isModelAvailable() throws IOException {
        return find(requiredSetting("modelRepo"), requiredSetting("modelFile")) != null;
    }

    /**
     * Ensures the configured model files and router presets are available.
     *
     * <p>When router settings are absent, this resolves only the configured text
     * model file. Otherwise, it downloads any missing text or vision artifacts,
     * appends missing presets, reloads the router's model list, and verifies that
     * both models are registered and that the vision model supports image input.
     * This method is safe to call on each startup.</p>
     *
     * @throws IOException if settings, downloads, preset updates, or router
     *         verification fail
     */
    public void fetchReq() throws IOException {
        if (!useRouter()) {
            resolve(requiredSetting("modelRepo"), requiredSetting("modelFile"));
            return;
        }
        String text = requiredSetting("modelName");
        String vision = requiredSetting("visionModel");
        if (text.equals(vision)) throw new IOException("Use distinct text and vision IDs.");
        Map<String, Boolean> models = listModels(false);
        if (models.containsKey(text) && models.getOrDefault(vision, false)) return;

        Path ini = Path.of(option("modelsPreset", Path.of(System.getProperty("user.home"),
                ".config", "llama-local", "models.ini").toString())).toRealPath();
        String original = Files.readString(ini);
        String additions = "";

        // Respect existing sections, even when the router has not refreshed yet.
        if (!models.containsKey(text) && !hasSection(original, text)) {
            Path model = resolve(requiredSetting("modelRepo"), requiredSetting("modelFile"));
            additions = preset(text, model, null);
        }
        if (!models.containsKey(vision) && !hasSection(original, vision)) {
            String repo = option("visionRepo", VISION_REPO);
            Path model = resolve(repo, option("visionFile", VISION_FILE));
            Path projector = resolve(repo, option("visionProjector", PROJECTOR));
            additions += preset(vision, model, projector);
        }
        if (!additions.isEmpty()) appendPresets(ini, original, additions);

        models = listModels(true);
        if (!models.containsKey(text) || !models.containsKey(vision)) {
            throw new IOException("Router did not register both " + text + " and " + vision
                    + ". Check --models-preset " + ini + " and router reload support.");
        }
        if (!models.get(vision)) {
            throw new IOException("Preset [" + vision + "] does not report image input. "
                    + "Check its mmproj and model paths in " + ini + ".");
        }
    }

    /**
     * Checks whether an INI document contains a section with the given ID.
     *
     * @param ini INI document contents
     * @param id section identifier
     * @return {@code true} if a matching section header exists
     */
    private static boolean hasSection(String ini, String id) {
        return Pattern.compile("(?m)^\\h*\\[" + Pattern.quote(id)
                + "\\]\\h*(?:[;#].*)?$").matcher(ini).find();
    }

    /**
     * Formats a model preset section for the router's INI configuration.
     *
     * @param id preset identifier
     * @param model path to the model file
     * @param projector optional path to the vision projector file
     * @return the formatted INI section
     * @throws IOException if the preset ID or either path is invalid
     */
    private static String preset(String id, Path model, Path projector) throws IOException {
        if (!id.matches("[A-Za-z0-9][A-Za-z0-9._:/ +@-]*")) {
            throw new IOException("Invalid preset ID: " + id);
        }
        return "\n[" + id + "]\nmodel = " + safePath(model)
                + (projector == null ? "" : "\nmmproj = " + safePath(projector))
                + "\nctx-size = 4096\njinja = true\nload-on-startup = false\n";
    }

    /**
     * Converts a path to a normalized absolute form suitable for the INI file.
     *
     * @param path path to normalize
     * @return normalized absolute path
     * @throws IOException if the path contains a newline
     */
    private static String safePath(Path path) throws IOException {
        String value = path.toAbsolutePath().normalize().toString();
        if (value.contains("\n") || value.contains("\r")) throw new IOException("Invalid GGUF path");
        return value;
    }

    /**
     * Appends preset sections if the configuration still matches the version
     * that was originally read.
     *
     * <p>The update is written to a temporary file and moved into place. If
     * another process has changed the INI file in the meantime, the update
     * fails rather than overwriting that change.</p>
     *
     * @param ini path to the router INI file
     * @param original original file contents
     * @param extra preset sections to append
     * @throws IOException if the file changed or the update cannot be completed
     */
    private static synchronized void appendPresets(Path ini, String original, String extra)
            throws IOException {
        Path temp = Files.createTempFile(ini.getParent(), "naqal-", ".tmp");
        try {
            Files.writeString(temp, original + extra);
            if (!Files.readString(ini).equals(original)) {
                throw new IOException("Model presets changed during setup. Retry startup.");
            }
            Files.move(temp, ini, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Retrieves model identifiers and image-input capabilities from the local router.
     *
     * @param reload whether to request a router model-list reload
     * @return a map from model IDs and aliases to their image-input capability
     * @throws IOException if the router URL, response, authentication, or request
     *         is invalid or unsuccessful
     */
    private Map<String, Boolean> listModels(boolean reload) throws IOException {
        URI endpoint = URI.create(requiredSetting("url"));
        if (!"http".equalsIgnoreCase(endpoint.getScheme())
                || !List.of("127.0.0.1", "localhost", "[::1]").contains(
                        String.valueOf(endpoint.getHost())) || endpoint.getUserInfo() != null) {
            throw new IOException("Automatic preset setup requires a local HTTP router.");
        }
        System.out.println("[Naqal] Checking local router models"
                + (reload ? " (with reload)" : "") + "...");
        HttpRequest.Builder request = HttpRequest.newBuilder(
                endpoint.resolve(reload ? "/models?reload=1" : "/models"))
                .timeout(Duration.ofSeconds(30));
        String key = configuration.getAPIKEY();
        if (key != null && !key.isBlank()) request.header("Authorization", "Bearer " + key);
        HttpResponse<String> response;
        try {
            response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Model lookup interrupted", e);
        }
        int status = response.statusCode();
        System.out.println("[Naqal] Router returned HTTP " + status + ".");
        if (status == 401) throw new IOException("Router rejected authentication. Check NAQAL_API_KEY.");
        if (status != 200) throw new IOException("Router /models returned HTTP " + status);
        Object data = mapper.readValue(response.body(), Map.class).get("data");
        if (!(data instanceof List<?>)) throw new IOException("Invalid router model list.");
        Map<String, Boolean> models = new HashMap<>();
        for (Object entry : (List<?>) data) {
            if (!(entry instanceof Map<?, ?>)) throw new IOException("Invalid model entry.");
            Map<?, ?> model = (Map<?, ?>) entry;
            Object arch = model.get("architecture");
            Object inputs = arch instanceof Map<?, ?> ?
                    ((Map<?, ?>) arch).get("input_modalities") : null;
            boolean image = inputs instanceof List<?> && ((List<?>) inputs).contains("image");
            Object id = model.get("id");
            if (id instanceof String) models.put((String) id, image);
            Object aliases = model.get("aliases");
            if (!(aliases instanceof List<?>)) continue;
            for (Object alias : (List<?>) aliases) {
                if (alias instanceof String) models.putIfAbsent((String) alias, image);
            }
        }
        return models;
    }

    /**
     * Determines whether a path is a non-empty regular file.
     *
     * @param file file to inspect
     * @return {@code true} if the path is a regular file with non-zero size
     * @throws IOException if the file size cannot be read
     */
    private static boolean usable(Path file) throws IOException {
        return Files.isRegularFile(file) && Files.size(file) > 0;
    }

    /**
     * Finds a usable model file in Naqal's model directory or the matching
     * Hugging Face repository snapshots.
     *
     * @param repo Hugging Face repository in {@code owner/name} form
     * @param file GGUF file name
     * @return the path to a matching non-empty file, or {@code null} if none exists
     * @throws IOException if the repository or file name is invalid or a file
     *         cannot be inspected
     */
    private Path find(String repo, String file) throws IOException {
        if (!repo.matches("[A-Za-z0-9_][A-Za-z0-9_.-]*/[A-Za-z0-9_][A-Za-z0-9_.-]*")
                || !file.matches("[A-Za-z0-9_][A-Za-z0-9_. +()-]*[.]gguf")) {
            throw new IOException("Invalid repository or GGUF file name.");
        }
        Path local = modelDirectory.resolve(file);
        if (usable(local)) return local;
        Path snapshots = huggingFaceHub.resolve("models--" + repo.replace("/", "--"))
                .resolve("snapshots");
        if (!Files.isDirectory(snapshots)) return null;
        try (DirectoryStream<Path> versions = Files.newDirectoryStream(snapshots)) {
                for (Path version : versions) {
                Path cached = version.resolve(file);
                if (usable(cached)) return cached;
            }
        }
        return null;
    }

    /**
     * Finds a local copy of a model or downloads it into Naqal's model directory.
     *
     * <p>The download is written to a temporary file and moved to its destination
     * only after the response succeeds and the downloaded byte count is verified
     * when the server provides a content length.</p>
     *
     * @param repository Hugging Face repository in {@code owner/name} form
     * @param fileName GGUF file name
     * @return path to the existing or downloaded model file
     * @throws IOException if the file cannot be found locally or downloaded
     */
    private Path resolve(String repository, String fileName) throws IOException {
        Path existing = find(repository, fileName);
        if (existing != null) return existing;
        System.out.println("[Naqal] Downloading " + fileName + " from " + repository + "...");
        Files.createDirectories(modelDirectory);
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        URI url = URI.create(String.format(MODEL_URL, repository, encoded));
        HttpURLConnection connection = (HttpURLConnection) url.toURL().openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(120000);
        connection.setRequestProperty("User-Agent", "Naqal");
        Path destination = modelDirectory.resolve(fileName);
        Path partial = Files.createTempFile(modelDirectory, fileName, ".part");
        try {
            int status = connection.getResponseCode();
            if (status != 200) throw new IOException("Download HTTP " + status);
            try (InputStream input = connection.getInputStream()) {
                long bytes = Files.copy(input, partial, StandardCopyOption.REPLACE_EXISTING);
                long expected = connection.getContentLengthLong();
                if (bytes == 0 || (expected >= 0 && bytes != expected)) {
                    throw new IOException("Incomplete GGUF download.");
                }
            }
            Files.move(partial, destination, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[Naqal] Downloaded " + fileName + ".");
            return destination;
        } catch (IOException e) {
            throw new IOException("Failed to download " + fileName + " from " + repository, e);
        } finally {
            connection.disconnect();
            Files.deleteIfExists(partial);
        }
    }

    /**
     * Returns a configured option or its default when the setting is absent.
     *
     * @param key setting name
     * @param fallback default value used when the setting is not present
     * @return the configured value or fallback
     * @throws IOException if the setting is present but invalid
     */
    private String option(String key, String fallback) throws IOException {
        return settings.containsKey(key) ? requiredSetting(key) : fallback;
    }

    /**
     * Reads a required non-blank string setting and trims surrounding whitespace.
     *
     * @param key setting name
     * @return the trimmed setting value
     * @throws IOException if the setting is missing, not a string, or blank
     */
    private String requiredSetting(String key) throws IOException {
        Object value = settings.get(key);
        if (!(value instanceof String) || ((String) value).isBlank()) {
            throw new IOException("Missing '" + key + "' in settings/settings.json.");
        }
        return ((String) value).trim();
    }

    /**
     * Reads the {@code NaqalSettings} object from the application settings file.
     *
     * @return the settings map
     * @throws IOException if the settings object cannot be read or is missing
     */
    private static Map<?, ?> readSettings() throws IOException {
        Object raw = new ReadSystemFiles().systenSettings().get("NaqalSettings");
        if (!(raw instanceof Map<?, ?>)) {
            throw new IOException("NaqalSettings is missing from settings/settings.json.");
        }
        return (Map<?, ?>) raw;
    }
}