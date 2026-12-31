package overlay.service;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import overlay.platform.CaptureService.Line;

/** Prefer a clear question block over unrelated menu, sidebar and footer text. */
final class ScreenQuestions {
    private static final Pattern QUESTION = Pattern.compile(
            "(?iu)[?？]|^\\s*(?:question\\s+\\d+|solve|calculate|rewrite|simplify|find|evaluate|determine)\\b");
    private static final Pattern CODE = Pattern.compile(
            "(?i)\\b(?:class Solution|def \\w+\\(|constraints:|given\\b.*\\breturn)");
    private static final Pattern CHOICE = Pattern.compile("(?i)^\\s*[A-H][.):]\\s*");

    static List<Line> focus(List<Line> lines) {
        if (lines.isEmpty() || lines.size() > 500) return lines;
        // Programming exercises often put the method and statement in separate columns.
        if (lines.stream().anyMatch(line -> CODE.matcher(line.text()).find())) return lines;
        var prompts = lines.stream().filter(line -> line.text().strip().length() >= 4
                && QUESTION.matcher(line.text()).find()).toList();
        if (prompts.isEmpty()) return lines;
        Line anchor = prompts.stream().max(Comparator.comparingDouble(Line::height)).orElseThrow();
        if (anchor.height() <= 0 || anchor.confidence() < .85) return lines;
        var column = lines.stream().filter(line -> Math.abs(line.x() - anchor.x()) < .15
                || line.x() < anchor.x() + anchor.width() && line.x() + line.width() > anchor.x())
                .sorted(Comparator.comparingDouble(Line::y)).toList();
        int first = column.indexOf(anchor), last = first;
        while (first > 0 && adjacent(column.get(first - 1), column.get(first))) first--;
        while (last + 1 < column.size() && adjacent(column.get(last), column.get(last + 1))) last++;
        var block = column.subList(first, last + 1);
        // Preserve separate questions and ambiguous layouts for the full-screen path.
        if (!AnswerService.reliable(block) || !block.containsAll(prompts)) return lines;
        for (var line : lines) {
            if (block.contains(line)) continue;
            if (CHOICE.matcher(line.text()).find()) return lines;
            // A parallel column in the same type size may be a table or part of the problem.
            if (line.height() >= .9 * anchor.height() && line.y() < block.get(block.size() - 1).y() + anchor.height()
                    && line.y() + line.height() > block.get(0).y()) return lines;
        }
        return block;
    }

    private static boolean adjacent(Line a, Line b) {
        return b.y() - a.y() - a.height() <= 3 * Math.max(a.height(), b.height());
    }

    private ScreenQuestions() {}
}
