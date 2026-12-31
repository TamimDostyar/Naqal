package overlay.platform;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import javafx.geometry.Rectangle2D;

/** Reads only window geometry, layer and process ID from the current macOS desktop. */
final class MacScreen {
    private interface Graphics extends Library {
        byte CGPreflightScreenCaptureAccess();
        byte CGRequestScreenCaptureAccess();
        Pointer CGWindowListCopyWindowInfo(int options, int relativeWindow);
        byte CGRectMakeWithDictionaryRepresentation(Pointer dictionary, double[] rect);
    }

    private interface Foundation extends Library {
        long CFArrayGetCount(Pointer array);
        Pointer CFArrayGetValueAtIndex(Pointer array, long index);
        Pointer CFDictionaryGetValue(Pointer dictionary, Pointer key);
        byte CFNumberGetValue(Pointer number, int type, int[] value);
        void CFRelease(Pointer object);
    }

    private static final Graphics GRAPHICS = Native.load("CoreGraphics", Graphics.class);
    private static final Foundation CF = Native.load("CoreFoundation", Foundation.class);
    private static final NativeLibrary LIBRARY = NativeLibrary.getInstance("CoreGraphics");
    private static final Pointer PID = key("kCGWindowOwnerPID");
    private static final Pointer LAYER = key("kCGWindowLayer");
    private static final Pointer BOUNDS = key("kCGWindowBounds");

    private static Pointer key(String name) {
        return LIBRARY.getGlobalVariableAddress(name).getPointer(0);
    }

    static boolean allowed() {
        return GRAPHICS.CGPreflightScreenCaptureAccess() != 0;
    }

    static void checkPermission() {
        if (!allowed()) {
            GRAPHICS.CGRequestScreenCaptureAccess();
            // Never capture while the permission dialog or System Settings is in front.
            throw new SecurityException("Screen recording permission required");
        }
    }

    private static int number(Pointer window, Pointer key) {
        Pointer number = CF.CFDictionaryGetValue(window, key);
        int[] result = new int[1];
        // kCFNumberSInt32Type
        return number != null && CF.CFNumberGetValue(number, 3, result) != 0 ? result[0] : -1;
    }

    static Rectangle2D frontWindow() {
        // On-screen windows, front to back, excluding desktop elements.
        Pointer windows = GRAPHICS.CGWindowListCopyWindowInfo(1 | 16, 0);
        if (windows == null) throw new IllegalStateException("Window list unavailable");
        try {
            long count = CF.CFArrayGetCount(windows);
            for (long i = 0; i < count; i++) {
                Pointer window = CF.CFArrayGetValueAtIndex(windows, i);
                if (number(window, LAYER) != 0) continue;
                int pid = number(window, PID);
                if (pid <= 0 || pid == ProcessHandle.current().pid()) continue;
                Pointer bounds = CF.CFDictionaryGetValue(window, BOUNDS);
                double[] rect = new double[4];
                if (bounds != null && GRAPHICS.CGRectMakeWithDictionaryRepresentation(bounds, rect) != 0
                        && rect[2] > 1 && rect[3] > 1) {
                    return new Rectangle2D(rect[0], rect[1], rect[2], rect[3]);
                }
            }
            throw new IllegalStateException("No foreground window");
        } finally {
            CF.CFRelease(windows);
        }
    }
}
