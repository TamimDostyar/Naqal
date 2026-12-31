package overlay.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.List;
import java.util.Comparator;
import java.util.function.Consumer;
import overlay.platform.CaptureService;
import naqalBuddy.configuration.Config;
import naqalBuddy.configuration.LocalEndpointPolicy;
import naqalBuddy.services.api.ModelFailure;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import naqalBuddy.services.api.BaseReq;
import naqalBuddy.services.api.Generative;
import overlay.platform.MacTextRecognition;
import overlay.platform.ScreenCapture;

/** Blocking calls to Naqal's text and vision clients. */
public class AnswerService {
    private static final int[] VISION_RETRY_MAX_DIMENSIONS = {1920, 1280};

    private final Config config;
    public AnswerService() { this(Config.current()); }
    AnswerService(Config config) { this.config = config; }

    BaseReq client(List<Map<String,String>> history) { return new BaseReq(history, partial); }

    private volatile BaseReq current;
    private Consumer<String> partial = ignored -> {};

    public void onPartial(Consumer<String> consumer) { partial = consumer; }
    public void cancel() {
        BaseReq active = current;
        if (active != null) active.cancel();
    }
    public void release() {
        current = null;
        partial = ignored -> {};
    }

    public String ask(String question, List<Map<String,String>> history) throws IOException {
        current = client(history);
        var response = current.getResponseFromLLM(question);
        if (response.get("success") instanceof String answer) return answer;
        throw new IOException(ModelFailure.parse((String) response.get("failure")).message);
    }

    /** Keep the fast path conservative for multiple columns or uncertain OCR. */
    static boolean reliable(List<CaptureService.Line> lines) {
        if (lines.isEmpty() || lines.size() > 100) return false;
        int length = 0;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (line.confidence() < 0.85) return false;
            length += line.text().length();
            for (int j = 0; j < i; j++) {
                var other = lines.get(j);
                if (Math.abs(line.y() - other.y()) < 0.5 * Math.min(line.height(), other.height())
                        && Math.abs(line.x() - other.x()) > 0.25) return false;
            }
        }
        return length >= 12 && length <= 6000;
    }

    public String answerScreen(CaptureService.Frame frame, Runnable onTranscribed) throws IOException {
        LocalEndpointPolicy.validate(config.getURL());
        var lines = ScreenQuestions.focus(frame.lines());
        boolean reliable = reliable(lines);
        var ordered = reliable ? lines.stream().sorted(Comparator.comparingDouble(CaptureService.Line::y)) : lines.stream();
        String text = ordered.map(CaptureService.Line::text).collect(java.util.stream.Collectors.joining("\n"));
        current = client(List.of());
        var engine = new Generative(current);
        Runnable transcribed = () -> {
            frame.close(); // Release screen pixels before loading the text model.
            onTranscribed.run();
        };
        String instruction = "Answer the visible questions in order. Return only the answers in the requested format. "
                + "Never repeat the question. Ignore menus, sidebars and unrelated windows. "
                + "If no task is readable, reply NO_QUESTION.";
        Map<String,String> result = engine.generate(instruction, null, transcribed, text, reliable);
        if ("Vision required".equals(result.get("failure"))) {
            if (config.getVisionModelName().isBlank())
                throw new IOException("OCR uncertain. Configure a vision model or zoom in on the text.");
            int previous = Integer.MAX_VALUE;
            for (int limit : new int[] {2560, 1920, 1280}) {
                int size = Math.min(limit, frame.dimension());
                if (size >= previous) continue;
                previous = size;
                byte[] png = frame.png(size);
                if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
                result = engine.generate(instruction, "data:image/png;base64," +
                        Base64.getEncoder().encodeToString(png), transcribed, text, false);
                if (!isVisionContextLimitFailure(result.get("failure"))) break;
            }
        }
        if (result.containsKey("success")) return result.get("success");
        throw new IOException(screenFailure(result.getOrDefault("failure", "")));
    }

    /**
     * Transcribes a screenshot with the vision model and asks the text model for an answer.
     *
     * @param image screenshot to analyze
     * @param onTranscribed callback invoked after vision transcription completes
     * @return an answer or a user-facing failure message
     * @throws IOException if the PNG or vision request cannot be prepared
     */
    public String answerScreen(BufferedImage image, Runnable onTranscribed) throws IOException {
        LocalEndpointPolicy.validate(config.getURL());
        byte[] png = encode(image);
        String screenText = "";
        if (ScreenCapture.IS_MAC) {
            try {
                screenText = MacTextRecognition.read(png);
            } catch (LinkageError | RuntimeException unavailable) {
                // The configured vision model remains available without Apple Vision.
            }
        }
        if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
        var result = askVision(png, screenText, onTranscribed);
        for (int maxDimension : VISION_RETRY_MAX_DIMENSIONS) {
            if (!isVisionContextLimitFailure(result.get("failure"))) break;
            BufferedImage resized = resizeForVision(image, maxDimension);
            if (resized == image) continue;
            result = askVision(encode(resized), screenText, onTranscribed);
        }
        if (result.containsKey("success")) return result.get("success");
        return screenFailure(result.getOrDefault("failure", ""));
    }

    // Both entry points already have pixels. Screen Recording errors belong to the capture service.
    static String screenFailure(String failure) {
        if (isVisionContextLimitFailure(failure)) return ModelFailure.LIMIT.message;
        return switch (failure) {
            case "Text model: Incomplete implementation" -> "Incomplete solution. Include the full signature.";
            case "Missing problem statement" -> "Select the instructions alongside the editor.";
            case "No readable question" -> "No readable question. Bring the question into view and retry.";
            case "Vision model: MODEL" -> "Vision model unavailable. Check its registration and image support in Settings.";
            case "Vision model: INVALID" -> "The vision model returned an unreadable response. Zoom in on the question and retry.";
            case "Vision model: Request timed out", "Text model: Request timed out" -> ModelFailure.TIMEOUT.message;
            default -> ModelFailure.parse(failure.replaceFirst("^(Vision|Text) model: ", "")).message;
        };
    }

    Map<String, String> askVision(byte[] png, String screenText, Runnable onTranscribed)
            throws IOException {
        return new Generative().mergeVisionWithLLM("Answer the questions visible on this screen.",
                "data:image/png;base64," + Base64.getEncoder().encodeToString(png), onTranscribed, screenText);
    }

    static boolean isVisionContextLimitFailure(String failure) {
        return failure != null && failure.startsWith("Vision model:")
                && (failure.endsWith(": LIMIT") || failure.contains("exceeds the available context size"));
    }

    static BufferedImage resizeForVision(BufferedImage image, int maxDimension) {
        int largest = Math.max(image.getWidth(), image.getHeight());
        if (largest <= maxDimension) return image;
        double scale = (double) maxDimension / largest;
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(image, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private static byte[] encode(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            if (!ImageIO.write(image, "png", output)) throw new IOException("PNG encoder unavailable");
        }
        return bytes.toByteArray();
    }
}
