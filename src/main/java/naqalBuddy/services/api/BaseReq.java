package naqalBuddy.services.api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import naqalBuddy.Base.ReadSystemFiles;
import naqalBuddy.configuration.Config;

/**
 * Sends text and multimodal requests to the configured model endpoints.
 *
 * <p>Responses are returned as maps containing either a {@code success} value
 * or a {@code failure} value.</p>
 */
public class BaseReq {

    private final ReadSystemFiles systemFile = new ReadSystemFiles();
    private final Config configuration = new Config();
    private final String baseInput = systemFile.baseSkill();

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Sends a chat-completion request and extracts its message content.
     *
     * @param url model API endpoint
     * @param model model identifier
     * @param systemPrompt system message content
     * @param input user message content, either text or multimodal content
     * @param maxTokens configured token limit
     * @param stream whether the endpoint should stream its response
     * @return a map containing the extracted {@code success} content or a {@code failure} reason
     */
    private HashMap<String, Object> sendRequest(
            String requestType,
            Object url,
            Object model,
            Object systemPrompt,
            Object input,
            Object maxTokens,
            Object stream
    ) {
        HashMap<String, Object> output = new HashMap<>();

        try {
            Map<String, Object> body = new HashMap<>(Map.of(
                "model", model,
                "messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", input)
                ),
                "max_tokens", maxTokens,
                "stream", stream
            ));

            if ("coding".equals(requestType)) body.put("temperature", 0.0);
            if ("vision".equals(requestType)) {
                body.put("chat_template_kwargs", Map.of("enable_thinking", false));
                body.put("reasoning_budget_tokens", configuration.getReasoning_budget_tokens());
                body.put("temperature", configuration.getTemperature());
            }
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url.toString()))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body)
                    ));
            String apiKey = configuration.getAPIKEY();
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                requestBuilder.header("Authorization", "Bearer " + apiKey.trim());
            }
            HttpRequest request = requestBuilder.build();

            System.out.println("[Naqal] Sending " + requestType + " request to model " + model + "...");
            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
            System.out.println("[Naqal] " + requestType + " request returned HTTP "
                    + response.statusCode() + ".");

            if (response.statusCode() >= 200 &&
                    response.statusCode() < 300) {

                String content = mapper.readTree(response.body())
                        .path("choices")
                        .path(0)
                        .path("message")
                        .path("content")
                        .asText("");

                if (content.isBlank()) {
                    output.put("failure", "Empty model response");
                } else {
                    output.put("success", content);
                }

            } else {
                output.put("failure", response.body());
            }

        } catch (HttpTimeoutException e) {
            output.put("failure", "Request timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            output.put("failure", e.getMessage());
        } catch (Exception e) {
            output.put("failure", e.toString());
        }

        return output;
    }

    /**
     * Sends a text prompt to the configured language model.
     *
     * @param input text to send as the user message
     * @return a map containing the model's {@code success} response or a {@code failure} reason
     */
    public HashMap<String, Object> getResponseFromLLM(String input) {
        return sendRequest(
                "text",
                configuration.getURL(),
                configuration.getModelName(),
                baseInput,
                input,
                configuration.getMaxToken(),
                false
        );
    }

    HashMap<String, Object> solveCodingTask(String task) {
        return sendRequest("coding", configuration.getURL(), configuration.getModelName(),
                CodingTask.INSTRUCTIONS, task, configuration.getMaxToken(), false);
    }

    HashMap<String, Object> chooseAnswer(String question) {
        return sendRequest("quiz", configuration.getURL(), configuration.getModelName(),
                "Answer this multiple-choice question. Output just one letter: A, B, C or D.",
                question, 8, false);
    }

    /**
     * Sends a question and image URL to the configured vision model.
     *
     * @param input question or context accompanying the image
     * @param imageUrl URL of the image to analyze
     * @return a map containing extracted {@code success} content or a {@code failure} reason
     */
    public HashMap<String, Object> getResponseFromVision(
            String input,
            String imageUrl
    ) {
        String visionPrompt = """
                Extract the visible question or task and the information needed to answer it.
                For a programming problem, start with CODING TASK. Read the problem description
                carefully, including every definition, exception, comparison rule and constraint.
                Copy the language, class and exact method signature from the editor. Omit the
                attempted method body and test runner output. Include the problem's input/output
                examples as test cases for this single task. Ignore line numbers, hints and tags.
                Only for an actual multiple-choice quiz, copy the question number, question and all labeled choices, one per line.
                Ignore browser tabs, icons, navigation, scores and unrelated interface text.
                Never reconstruct webpage markup or SVG icons. Copy code only if it is visibly
                part of the task, preserving its indentation. Do not solve or repeat the task.
                If there is no readable question, return NO_QUESTION.
                """;
        return sendRequest(
                "vision",
                configuration.getUrl(),
                configuration.getVisionModelName(),
                visionPrompt,
                List.of(
                    Map.of(
                        "type", "text",
                        "text", input
                    ),
                    Map.of(
                        "type", "image_url",
                        "image_url", Map.of("url", imageUrl)
                    )
                ),
                configuration.getMaxToken(),
                false
        );
    }
}