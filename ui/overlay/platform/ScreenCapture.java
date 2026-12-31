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
    public static final boolean IS_MAC = System.getProperty("os.name").startsWith("Mac");

    public static boolean hasPermission() {
        return !IS_MAC || MacScreen.allowed();
    }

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

    // JavaFX Robot must run on the application thread.
    public BufferedImage capture(Window panel) {
        Rectangle2D target;
        if (IS_MAC) {
            MacScreen.checkPermission();
            target = MacScreen.frontWindow();
        } else {
            target = new Rectangle2D(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight());
        }
        var displays = Screen.getScreens().stream().map(Screen::getBounds).toList();
        var image = new Robot().getScreenCapture(null, displayFor(target, displays), true);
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
