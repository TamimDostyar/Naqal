package overlay.view;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.animation.*;
import javafx.util.Duration;
import overlay.platform.MacBridge;
import javafx.css.PseudoClass;
import javafx.scene.image.Image;
import overlay.model.OverlayModel;

/** The floating window content. Window and request actions are wired by the controllers. */
public final class OverlayView extends VBox {
    private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");
    public static final Image APP_ICON = new Image(OverlayView.class.getResource("wizard.png").toExternalForm());

    private final VBox body = new VBox();
    private final VBox workspace;
    private final HeaderView header;
    private final ComposerView composer;
    public final AnswerView answer;
    public final SettingsView settings;
    public final Label message = new Label();
    public final ScrollPane content = new ScrollPane(body);
    private long started;
    private final Button capture = new IconButton("Answer screen",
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
        setPrefWidth(520);
        setMinWidth(420);

        header = new HeaderView(model, mac);
        composer = new ComposerView(model);
        capture.setId("capture");
        capture.setText("Answer screen");
        capture.setAccessibleHelp("Read the display containing Naqal and answer visible questions locally.");
        if (!MacBridge.available()) capture.setAccessibleHelp("Requires the macOS 14+ capture bridge.");
        capture.setMaxWidth(Double.MAX_VALUE);
        capture.disableProperty().bind(model.busyProperty().or(model.presentation.isEqualTo(
                OverlayModel.Presentation.HIDDEN)).or(new javafx.beans.property.SimpleBooleanProperty(!MacBridge.available())));
        settings = new SettingsView(model, mac);
        answer = new AnswerView(settings.privateCopy);
        var status = new Label();
        status.setId("request-status");
        status.visibleProperty().bind(model.busyProperty());
        status.managedProperty().bind(status.visibleProperty());
        Runnable update = () -> status.setText(switch (model.phaseProperty().get()) {
            case CAPTURING -> "Capturing and reading text";
            case READING -> "Reading screen";
            case GENERATING -> "Thinking";
            case STREAMING -> "Writing";
            case CANCELLING -> "Stopping";
            default -> "";
        } + " · " + (System.nanoTime() - started) / 1_000_000_000 + "s");
        Timeline timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> update.run()));
        timer.setCycleCount(Animation.INDEFINITE);
        model.busyProperty().addListener((p, old, busy) -> {
            if (busy) { started = System.nanoTime(); timer.playFromStart(); }
            else timer.stop();
        });
        model.phaseProperty().addListener(o -> update.run());
        message.textProperty().bind(model.notice);
        message.setWrapText(true);
        message.setMinWidth(0);
        message.visibleProperty().bind(model.notice.isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());
        TextArea streaming = new TextArea();
        streaming.setEditable(false);
        streaming.setContextMenu(new ContextMenu());
        streaming.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.isShortcutDown() && event.getCode() == javafx.scene.input.KeyCode.C
                    && settings.privateCopy.isSelected()) {
                event.consume();
                if (!streaming.getSelectedText().isEmpty()) MacBridge.copy(streaming.getSelectedText());
            }
        });
        streaming.setPrefRowCount(4);
        streaming.setWrapText(true);
        streaming.visibleProperty().bind(model.partial.isNotEmpty());
        streaming.managedProperty().bind(streaming.visibleProperty());
        model.partial.addListener((p, old, value) -> {
            if (value.startsWith(old)) streaming.appendText(value.substring(old.length()));
            else streaming.setText(value);
            streaming.positionCaret(value.length());
        });
        var opacity = settings.opacity.valueProperty();
        var dark = model.darkModeProperty();
        opacity.addListener((property, old, value) -> tint(value.doubleValue(), dark.get()));
        dark.addListener((property, old, value) -> tint(opacity.get(), value));
        tint(opacity.get(), dark.get());
        workspace = new VBox(9, message, answer, streaming, status, composer, capture, settings);
        body.getChildren().add(workspace);
        content.setFitToWidth(true);
        content.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        content.getStyleClass().add("answer");
        content.setMinHeight(0);
        content.visibleProperty().bind(model.collapsedProperty().not());
        content.managedProperty().bind(content.visibleProperty());
        content.prefViewportHeightProperty().bind(body.heightProperty());
        VBox.setVgrow(content, Priority.ALWAYS);
        getChildren().addAll(header, content);
        model.answerProperty().addListener((p, old, text) -> {
            if (text.isEmpty()) answer.show(AnswerView.parse(""));
        });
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
