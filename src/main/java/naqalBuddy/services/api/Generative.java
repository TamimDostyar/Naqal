package naqalBuddy.services.api;

import java.io.IOException;
import java.util.HashMap;

/**
 * Combines image analysis from the vision model with an answer from the text model.
 */
public class Generative extends GenerativeSetup {

    private final BaseReq baseReq;

    /**
     * Creates a generative service and initializes its model requirements and request client.
     *
     * @throws IOException if settings cannot be read or model setup cannot be initialized
     */
    public Generative() throws IOException {
        super();
        baseReq = new BaseReq();
    }

    /**
     * Analyzes an image, then uses that analysis and the question to produce a text answer.
     *
     * @param input the user's question about the image
     * @param imageUrl URL of the image to analyze
     * @return a map containing the final {@code success} answer and {@code vision} analysis,
     *         or a {@code failure} message if either model request fails
     */
    public HashMap<String, String> mergeVisionWithLLM(
            String input,
            String imageUrl
    ) {
        HashMap<String, String> output = new HashMap<>();

        try {
            HashMap<String, Object> visionResponse =
                    baseReq.getResponseFromVision(input, imageUrl);

            if (visionResponse.containsKey("failure")) {
                output.put(
                        "failure",
                        "Vision model: " + visionResponse.get("failure")
                );
                return output;
            }

            String visionContent =
                    visionResponse.get("success").toString();

            String combinedInput =
                    input + "\n\n"
                    + visionContent
                    + "\n\nReturn only the final answers. "
                    + "Follow the system output rules strictly.";

            HashMap<String, Object> llmResponse =
                    baseReq.getResponseFromLLM(combinedInput);

            if (llmResponse.containsKey("failure")) {
                output.put(
                        "failure",
                        "Text model: " + llmResponse.get("failure")
                );
                return output;
            }
            int end = visionContent.lastIndexOf("</think>");

            if (end != -1) {
                String cleaned = visionContent.substring(end + 8).trim();

                if (!cleaned.isEmpty()) {
                    visionContent = cleaned;
                }
            }
            output.put("vision", visionContent);
            output.put("success", llmResponse.get("success").toString());

        } catch (Exception e) {
            output.put("failure", e.toString());
        }

        return output;
    }
}