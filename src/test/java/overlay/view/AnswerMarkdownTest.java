package overlay.view;

import java.util.ArrayList;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnswerMarkdownTest {
    @Test
    public void formatsProseWithoutMutatingInlineCode() {
        var plain = new StringBuilder();
        var styles = new ArrayList<String>();
        AnswerMarkdown.render("### Solution\n- **Time:** `O(n)`\n- `a ** b` and snake_case", (text, style) -> {
            plain.append(text);
            styles.add(style);
        });
        assertEquals("Solution\n• Time: O(n)\n• a ** b and snake_case", plain.toString());
        assertTrue(styles.contains("heading"));
        assertTrue(styles.contains("strong"));
        assertTrue(styles.contains("inline-code"));
    }
}
