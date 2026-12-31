package overlay.model;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.*;

/** Request, presentation, and editing lifecycles are independent. Mutate on the FX thread. */
public final class OverlayModel {
    public enum Phase { IDLE, CAPTURING, READING, GENERATING, STREAMING, CANCELLING, ERROR }
    public enum Presentation { NORMAL, HIDDEN, SECONDARY }

    private final String modelName;
    private final StringProperty prompt = new SimpleStringProperty("");
    private final ReadOnlyStringWrapper answer = new ReadOnlyStringWrapper("");
    private final ReadOnlyObjectWrapper<Phase> phase = new ReadOnlyObjectWrapper<>(Phase.IDLE);
    private final BooleanBinding busy = phase.isNotEqualTo(Phase.IDLE).and(phase.isNotEqualTo(Phase.ERROR));
    private final BooleanProperty darkMode = new SimpleBooleanProperty();
    private final BooleanProperty collapsed = new SimpleBooleanProperty();
    private final BooleanProperty showDock = new SimpleBooleanProperty();
    public final ObjectProperty<Presentation> presentation = new SimpleObjectProperty<>(Presentation.NORMAL);
    public final StringProperty notice = new SimpleStringProperty("");
    public final StringProperty health = new SimpleStringProperty("Server unchecked");
    public final StringProperty partial = new SimpleStringProperty("");
    public final BooleanProperty editing = new SimpleBooleanProperty();
    public final BooleanProperty history = new SimpleBooleanProperty();

    public OverlayModel(String name, boolean dock) {
        modelName = name;
        showDock.set(dock);
    }

    public String modelName() { return modelName; }
    public StringProperty promptProperty() { return prompt; }
    public ReadOnlyStringProperty answerProperty() { return answer.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Phase> phaseProperty() { return phase.getReadOnlyProperty(); }
    public BooleanBinding busyProperty() { return busy; }
    public BooleanProperty darkModeProperty() { return darkMode; }
    public BooleanProperty collapsedProperty() { return collapsed; }
    public BooleanProperty showDockProperty() { return showDock; }
    public boolean hidden() { return presentation.get() == Presentation.HIDDEN; }

    public String startQuestion() {
        String question = prompt.get().strip();
        if (hidden() || busy.get() || question.isEmpty()) return "";
        notice.set("");
        phase.set(Phase.GENERATING);
        return question;
    }

    public boolean startCapture() {
        if (hidden() || busy.get()) return false;
        notice.set("");
        phase.set(Phase.CAPTURING);
        return true;
    }
    public void reading() { if (phase.get() == Phase.CAPTURING) phase.set(Phase.READING); }
    public void transcribed() { if (phase.get() == Phase.READING) phase.set(Phase.GENERATING); }
    public void stream(String text) {
        if (phase.get() == Phase.GENERATING || phase.get() == Phase.STREAMING) {
            phase.set(Phase.STREAMING);
            partial.set(text);
        }
    }
    public void cancelling() { if (busy.get()) phase.set(Phase.CANCELLING); }
    public void idle() { partial.set(""); phase.set(Phase.IDLE); }
    public void fail(String reason) { partial.set(""); notice.set(reason); phase.set(Phase.ERROR); }
    public void finish(String result) { answer.set(result); idle(); }
    public void clear() {
        prompt.set("");
        notice.set("");
        answer.set("");
        partial.set("");
        if (phase.get() != Phase.CANCELLING) idle();
    }
}
