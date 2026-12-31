package overlay.view;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import overlay.model.OverlayModel;

/** Text question composer and active-request status row. */
public final class ComposerView extends HBox {
    private final TextField prompt = new TextField();
    private final Button send = new IconButton("Send question", "M1 8 L8 1 L15 8 M8 1 V16");
    private final Button stop = new IconButton("Stop request", "M1 1 H12 V12 H1 Z");

    ComposerView(OverlayModel model) {
        super(6);
        setId("composer");
        setAlignment(Pos.CENTER_LEFT);
        prompt.setPromptText("Ask Naqal anything…");
        prompt.setAccessibleText("Question");
        prompt.textProperty().bindBidirectional(model.promptProperty());
        prompt.focusedProperty().addListener((property, old, focused) ->
                pseudoClassStateChanged(PseudoClass.getPseudoClass("editing"), focused));
        HBox.setHgrow(prompt, Priority.ALWAYS);

        send.setId("send");
        send.disableProperty().bind(prompt.textProperty().map(String::isBlank));
        send.visibleProperty().bind(model.workingProperty().not());
        send.managedProperty().bind(send.visibleProperty());
        stop.visibleProperty().bind(model.workingProperty());
        stop.managedProperty().bind(stop.visibleProperty());
        stop.setId("stop");
        stop.setText("Stop");
        Label status = new Label();
        status.setId("request-status");
        status.textProperty().bind(model.phaseProperty().map(phase ->
                phase == OverlayModel.Phase.THINKING ? "Thinking…" : "Reading screen…"));
        status.visibleProperty().bind(model.workingProperty());
        status.managedProperty().bind(status.visibleProperty());
        status.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(status, Priority.ALWAYS);
        prompt.visibleProperty().bind(model.workingProperty().not());
        prompt.managedProperty().bind(prompt.visibleProperty());
        getChildren().addAll(prompt, send, status, stop);
    }

    /** @return the question text field */
    public TextField prompt() { return prompt; }
    /** @return the send-question button */
    public Button sendButton() { return send; }
    /** @return the request-cancellation button */
    public Button stopButton() { return stop; }
}
