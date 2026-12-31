package overlay.view;

import java.util.function.BiConsumer;
import java.util.regex.Pattern;

final class Syntax {
    private static final String[] STYLES = {"comment", "string", "keyword", "number", "function", "type"};
    private static final Pattern TOKENS = Pattern.compile(
            "(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/)"
            + "|(\"(?:\\\\.|[^\"\\\\\\n])*+\"|'(?:\\\\.|[^'\\\\\\n])*+'|`[^`]*`)"
            + "|\\b((?i:select|from|where|join|order|by|group|insert|into|values|update|limit)"
            + "|class|def|return|public|private|protected|static|final|void|int|double|boolean|float|long"
            + "|if|else|elif|for|while|in|of|as|is|and|or|not|new|this|self|super|extends|implements"
            + "|import|package|export|function|const|let|var|async|await|try|except|catch|finally|throw"
            + "|true|false|null|True|False|None|break|continue|switch|case|yield|with|lambda|fn|struct)\\b"
            + "|\\b(0x[\\da-fA-F]+|\\d+(?:\\.\\d+)?)\\b"
            + "|\\b([a-zA-Z_]\\w*)(?=\\s*\\()|\\b([A-Z]\\w*)\\b");

    /**
     * Highlights source text by emitting plain and language-token styles.
     *
     * @param source source code to tokenize
     * @param emit callback receiving a token and style name
     */
    static void highlight(String source, BiConsumer<String, String> emit) {
        var match = TOKENS.matcher(source);
        int offset = 0;
        while (match.find()) {
            if (offset < match.start()) emit.accept(source.substring(offset, match.start()), "plain");
            for (int i = 1; i <= match.groupCount(); i++) {
                if (match.start(i) >= 0) {
                    emit.accept(match.group(), STYLES[i - 1]);
                    break;
                }
            }
            offset = match.end();
        }
        if (offset < source.length()) emit.accept(source.substring(offset), "plain");
    }
}
