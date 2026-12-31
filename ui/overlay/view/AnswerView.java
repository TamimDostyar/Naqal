package overlay.view;

import java.util.regex.Pattern;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

/** Rendered answer area containing prose, code blocks, and copy controls. */
final class AnswerView extends ScrollPane {
    private static final String FONT = Font.getFamilies().contains("Menlo") ? "Menlo" : "Monospaced";
    private static final Pattern FENCE = Pattern.compile(
            "(?ms)^ {0,3}(```|~~~)([^\\n]*)\\n(.*?)(?:^ {0,3}\\1[ \\t]*$|\\z)");
    private static final Pattern RAW_CODE = Pattern.compile(
            "(?m)^\\s*(?:def |class |public |private |function |const |let |import |from \\S+ import |#include|package |SELECT |print\\(|console\\.|[\\w.]+\\s*=(?!=))");
    private final VBox blocks = new VBox(9);

    AnswerView() {
        setContent(blocks);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setFocusTraversable(false);
        setAccessibleText("Answer");
        getStyleClass().add("answer");
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    void setAnswer(String value) {
        blocks.getChildren().clear();
        setVisible(!value.isEmpty());
        if (value.isEmpty()) return;
        String text = value.replace("\r\n", "\n");
        var fences = FENCE.matcher(text);
        int start = 0;
        while (fences.find()) {
            prose(text.substring(start, fences.start()));
            String language = fences.group(2).strip().split("\\s+")[0];
            code(language, fences.group(3).replaceFirst("\\n\\z", ""));
            start = fences.end();
        }
        if (start == 0 && RAW_CODE.matcher(text).lookingAt()) code("", text);
        else prose(text.substring(start));
        resizeContent();
    }

    private void resizeContent() {
        applyCss();
        setPrefViewportHeight(Math.min(310, Math.ceil(blocks.prefHeight(415)) + 4));
        setVvalue(0);
    }

    private void prose(String value) {
        if (value.isBlank()) return;
        TextFlow label = new TextFlow();
        label.setLineSpacing(4);
        AnswerMarkdown.render(value.strip(), (content, style) -> {
            Text span = new Text(content);
            span.getStyleClass().add(style);
            if (style.equals("inline-code")) span.setStyle("-fx-font-family: " + FONT + ";");
            label.getChildren().add(span);
        });
        label.setMinWidth(0);
        label.getStyleClass().add("prose");
        Button copy = copyButton(value.strip());
        copy.setAccessibleText("Copy answer");
        HBox row = new HBox(6, label, copy);
        HBox.setHgrow(label, Priority.ALWAYS);
        label.setMaxWidth(Double.MAX_VALUE);
        blocks.getChildren().add(row);
    }

    private void code(String language, String source) {
        Label tag = new Label(language.isBlank() ? "Code" : language);
        tag.getStyleClass().add("language");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(8, tag, space, copyButton(source));
        header.setAlignment(Pos.CENTER_LEFT);
        TextFlow flow = new TextFlow();
        // Fit common method signatures without shrinking short snippets.
        int columns = source.lines().mapToInt(String::length).max().orElse(0);
        double size = columns > 46 ? 12.5 : 14;
        flow.setStyle("-fx-font-family: " + FONT + "; -fx-font-size: " + size + "px;");
        flow.setLineSpacing(4);
        flow.setMinWidth(0);
        Syntax.highlight(source, (token, style) -> {
            Text span = new Text(token);
            span.getStyleClass().addAll("token", style);
            flow.getChildren().add(span);
        });
        VBox card = new VBox(8, header, flow);
        card.getStyleClass().add("code");
        blocks.getChildren().add(card);
    }

    private static Button copyButton(String source) {
        Button copy = new Button("Copy");
        copy.getStyleClass().add("copy");
        copy.setFocusTraversable(false);
        copy.setAccessibleText("Copy code");
        var reset = new PauseTransition(Duration.seconds(1.5));
        reset.setOnFinished(event -> copy.setText("Copy"));
        copy.setOnAction(event -> {
            var content = new ClipboardContent();
            content.putString(source);
            copy.setText(Clipboard.getSystemClipboard().setContent(content) ? "Copied" : "Retry");
            reset.playFromStart();
        });
        return copy;
    }
}
