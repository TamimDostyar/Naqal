package overlay.view;

import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

final class SwitchButton extends ToggleButton {
    /**
     * Creates a styled switch control.
     *
     * @param label visible and accessible label
     */
    SwitchButton(String label) {
        super(label);
        Region thumb = new Region();
        thumb.getStyleClass().add("switch-thumb");
        StackPane track = new StackPane(thumb);
        track.getStyleClass().add("switch-track");
        setGraphic(track);
        getStyleClass().add("switch");
        setMinWidth(Region.USE_PREF_SIZE);
        setFocusTraversable(false);
    }
}
