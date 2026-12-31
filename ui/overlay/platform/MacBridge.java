package overlay.platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.jna.*;
import com.sun.jna.ptr.IntByReference;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import naqalBuddy.configuration.LocalEndpointPolicy;

/** Typed access to the packaged bridge. Never search the system library path. */
public final class MacBridge {
    public interface Cancellation extends Callback { int check(); }
    public interface Event extends Callback { void invoke(int reason); }
    public interface Api extends Library {
        Pointer naqal_windows();
        Pointer naqal_displays();
        Pointer naqal_capture(int id, int pid, double x, double y, double width, double height, Cancellation cancelled);
        Pointer naqal_ocr(Pointer frame);
        Pointer naqal_png(Pointer frame, int size, IntByReference count);
        void naqal_free(Pointer value);
        void naqal_release(Pointer frame);
        int naqal_shortcut(int code, Event event);
        int naqal_request_exclusion(int enabled);
        int naqal_copy(String content);
    }

    private static final Api API = load();
    private MacBridge() {}
    private static Api load() {
        if (!ScreenCapture.IS_MAC) return null;
        try {
            String app = System.getProperty("jpackage.app-path");
            Path dir = app == null ? Path.of("target/native").toAbsolutePath()
                    : Path.of(app).getParent().getParent().resolve("app");
            return Native.load(dir.resolve("libNaqal.dylib").toString(), Api.class);
        } catch (RuntimeException | LinkageError error) { return null; }
    }

    public static boolean available() { return API != null; }
    public static boolean requestExclusion(boolean enabled) {
        try { return available() && API.naqal_request_exclusion(enabled ? 1 : 0) != 0; }
        catch (LinkageError | RuntimeException unavailable) { return false; }
    }
    public record Shortcuts(boolean backslash, boolean alternate) {}
    public static Shortcuts shortcut(int key, Event callback) {
        int flags = available() ? API.naqal_shortcut(key, callback) : 0;
        return new Shortcuts((flags & 2) != 0, (flags & 1) != 0);
    }
    public static boolean copy(String content) {
        return available() && API.naqal_copy(content) != 0;
    }
    static JsonNode json(Pointer result) throws IOException {
        if (result == null) throw new IOException("macOS could not read the selected source. Check screen recording access.");
        try {
            return LocalEndpointPolicy.JSON.readTree(result.getString(0, "UTF-8"));
        } finally { API.naqal_free(result); }
    }

    public record Display(int id, double x, double y, double width, double height,
                          boolean primary, boolean mirror, boolean active) {
        @Override public String toString() {
            return (primary ? "Main" : "Display " + Integer.toUnsignedString(id)) + " · "
                    + (int) width + " × " + (int) height;
        }
    }
    public static List<Display> displays() {
        if (!available()) return List.of();
        try {
            return List.of(LocalEndpointPolicy.JSON.treeToValue(json(API.naqal_displays()), Display[].class));
        } catch (IOException | RuntimeException e) { return List.of(); }
    }
    static Api api() throws IOException {
        if (!available()) throw new IOException("Screen capture requires the macOS 14+ bridge.");
        return API;
    }
}
