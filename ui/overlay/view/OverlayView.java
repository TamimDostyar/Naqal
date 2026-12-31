package overlay.view;

import java.util.List;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import overlay.model.OverlayModel;

/** The popup content. Window and request actions are wired by the controllers. */
public final class OverlayView extends VBox {
    private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");
    public static final Image APP_ICON = new Image(OverlayView.class.getResource("wizard.png").toExternalForm());

    private final VBox body = new VBox();
    private final VBox workspace;
    private final HeaderView header;
    private final ComposerView composer;
    private final AnswerView answer = new AnswerView();
    private final Button capture = new IconButton("Capture the entire target display and ask the configured models",
            "M0 5 H4 L6 2 H12 L14 5 H18 V16 H0 Z M12 10 A3 3 0 1 1 6 10 A3 3 0 1 1 12 10");

    /**
     * Creates the complete overlay workspace.
     *
     * @param model shared overlay state
     * @param mac whether macOS-specific controls should be included
     */
    public OverlayView(OverlayModel model, boolean mac) {
        super(12);
        getStyleClass().add("overlay");
        getStylesheets().add(OverlayView.class.getResource("overlay.css").toExternalForm());
        setPrefWidth(470);

        header = new HeaderView(model, mac);
        composer = new ComposerView(model);
        capture.setId("capture");
        capture.setText("Answer screen");
        capture.setMaxWidth(Double.MAX_VALUE);
        disableProperty().bind(model.phaseProperty().isEqualTo(OverlayModel.Phase.CAPTURING));
        capture.disableProperty().bind(model.busyProperty());

        var settings = new SettingsView(model, mac);
        for (var control : List.of(capture, settings)) {
            control.visibleProperty().bind(model.workingProperty().not());
            control.managedProperty().bind(control.visibleProperty());
        }
        var opacity = settings.opacityPercent();
        var dark = model.darkModeProperty();
        opacity.addListener((property, old, value) -> tint(value.doubleValue(), dark.get()));
        dark.addListener((property, old, value) -> tint(opacity.get(), value));
        tint(opacity.get(), dark.get());
        workspace = new VBox(12, answer, capture, composer, settings);
        body.getChildren().add(workspace);
        body.visibleProperty().bind(model.collapsedProperty().not());
        body.managedProperty().bind(body.visibleProperty());
        getChildren().addAll(header, body);

        model.phaseProperty().addListener((property, old, phase) -> render(model));
        model.answerProperty().addListener((property, old, value) -> {
            if (!model.busyProperty().get()) answer.setAnswer(value);
        });
        render(model);
    }

    /** Replaces the workspace body with the first-run onboarding card.
     * @param card onboarding view
     */
    public void showOnboarding(OnboardingView card) {
        body.getChildren().setAll(card);
        header.clearButton().setDisable(true);
    }

    /** Restores the normal answer, capture, composer, and settings workspace. */
    public void showWorkspace() {
        body.getChildren().setAll(workspace);
        header.clearButton().setDisable(false);
    }

    private void render(OverlayModel model) {
        switch (model.phaseProperty().get()) {
            case IDLE -> answer.setAnswer(model.answerProperty().get());
            case READING, THINKING -> answer.setAnswer("");
            case CAPTURING -> { /* Keep the panel size stable while it is transparent. */ }
        }
    }

    private void tint(double percent, boolean dark) {
        pseudoClassStateChanged(DARK, dark);
        double alpha = percent / 100;
        // Small labels need a little more backing as the desktop shows through.
        double frost = Math.max(0.18, (0.84 - alpha) / (1 - alpha));
        String start = dark ? "32, 47, 73" : "215, 230, 250";
        String end = dark ? "10, 16, 28" : "255, 255, 255";
        setStyle("-surface-start: rgba(" + start + ", " + alpha + ");"
                + "-surface-end: rgba(" + end + ", " + alpha + ");"
                + "-frost: rgba(" + end + ", " + frost + ");");
    }

    /** @return the overlay header */
    public HeaderView header() { return header; }
    /** @return the question composer */
    public ComposerView composer() { return composer; }
    /** @return the screen-answer button */
    public Button captureButton() { return capture; }
}
