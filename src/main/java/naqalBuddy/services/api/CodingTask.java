package naqalBuddy.services.api;

import java.util.regex.Pattern;

/** Distinguish programming exercises from quizzes, even when OCR mislabels sample cases. */
final class CodingTask {
    static final String INSTRUCTIONS = """
            You are implementing ONE programming task. Return one complete working solution
            in a single fenced code block with the language tag. Use the provided language,
            class, method name, parameters and return type. Default to Python if unspecified.
            Implement every rule in the problem definition, including any input normalization.
            Existing editor code may have failed. Solve from the specification, checking the
            implementation against all examples. Include imports. Output only the source code
            inside the fence. Never list individual test results or repeat the prompt.
            """;
    private static final Pattern PYTHON_METHOD = Pattern.compile("\\bdef\\s+(\\w+)\\s*\\(");
    private static final Pattern QUIZ_REPLY = Pattern.compile(
            "(?im)^\\h*\\**(?:question\\h*\\d+\\h*:\\**\\h*)?(?:true|false)\\b");
    private static final Pattern STARTER = Pattern.compile(
            "(?im)^\\h*(?:def \\w+\\(self\\b|(?:public |private )?class Solution\\b)");
    private static final Pattern EXAMPLES = Pattern.compile("(?is)\\binput\\s*:.*?\\boutput\\s*:");
    private static final Pattern TASK = Pattern.compile(
            "(?is)\\bgiven\\b.*?\\breturn\\b|\\bconstraints\\s*:|\\bimplement (?:a |the )?(?:function|method)\\b");

    private static final Pattern SIGNATURE = Pattern.compile(
            "\\bdef\\s+(\\w+)\\s*\\(\\s*self\\b[^()]{0,300}\\)\\s*(?:->\\s*[\\w.\\[\\], ]+)?\\h*:");
    private static final Pattern DESCRIPTION = Pattern.compile("(?im)^\\h*given\\b");
    private static final Pattern SOLUTION = Pattern.compile("(?i)\\bclass\\s+Solution\\s*:");
    private static final Pattern EDITOR = Pattern.compile(
            "(?im)^\\h*(?:\\d+\\h+)?(?:class\\s+Solution|def |Solution 1|Wrong Answer|Test Case|Topics\\b|Python\\d?\\h*$)");

    static String fromScreenText(String screen) {
        return combine(screen, "");
    }

    /** Recover a split editor signature without treating a failed submission as the question. */
    static String combine(String screen, String vision) {
        String problem = description(screen);
        if (problem.isEmpty()) problem = description(vision);
        if (problem.isEmpty()) return "";
        String signature = signature(screen);
        if (signature.isEmpty()) signature = signature(vision);
        if (signature.isEmpty()) return "";
        return problem + "\n\nclass Solution:\n    " + signature;
    }

    private static String description(String text) {
        var start = DESCRIPTION.matcher(text);
        if (!start.find()) return "";
        String problem = EDITOR.split(text.substring(start.start()), 2)[0].strip();
        return TASK.matcher(problem).find() ? problem : "";
    }

    private static String signature(String text) {
        if (!SOLUTION.matcher(text).find()) return "";
        var method = SIGNATURE.matcher(text.replace("→", "->").replaceAll("-\\h+>", "->"));
        if (!method.find()) return "";
        String header = method.group().replaceAll("\\s+", " ");
        if (header.contains("return ") || header.contains("==")) return "";
        return header;
    }

    static boolean matches(String transcript) {
        return transcript.contains("CODING TASK") || STARTER.matcher(transcript).find()
                || (EXAMPLES.matcher(transcript).find() && TASK.matcher(transcript).find());
    }

    static boolean missingStatement(String transcript) {
        return STARTER.matcher(transcript).find() && !TASK.matcher(transcript).find()
                && !EXAMPLES.matcher(transcript).find();
    }

    /** Reject obvious format failures without executing model-generated code. */
    static boolean needsRevision(String transcript, String reply) {
        if (reply.isBlank() || QUIZ_REPLY.matcher(reply).find()) return true;
        if (reply.matches("(?s).*\\bfilter\\(\\s*str\\s*,.*") && transcript.contains("alphanumeric")) return true;
        var method = PYTHON_METHOD.matcher(transcript);
        if (!method.find()) return false;
        if (!Pattern.compile("\\bdef\\s+" + Pattern.quote(method.group(1)) + "\\s*\\(").matcher(reply).find()) {
            return true;
        }
        return transcript.contains("class Solution:") && !reply.contains("class Solution:");
    }

    static String prompt(String transcript) {
        String task = transcript.replaceAll("(?im)^\\h*\\*{0,2}(?:choices|options):\\*{0,2}\\h*$", "Examples:");
        String rules = task.toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s-]", "");
        boolean ignoreCase = rules.contains("caseinsensitive");
        if (rules.contains("nonalphanumeric") && rules.contains("ignore") && PYTHON_METHOD.matcher(task).find()) {
            String character = ignoreCase ? "c.lower()" : "c";
            task += "\nRequired preprocessing in Python: cleaned = ''.join(" + character
                    + " for c in text if c.isalnum()). Replace text with your string parameter. "
                    + "Use cleaned for all comparisons. Keep the class and def line exactly as given.";
        } else if (ignoreCase) {
            task += "\nNormalize case before comparing.";
        }
        // Keep the Python header and discard the failed attempt.
        return task.replaceAll("(?m)^(\\h*def\\h+\\w+\\([^\\n]*\\)[^\\n]*:)[ \\t]*\\n(?:[ \\t]+[^\\n]+\\n?)+", "$1\n").strip();
    }
}
