package overlay.view;

import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/** Inline formatting for prose only. Code blocks bypass this parser. */
final class AnswerMarkdown {
    private static final Pattern INLINE = Pattern.compile(
            "`([^`]+)`|\\*\\*(.+?)\\*\\*|(?<!\\w)__(.+?)__(?!\\w)|(?<!\\S)\\*([^*]+)\\*(?!\\w)");
    private static final Pattern HEADING = Pattern.compile("^ {0,3}#{1,6}\\h+");

    /**
     * Renders a small Markdown subset by emitting styled text tokens.
     *
     * @param source prose to parse
     * @param emit callback receiving text and style name
     */
    static void render(String source, BiConsumer<String, String> emit) {
        boolean first = true;
        for (String line : source.split("\\n")) {
            if (!first) emit.accept("\n", "body-text");
            first = false;
            var heading = HEADING.matcher(line);
            boolean title = heading.find();
            String style = title ? "heading" : "body-text";
            String text = title ? line.substring(heading.end())
                    : line.replaceFirst("^(\\h*)[-*+]\\h+", "$1• ");
            var tokens = INLINE.matcher(text);
            int offset = 0;
            while (tokens.find()) {
                if (offset < tokens.start()) emit.accept(text.substring(offset, tokens.start()), style);
                if (tokens.group(1) != null) emit.accept(tokens.group(1), "inline-code");
                else if (tokens.group(4) != null) emit.accept(tokens.group(4), "emphasis");
                else emit.accept(tokens.group(2) != null ? tokens.group(2) : tokens.group(3),
                        title ? "heading" : "strong");
                offset = tokens.end();
            }
            if (offset < text.length()) emit.accept(text.substring(offset), style);
        }
    }
}
