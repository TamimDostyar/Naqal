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
    /** Request lifecycle phases rendered by the overlay. */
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

    /**
     * Creates overlay state for a model and initial Dock visibility.
     *
     * @param modelName display name of the configured text model
     * @param showDock whether the application should appear in the macOS Dock
     */
    public OverlayModel(String modelName, boolean showDock) {
        this.modelName = modelName;
        this.showDock.set(showDock);
    }

    /** @return the configured model display name */
    public String modelName() { return modelName; }
    /** @return the editable question draft property */
    public StringProperty promptProperty() { return prompt; }
    /** @return the answer text property */
    public ReadOnlyStringProperty answerProperty() { return answer.getReadOnlyProperty(); }
    /** @return the current request lifecycle phase property */
    public ReadOnlyObjectProperty<Phase> phaseProperty() { return phase.getReadOnlyProperty(); }
    /** @return whether a request is currently active */
    public BooleanBinding busyProperty() { return busy; }
    /** @return whether the overlay is reading or generating */
    public BooleanBinding workingProperty() { return working; }
    /** @return the dark-mode setting property */
    public BooleanProperty darkModeProperty() { return darkMode; }
    /** @return the compact-header collapsed property */
    public BooleanProperty collapsedProperty() { return collapsed; }
    /** @return the macOS Dock visibility property */
    public BooleanProperty showDockProperty() { return showDock; }
    /** @return the macOS capture-exclusion setting property */
    public BooleanProperty limitCaptureProperty() { return limitCapture; }
    /** @return descriptive text for the capture-exclusion setting */
    public StringProperty captureNoticeProperty() { return captureNotice; }

    /** Return the submitted draft, or an empty string when submission is unavailable. */
    public String startQuestion() {
        String question = prompt.get().strip();
        if (busy.get() || question.isEmpty()) return "";
        phase.set(Phase.THINKING);
        return question;
    }

    /** Moves the model to capture state if no request is busy.
     * @return {@code true} if capture started
     */
    public boolean startCapture() {
        if (busy.get()) return false;
        phase.set(Phase.CAPTURING);
        return true;
    }

    /** Moves the request from capture to screen-reading state. */
    public void reading() {
        if (phase.get() == Phase.CAPTURING) phase.set(Phase.READING);
    }

    /** Moves a screen-reading request to text-generation state. */
    public void transcribed() {
        if (phase.get() == Phase.READING) phase.set(Phase.THINKING);
    }

    /** Stores a final response and returns the model to idle state.
     * @param result answer or failure text
     */
    public void finish(String result) {
        answer.set(result);
        phase.set(Phase.IDLE);
    }

    /** Clears the question and answer and returns the model to idle state. */
    public void clear() {
        prompt.set("");
        finish("");
    }
}
