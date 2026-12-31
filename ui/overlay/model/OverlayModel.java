package overlay.model;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** State shared by the overlay controls and their controllers. */
public final class OverlayModel {
    public enum Phase { IDLE, CAPTURING, READING, THINKING }

    private final String modelName;
    private final StringProperty prompt = new SimpleStringProperty("");
    private final ReadOnlyStringWrapper answer = new ReadOnlyStringWrapper("");
    private final ReadOnlyObjectWrapper<Phase> phase = new ReadOnlyObjectWrapper<>(Phase.IDLE);
    private final BooleanBinding busy = phase.isNotEqualTo(Phase.IDLE);
    private final BooleanProperty darkMode = new SimpleBooleanProperty();
    private final BooleanBinding working = phase.isEqualTo(Phase.READING).or(phase.isEqualTo(Phase.THINKING));
    private final BooleanProperty collapsed = new SimpleBooleanProperty();
    private final BooleanProperty showDock = new SimpleBooleanProperty();
    private final BooleanProperty limitCapture = new SimpleBooleanProperty(true);
    private final StringProperty captureNotice = new SimpleStringProperty("");

    public OverlayModel(String modelName, boolean showDock) {
        this.modelName = modelName;
        this.showDock.set(showDock);
    }

    public String modelName() { return modelName; }
    public StringProperty promptProperty() { return prompt; }
    public ReadOnlyStringProperty answerProperty() { return answer.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Phase> phaseProperty() { return phase.getReadOnlyProperty(); }
    public BooleanBinding busyProperty() { return busy; }
    public BooleanBinding workingProperty() { return working; }
    public BooleanProperty darkModeProperty() { return darkMode; }
    public BooleanProperty collapsedProperty() { return collapsed; }
    public BooleanProperty showDockProperty() { return showDock; }
    public BooleanProperty limitCaptureProperty() { return limitCapture; }
    public StringProperty captureNoticeProperty() { return captureNotice; }

    /** Return the submitted draft, or an empty string when submission is unavailable. */
    public String startQuestion() {
        String question = prompt.get().strip();
        if (busy.get() || question.isEmpty()) return "";
        phase.set(Phase.THINKING);
        return question;
    }

    public boolean startCapture() {
        if (busy.get()) return false;
        phase.set(Phase.CAPTURING);
        return true;
    }

    public void reading() {
        if (phase.get() == Phase.CAPTURING) phase.set(Phase.READING);
    }

    public void transcribed() {
        if (phase.get() == Phase.READING) phase.set(Phase.THINKING);
    }

    public void finish(String result) {
        answer.set(result);
        phase.set(Phase.IDLE);
    }

    public void clear() {
        prompt.set("");
        finish("");
    }
}
