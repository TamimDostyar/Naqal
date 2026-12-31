package overlay.view;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import overlay.model.OverlayModel;

public final class ComposerView extends HBox {
    private final TextArea prompt = new TextArea();
    private final Button send = new IconButton("Send question", "M1 8 L8 1 L15 8 M8 1 V16");
    private final Button stop = new IconButton("Stop request", "M1 1 H12 V12 H1 Z");
    private boolean composing;

    ComposerView(OverlayModel model) {
        super(6);
        setId("composer");
        setAlignment(Pos.CENTER_LEFT);
        prompt.setPromptText("Ask Naqal anything…");
        prompt.setAccessibleText("Question. Enter to send, Shift Enter for a new line.");
        prompt.setWrapText(true);
        prompt.setPrefRowCount(2);
        prompt.setMinHeight(54);
        prompt.setMinWidth(0);
        prompt.textProperty().bindBidirectional(model.promptProperty());
        model.editing.addListener((p, old, focused) ->
                pseudoClassStateChanged(PseudoClass.getPseudoClass("editing"), focused));
        prompt.addEventFilter(InputMethodEvent.INPUT_METHOD_TEXT_CHANGED,
                event -> composing = !event.getComposed().isEmpty());
        prompt.focusedProperty().addListener((p, old, focused) -> { if (!focused) composing = false; });
        prompt.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (composing || event.getCode() != KeyCode.ENTER) return;
            event.consume();
            if (event.isShiftDown()) prompt.replaceSelection("\n");
            else if (!model.busyProperty().get()) send.fire();
        });
        HBox.setHgrow(prompt, Priority.ALWAYS);
        send.setId("send");
        send.disableProperty().bind(prompt.textProperty().map(String::isBlank));
        send.visibleProperty().bind(model.busyProperty().not());
        send.managedProperty().bind(send.visibleProperty());
        stop.visibleProperty().bind(model.busyProperty());
        stop.managedProperty().bind(stop.visibleProperty());
        stop.setId("stop");
        stop.setText("Stop");
        getChildren().addAll(prompt, send, stop);
    }

    public boolean composing() { return composing; }
    public TextArea prompt() { return prompt; }
    public Button sendButton() { return send; }
    public Button stopButton() { return stop; }
}
