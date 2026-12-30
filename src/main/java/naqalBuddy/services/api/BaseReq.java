package naqalBuddy.services.api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import naqalBuddy.Base.ReadSystemFiles;
import naqalBuddy.configuration.Config;

public class BaseReq {

    private final ReadSystemFiles systemFile = new ReadSystemFiles();
    private final Config configuration = new Config();
    private final String baseInput = systemFile.baseSkill();

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    // Reusable base request
    private HashMap<String, Object> sendRequest(
            Object model,
            Object systemPrompt,
            Object input,
            Object maxTokens,
            Object stream
    ) {
        HashMap<String, Object> output = new HashMap<>();

        try {
            Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", input)
                ),
                "max_tokens", maxTokens,
                "stream", stream
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(configuration.getURL()))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body)
                    ))
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                output.put("success", response.body());
            } else {
                output.put("failure", response.body());
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            output.put("failure", e);
        } catch (Exception e) {
            output.put("failure", e);
        }

        return output;
    }

    // General LLM request
    public HashMap<String, Object> getResponseFromLLM(String input) {
        return sendRequest(
                configuration.getModelName(),
                baseInput,
                input,
                configuration.max_token(),
                configuration.getStream()
        );
    }

    // Vision request
    public HashMap<String, Object> getResponseFromVision(
            String input,
            String imageUrl
    ) {
        return sendRequest(
                configuration.getVisionModelName(),
                "You are an image analysis assistant.",
                List.of(
                    Map.of("type", "text", "text", input),
                    Map.of("type", "image_url",
                            "image_url", Map.of("url", imageUrl))
                ),
                configuration.max_token(),
                configuration.getStream()
        );
    }
}

