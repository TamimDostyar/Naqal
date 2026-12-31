package overlay.view;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;
import overlay.platform.MacBridge;

/** Tokenization happens on the request worker. Plain view provides native selection. */
public final class AnswerView extends VBox {
    private static final Pattern FENCE = Pattern.compile(
            "(?ms)^ {0,3}(```|~~~)([^\\n]*)\\n(.*?)(?:^ {0,3}\\1[ \\t]*$|\\z)");
    private static final Pattern RAW = Pattern.compile(
            "^\\s*(?:def |class |public |private |function |const |let |import |from \\S+ import |#include|package |SELECT |print\\(|console\\.|[\\w.]+\\s*=(?!=))");
    record Span(String text, String style) {}
    record Block(String source, String language, List<Span> spans) {}
    public record Result(String text, List<Block> blocks) {}

    private final VBox blocks = new VBox(9);
    private final ScrollPane scroll = new ScrollPane(blocks);
    private final TextArea plain = new TextArea() {
        @Override public void copy() {
            if (!getSelectedText().isEmpty()) AnswerView.this.copy(copy, getSelectedText());
        }
    };
    private final ToggleButton select = new ToggleButton("Select text");
    public final ToggleButton expand = new ToggleButton("Expand");
    private final Button copy = new Button("Copy all");
    private final CheckBox privateCopy;
    private String current = "";

    public static Result parse(String text) {
        var result = new ArrayList<Block>();
        if (text.length() > 16000) return new Result(text, List.of());
        String value = text.replace("\r\n", "\n");
        var matcher = FENCE.matcher(value);
        int start = 0;
        while (matcher.find()) {
            add(result, value.substring(start, matcher.start()).strip(), null);
            add(result, matcher.group(3).replaceFirst("\\n\\z", ""), matcher.group(2).strip().split("\\s+")[0]);
            start = matcher.end();
            if (result.size() > 32) return new Result(text, List.of());
        }
        add(result, value.substring(start).strip(), start == 0 && RAW.matcher(value).find() ? "" : null);
        if (result.stream().mapToInt(b -> b.spans.size()).sum() > 900) return new Result(text, List.of());
        return new Result(text, result);
    }

    private static void add(List<Block> blocks, String value, String language) {
        if (value.isBlank()) return;
        var spans = new ArrayList<Span>();
        if (language == null) AnswerMarkdown.render(value, (token, style) -> spans.add(new Span(token, style)));
        else Syntax.highlight(value, (token, style) -> spans.add(new Span(token, style)));
        blocks.add(new Block(value, language, spans));
    }

    AnswerView(CheckBox privateCopy) {
        this.privateCopy = privateCopy;
        setSpacing(5);
        scroll.getStyleClass().add("answer");
        scroll.setFitToWidth(true);
        scroll.setAccessibleText("Formatted answer");
        plain.setEditable(false);
        plain.setWrapText(true);
        plain.setAccessibleText("Selectable answer");
        plain.setMinHeight(60);
        scroll.setMinHeight(60);
        plain.visibleProperty().bind(select.selectedProperty());
        scroll.visibleProperty().bind(select.selectedProperty().not());
        scroll.managedProperty().bind(scroll.visibleProperty());
        plain.managedProperty().bind(plain.visibleProperty());
        expand.getStyleClass().add("answer-toggle");
        select.getStyleClass().add("answer-toggle");
        copy.getStyleClass().add("copy");
        copy.setOnAction(e -> copyAll());
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        getChildren().addAll(new HBox(6, expand, select, spacer, copy), scroll, plain);
        managedProperty().bind(visibleProperty());
        expand.selectedProperty().addListener(o -> resizeAnswer());
        setVisible(false);
    }

    private void resizeAnswer() {
        int height = expand.isSelected() ? 360 : 160;
        scroll.setPrefViewportHeight(height);
        plain.setPrefHeight(height);
        expand.setText(expand.isSelected() ? "Compact" : "Expand");
    }

    public void show(Result result) {
        blocks.getChildren().clear();
        current = result.text;
        setVisible(!current.isEmpty());
        plain.setText(current);
        plain.positionCaret(0);
        select.setDisable(result.blocks.isEmpty());
        select.setSelected(result.blocks.isEmpty());
        for (Block block : result.blocks) {
            var flow = new TextFlow();
            flow.setLineSpacing(3);
            flow.setMinWidth(0);
            for (Span span : block.spans) {
                Text node = new Text(span.text);
                if (block.language != null) node.getStyleClass().add("token");
                node.getStyleClass().add(span.style);
                flow.getChildren().add(node);
            }
            if (block.language == null) {
                flow.getStyleClass().add("prose");
                blocks.getChildren().add(flow);
            } else {
                flow.setStyle("-fx-font-family: Monospaced; -fx-font-size: 13px;");
                flow.setMinWidth(Region.USE_PREF_SIZE);
                var horizontal = new ScrollPane(flow);
                horizontal.getStyleClass().add("answer");
                horizontal.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                horizontal.setMinWidth(0);
                var button = new Button("Copy code");
                button.getStyleClass().add("copy");
                button.setOnAction(e -> copy(button, block.source));
                var header = new HBox(9, new Label(block.language.isEmpty() ? "Code" : block.language), button);
                header.setAlignment(Pos.CENTER_LEFT);
                var card = new VBox(5, header, horizontal);
                card.getStyleClass().add("code");
                card.setMinWidth(0);
                blocks.getChildren().add(card);
            }
        }
        resizeAnswer();
        scroll.setVvalue(0);
    }

    public void copyAll() { if (!current.isEmpty()) copy(copy, current); }
    private void copy(Button button, String value) {
        boolean ok;
        try {
            if (privateCopy.isSelected()) ok = MacBridge.copy(value);
            else {
                var data = new ClipboardContent();
                data.putString(value);
                ok = Clipboard.getSystemClipboard().setContent(data);
            }
        } catch (RuntimeException | LinkageError e) { ok = false; }
        button.setText(ok ? "Copied" : "Retry");
        var reset = new PauseTransition(Duration.seconds(1.5));
        reset.setOnFinished(e -> button.setText(button == copy ? "Copy all" : "Copy code"));
        reset.play();
    }
}
