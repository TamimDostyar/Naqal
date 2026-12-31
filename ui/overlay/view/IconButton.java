package overlay.view;

import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

final class IconButton extends Button {
    /**
     * Creates an icon button with an accessible description.
     *
     * @param description accessible button label
     * @param path SVG path data
     */
    IconButton(String description, String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.setFill(Color.TRANSPARENT);
        icon.setStrokeLineCap(StrokeLineCap.ROUND);
        icon.setStrokeLineJoin(StrokeLineJoin.ROUND);
        icon.setStrokeWidth(1.7);
        setGraphic(icon);
        setAccessibleText(description);
        var hint = new javafx.scene.control.Tooltip();
        hint.textProperty().bind(accessibleTextProperty());
        setTooltip(hint);
    }
}
