package overlay.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** First-run card inside the existing overlay. */
public final class OnboardingView extends VBox {
    private final Label title = new Label("Welcome to Naqal");
    private final Label detail = new Label();
    private final Button test = new Button("Test system and requirements");
    private final Button skip = new Button("Not now");
    private final ProgressIndicator progress = new ProgressIndicator();

    public OnboardingView(boolean mac) {
        super(12);
        setId("onboarding");
        title.setId("setup-title");
        detail.setWrapText(true);
        detail.setMinWidth(0);
        detail.setText(mac
                ? "Check your settings, local router, text and vision models, and screen recording access."
                : "Check your settings, local router, and text and vision models.");
        progress.setMaxSize(16, 16);
        progress.setVisible(false);
        progress.managedProperty().bind(progress.visibleProperty());
        var status = new HBox(10, progress, detail);
        status.setAlignment(Pos.CENTER_LEFT);
        test.setId("test-system");
        test.setMaxWidth(Double.MAX_VALUE);
        skip.setId("skip-setup");
        skip.setMaxWidth(Double.MAX_VALUE);
        skip.managedProperty().bind(skip.visibleProperty());
        getChildren().addAll(title, status, test, skip);
    }

    public void checking() {
        title.setText("Checking your setup");
        detail.setText("Looking for the configured models and checking system access…");
        progress.setVisible(true);
        test.setDisable(true);
        skip.setText("Cancel");
    }

    public void failed(String message) {
        progress.setVisible(false);
        title.setText("Setup needs attention");
        detail.setText(message);
        test.setDisable(false);
        test.setText("Test again");
        skip.setText("Not now");
    }

    public void passed() {
        progress.setVisible(false);
        title.setText("You’re ready");
        detail.setText("All checks passed. Naqal will open directly next time.");
        test.setDisable(false);
        test.setText("Open Naqal");
        skip.setVisible(false);
    }

    public Button testButton() { return test; }
    public Button skipButton() { return skip; }
}
