package overlay.platform;

import java.io.IOException;
import java.util.List;
import javafx.geometry.Rectangle2D;

/** The FX thread snapshots the overlay bounds at click time. Capture runs on a worker. */
public interface CaptureService {
    record Source(int id, int pid, String name, String title) {
        @Override public String toString() { return name + (title.isBlank() ? "" : " — " + title); }
    }
    record Target(Source source, MacBridge.Display display, double x, double y, double width, double height) {}
    record Line(String text, double confidence, double x, double y, double width, double height) {}
    /** close() is idempotent so clients may release pixels as soon as transcription ends. */
    interface Frame extends AutoCloseable {
        List<Line> lines();
        int dimension();
        byte[] png(int maxDimension) throws IOException;
        @Override void close();
    }
    Frame captureCurrent(Rectangle2D overlay) throws IOException;
}
