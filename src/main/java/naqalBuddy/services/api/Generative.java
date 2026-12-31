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
        return mergeVisionWithLLM(input, imageUrl, () -> {});
    }

    public HashMap<String, String> mergeVisionWithLLM(String input, String imageUrl, Runnable onTranscribed) {
        HashMap<String, String> output = new HashMap<>();

        try {
            HashMap<String, Object> visionResponse =
                    baseReq.getResponseFromVision("Transcribe the task, including any starter code. Do not answer.", imageUrl);

            if (visionResponse.containsKey("failure")) {
                output.put(
                        "failure",
                        "Vision model: " + visionResponse.get("failure")
                );
                return output;
            }

            String visionContent = cleanTranscript(visionResponse.get("success").toString());
            if (visionContent.isBlank() || visionContent.equals("NO_QUESTION")) {
                output.put("failure", "No readable question");
                return output;
            }
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            onTranscribed.run();
            boolean coding = CodingTask.matches(visionContent);
            QuizQuestion quiz = coding ? null : QuizQuestion.parse(visionContent);
            String prompt = coding ? CodingTask.prompt(visionContent) : input + "\n\n" + visionContent;
            var llmResponse = quiz == null
                    ? baseReq.getResponseFromLLM(prompt)
                    : baseReq.chooseAnswer(quiz.prompt());

            if (llmResponse.containsKey("failure")) {
                output.put(
                        "failure",
                        "Text model: " + llmResponse.get("failure")
                );
                return output;
            }
            String reply = llmResponse.get("success").toString();
            String answer = quiz == null ? reply : quiz.answer(reply);
            if (answer == null || (repeatedIcons(answer) && !visionContent.contains("<svg"))) {
                output.put("failure", "Invalid answer");
                return output;
            }
            output.put("vision", visionContent);
            output.put("success", answer);

        } catch (Exception e) {
            output.put("failure", e.toString());
        }

        return output;
    }

    static String cleanTranscript(String text) {
        int end = text.lastIndexOf("</think>");
        if (end >= 0) text = text.substring(end + 8);
        if (repeatedIcons(text)) {
            int lastIcon = text.lastIndexOf("</svg>");
            String tail = text.substring(lastIcon + 6);
            if (QuizQuestion.parse(tail) != null) return tail.strip();
            if (text.contains("tabs-tab") && !text.contains("```")) return "";
        }
        return text.strip();
    }

    private static boolean repeatedIcons(String text) {
        return text.contains("<path ") && text.indexOf("</svg>") != text.lastIndexOf("</svg>")
                && text.indexOf("tab-icon") != text.lastIndexOf("tab-icon");
    }
}
