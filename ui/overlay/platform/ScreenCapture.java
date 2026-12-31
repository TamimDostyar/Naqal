package overlay.platform;

import java.awt.image.BufferedImage;
import java.util.List;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.PixelFormat;
import javafx.scene.robot.Robot;
import javafx.stage.Screen;
import javafx.stage.Window;

/** Reads pixels on the JavaFX thread. Encoding and inference run separately. */
public class ScreenCapture {
    /** Whether the application is running on macOS. */
    public static final boolean IS_MAC = System.getProperty("os.name").startsWith("Mac");

    /**
     * Checks whether screen capture is currently permitted.
     *
     * @return {@code true} on non-macOS platforms or when macOS screen-recording access is allowed
     */
    public static boolean hasPermission() {
        return !IS_MAC || MacScreen.allowed();
    }

    /**
     * Selects the display containing the largest overlap with a window rectangle.
     *
     * @param window window or overlay bounds
     * @param displays available display bounds
     * @return display with the greatest overlap
     * @throws IllegalStateException if the window has no overlap with a visible display
     */
    static Rectangle2D displayFor(Rectangle2D window, List<Rectangle2D> displays) {
        double largest = 0;
        Rectangle2D selected = null;
        for (Rectangle2D display : displays) {
            double width = Math.min(window.getMaxX(), display.getMaxX())
                    - Math.max(window.getMinX(), display.getMinX());
            double height = Math.min(window.getMaxY(), display.getMaxY())
                    - Math.max(window.getMinY(), display.getMinY());
            if (width > 0 && height > 0 && width * height > largest) {
                selected = display;
                largest = width * height;
            }
        }
        if (selected == null) throw new IllegalStateException("Window outside visible displays");
        return selected;
    }

    /**
     * Captures the display associated with the active macOS window or the overlay platform.
     *
     * <p>This method must run on the JavaFX application thread because it uses JavaFX Robot.</p>
     *
     * @param panel popup used to select the target display on non-macOS platforms
     * @return an in-memory RGB screenshot
     * @throws SecurityException if macOS screen-recording permission is unavailable
     */
    public BufferedImage capture(Window panel) {
        Rectangle2D target;
        if (IS_MAC) {
            MacScreen.checkPermission();
            target = MacScreen.frontWindow();
        } else {
            target = new Rectangle2D(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight());
        }
        var displays = Screen.getScreens().stream().map(Screen::getBounds).toList();
        // Preserve native Retina pixels for small editor text and punctuation.
        var image = new Robot().getScreenCapture(null, displayFor(target, displays), !IS_MAC);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height,
                PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }
}
