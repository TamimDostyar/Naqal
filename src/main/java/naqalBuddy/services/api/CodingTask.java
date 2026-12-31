package naqalBuddy.services.api;

import java.util.regex.Pattern;

/** Distinguish programming exercises from quizzes, even when OCR mislabels sample cases. */
final class CodingTask {
    private static final Pattern STARTER = Pattern.compile(
            "(?im)^\\h*(?:def \\w+\\(self\\b|(?:public |private )?class Solution\\b)");
    private static final Pattern EXAMPLES = Pattern.compile("(?is)\\binput\\s*:.*?\\boutput\\s*:");
    private static final Pattern TASK = Pattern.compile(
            "(?is)\\bgiven\\b.*?\\breturn\\b|\\bconstraints\\s*:|\\bimplement (?:a |the )?(?:function|method)\\b");

    static boolean matches(String transcript) {
        return STARTER.matcher(transcript).find()
                || (EXAMPLES.matcher(transcript).find() && TASK.matcher(transcript).find());
    }

    static String prompt(String transcript) {
        String task = transcript.replaceAll("(?im)^\\h*\\*{0,2}(?:choices|options):\\*{0,2}\\h*$", "Examples:");
        return """
                Implement the programming problem below. Input/output pairs are examples, never answer choices.
                Keep the exact class, method name, parameters and return type from the starter code.
                Follow the constraints and include required imports. Use Python if no language is shown.
                Return only the complete solution in one fenced code block with a language tag.
                Do not repeat the question, list choices, or print the sample outputs.

                """ + task;
    }
}
