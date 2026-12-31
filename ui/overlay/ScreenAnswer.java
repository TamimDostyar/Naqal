package overlay;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import javafx.geometry.Rectangle2D;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import javafx.scene.image.PixelFormat;
import javafx.scene.robot.Robot;
import javafx.stage.Screen;
import javafx.stage.Window;
import naqalBuddy.services.api.Generative;

class ScreenAnswer {
    static final boolean MAC = System.getProperty("os.name").startsWith("Mac");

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
    BufferedImage capture(Window panel) {
        Rectangle2D target;
        if (MAC) {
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

    String answer(BufferedImage image, Runnable onTranscribed) throws IOException {
        var result = new Generative().mergeVisionWithLLM(
                "Answer the questions visible on this screen.", pngUrl(image), onTranscribed);
        if (result.containsKey("success")) return result.get("success");
        String failure = result.getOrDefault("failure", "");
        if (failure.endsWith("Request timed out")) {
            String stage = failure.startsWith("Vision model:") ? "Reading the screen" : "Generating the answer";
            return stage + " timed out. Check the model server and try again.";
        }
        if (failure.equals("No readable question") || failure.equals("Invalid answer")) {
            return "Couldn’t read a complete question and answer. Zoom in on the question and try again.";
        }
        return failure.startsWith("Vision model:")
                ? "Couldn’t read the screen. Check screen recording permission and the vision model."
                : "Couldn’t answer. Check the text model and server settings.";
    }

    static String pngUrl(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            if (!ImageIO.write(image, "png", output)) throw new IOException("PNG encoder unavailable");
        }
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes.toByteArray());
    }
}
