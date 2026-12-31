package overlay.view;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class SyntaxTest {
    @Test
    public void keepsWhitespaceAndDistinguishesStringsFromComments() {
        String source = "def greet():\n    return \"# hello\"  # comment\n";
        StringBuilder rendered = new StringBuilder();
        List<String> styles = new ArrayList<>();
        Syntax.highlight(source, (token, style) -> {
            rendered.append(token);
            if (!style.equals("plain")) styles.add(style);
        });
        assertEquals(source, rendered.toString());
        assertEquals(List.of("keyword", "function", "keyword", "string", "comment"), styles);
    }

    @Test
    public void preservesJavaPunctuationAndIndentation() {
        String source = "class Demo {\n\tint count = 42; // total\n}\n";
        StringBuilder rendered = new StringBuilder();
        Syntax.highlight(source, (token, style) -> rendered.append(token));
        assertEquals(source, rendered.toString());
    }
}
