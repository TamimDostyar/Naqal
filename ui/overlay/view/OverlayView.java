package overlay.view;

import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import overlay.model.OverlayModel;

/** The popup content. Window and request actions are wired by the controllers. */
public final class OverlayView extends VBox {
    public static final Image APP_ICON = new Image(OverlayView.class.getResource("wizard.png").toExternalForm());

    private final VBox body = new VBox();
    private final VBox workspace;
    private final HeaderView header;
    private final ComposerView composer;
    private final AnswerView answer = new AnswerView();
    private final Button capture = new IconButton("Capture the entire target display and ask the configured models",
            "M0 5 H4 L6 2 H12 L14 5 H18 V16 H0 Z M12 10 A3 3 0 1 1 6 10 A3 3 0 1 1 12 10");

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
        settings.opacityPercent().addListener((property, old, value) -> tint(value.doubleValue()));
        tint(settings.opacityPercent().get());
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

    public void showOnboarding(OnboardingView card) {
        body.getChildren().setAll(card);
        header.clearButton().setDisable(true);
    }

    public void showWorkspace() {
        body.getChildren().setAll(workspace);
        header.clearButton().setDisable(false);
    }

    private void render(OverlayModel model) {
        switch (model.phaseProperty().get()) {
            case IDLE -> answer.setAnswer(model.answerProperty().get());
            case READING -> answer.setStatus("Reading screen…");
            case THINKING -> answer.setStatus("Thinking…");
            case CAPTURING -> { /* Keep the panel size stable while it is transparent. */ }
        }
    }

    private void tint(double percent) {
        setStyle("-fx-background-color: rgba(15, 20, 30, " + percent / 100 + ");");
    }

    public HeaderView header() { return header; }
    public ComposerView composer() { return composer; }
    public Button captureButton() { return capture; }
}
