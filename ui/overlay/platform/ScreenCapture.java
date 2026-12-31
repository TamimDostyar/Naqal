package overlay.platform;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import java.io.IOException;
import naqalBuddy.configuration.LocalEndpointPolicy;
import java.util.List;
import javafx.geometry.Rectangle2D;

/** ScreenCaptureKit bridge. Capture and Vision never run on the JavaFX application thread. */
public class ScreenCapture implements CaptureService {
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


    private void requirePermission() throws IOException {
        MacBridge.api();
        try { MacScreen.checkPermission(); }
        catch (SecurityException e) {
            throw new IOException("Allow Screen & System Audio Recording in macOS settings, then reopen Naqal.");
        }
    }

    static MacBridge.Display currentDisplay(Rectangle2D overlay, List<MacBridge.Display> displays)
            throws IOException {
        var active = displays.stream().filter(MacBridge.Display::active).toList();
        var bounds = active.stream().map(d -> new Rectangle2D(d.x(), d.y(), d.width(), d.height())).toList();
        try {
            var selected = displayFor(overlay, bounds);
            return active.get(bounds.indexOf(selected));
        } catch (IllegalStateException missing) {
            throw new IOException("Display unavailable. Move Naqal onto a visible screen and retry.");
        }
    }

    @Override public Frame captureCurrent(Rectangle2D overlay) throws IOException {
        requirePermission();
        var display = currentDisplay(overlay, MacBridge.displays());
        return capture(new Target(new Source(display.id(), 0, "", ""), display, 0, 0, 0, 0));
    }

    public List<Source> windows() throws IOException {
        requirePermission();
        return List.of(LocalEndpointPolicy.JSON.treeToValue(
                MacBridge.json(MacBridge.api().naqal_windows()), Source[].class));
    }

    public Frame capture(Target target) throws IOException {
        requirePermission();
        var api = MacBridge.api();
        Source source = target.source();
        if (source == null || source.pid() < 0 || (source.pid() == 0 && (target.display() == null
                || source.id() != target.display().id() || !MacBridge.displays().contains(target.display()))))
            throw new IOException("Display changed. Click Answer screen again.");
        if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
        Thread worker = Thread.currentThread();
        Pointer handle = api.naqal_capture(source.id(), source.pid(), target.x(), target.y(),
                target.width(), target.height(), () -> worker.isInterrupted() ? 1 : 0);
        if (handle == null) throw new IOException("Screen unavailable. Check screen recording access and retry.");
        try {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
            var data = MacBridge.json(api.naqal_ocr(handle));
            if (data.path("blank").asBoolean()) throw new IOException("Blank capture. Bring the question into view and retry.");
            var observations = List.of(LocalEndpointPolicy.JSON.treeToValue(data.path("lines"), Line[].class));
            int dimension = Math.max(data.path("width").asInt(), data.path("height").asInt());
            return new Frame() {
                private boolean closed;
                public List<Line> lines() { return observations; }
                public int dimension() { return dimension; }
                public byte[] png(int size) throws IOException {
                    if (closed || Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
                    var length = new IntByReference();
                    Pointer bytes = api.naqal_png(handle, size, length);
                    if (bytes == null) throw new IOException("Could not prepare image.");
                    try { return bytes.getByteArray(0, length.getValue()); }
                    finally { api.naqal_free(bytes); }
                }
                public void close() {
                    if (!closed) api.naqal_release(handle);
                    closed = true;
                }
            };
        } catch (IOException | RuntimeException | Error e) {
            api.naqal_release(handle);
            throw e;
        }
    }
}
