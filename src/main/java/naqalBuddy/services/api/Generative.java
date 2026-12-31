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
        return mergeVisionWithLLM(input, imageUrl, onTranscribed, "");
    }

    /** Prefer a complete native transcription when an editor and problem are both visible. */
    public HashMap<String, String> mergeVisionWithLLM(String input, String imageUrl, Runnable onTranscribed,
                                                     String screenText) {
        HashMap<String, String> output = new HashMap<>();
        try {
            String visionContent = CodingTask.fromScreenText(screenText);
            if (visionContent.isEmpty()) {
                var visionResponse = baseReq.getResponseFromVision(
                        "Read the question pane first. Copy the task, definitions, examples and starter signature.",
                        imageUrl);
                if (visionResponse.containsKey("failure")) {
                    output.put("failure", "Vision model: " + visionResponse.get("failure"));
                    return output;
                }
                visionContent = cleanTranscript(visionResponse.get("success").toString());
                String combined = CodingTask.combine(screenText, visionContent);
                if (!combined.isEmpty()) visionContent = combined;
            }
            if (visionContent.isBlank() || visionContent.equals("NO_QUESTION")) {
                output.put("failure", "No readable question");
                return output;
            }
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (CodingTask.missingStatement(visionContent)) {
                output.put("failure", "Missing problem statement");
                return output;
            }
            onTranscribed.run();
            boolean coding = CodingTask.matches(visionContent);
            QuizQuestion quiz = coding ? null : QuizQuestion.parse(visionContent);
            HashMap<String, Object> llmResponse;
            if (coding) {
                llmResponse = solveCodingTask(visionContent);
            } else if (quiz != null) {
                llmResponse = baseReq.chooseAnswer(quiz.prompt());
            } else {
                llmResponse = baseReq.getResponseFromLLM(input + "\n\n" + visionContent);
            }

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

    private HashMap<String, Object> solveCodingTask(String transcript) throws InterruptedException {
        String prompt = CodingTask.prompt(transcript);
        var response = baseReq.solveCodingTask(prompt);
        if (response.get("success") instanceof String reply && CodingTask.needsRevision(transcript, reply)) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            response = baseReq.solveCodingTask(prompt + "\n\nWrite the entire implementation now. "
                    + "Include the original class and method signature. Test results alone are incomplete.");
            if (response.get("success") instanceof String retry && CodingTask.needsRevision(transcript, retry)) {
                response.remove("success");
                response.put("failure", "Incomplete implementation");
            }
        }
        return response;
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
