package naqalBuddy.services.api;

import java.util.regex.Pattern;

/** Recognize one four-choice quiz card without treating a coding task as a quiz. */
record QuizQuestion(String number, String question, String[] choices) {
    private static final Pattern HEADER = Pattern.compile("(?i)\\bQuestion(?:\\s+(\\d+)(?:\\s+of\\s+\\d+)?\\b|\\s*:)");
    private static final Pattern END = Pattern.compile("(?i)Choose one answer|Next question|Press A[-–]D");
    private static final Pattern LETTER = Pattern.compile("(?i)^(?:question\\s+\\d+\\s*:\\s*|answer\\s*:\\s*)?([A-D])\\b");

    static QuizQuestion parse(String text) {
        var header = HEADER.matcher(text);
        String number = null;
        int start = 0;
        if (header.find()) {
            number = header.group(1);
            start = header.end();
            if (header.find()) return null;
        }
        String card = END.split(text.substring(start), 2)[0].replace("**", "").strip();
        if (card.contains("```") || card.contains("<svg")) return null;
        int end = card.lastIndexOf('?');
        if (end < 0) return null;
        String options = card.substring(end + 1).strip().replaceFirst("(?i)^(choices|options):\\s*", "");
        String[] choices = new String[4];
        for (int i = 0; i < 4; i++) {
            char letter = (char) ('A' + i);
            if (!options.startsWith(String.valueOf(letter))) return null;
            options = options.substring(1).replaceFirst("^[.):]", "").strip();
            int next = options.length();
            if (i < 3) {
                // OCR sometimes concatenates adjacent labels, e.g. "minutesBAbout".
                char label = (char) (letter + 1);
                var boundary = Pattern.compile("(?m)^\\h*" + label + "(?=[.):\\sA-Z0-9])").matcher(options);
                if (!boundary.find()) {
                    boundary = Pattern.compile(label + "(?=[.):\\sA-Z0-9])").matcher(options);
                    if (!boundary.find()) return null;
                }
                next = boundary.start();
            }
            choices[i] = options.substring(0, next).strip();
            if (choices[i].isBlank()) return null;
            options = options.substring(next).strip();
        }
        return new QuizQuestion(number, card.substring(0, end + 1), choices);
    }

    String prompt() {
        StringBuilder result = new StringBuilder(question);
        for (int i = 0; i < choices.length; i++) {
            result.append('\n').append((char) ('A' + i)).append(". ").append(choices[i]);
        }
        return result.toString();
    }

    String answer(String response) {
        var match = LETTER.matcher(response.replace("**", "").strip());
        if (!match.find()) return null;
        char letter = Character.toUpperCase(match.group(1).charAt(0));
        String prefix = number == null ? "" : "Question " + number + ": ";
        return prefix + letter + ". " + choices[letter - 'A'];
    }
}
