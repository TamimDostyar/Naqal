package overlay.platform;

import com.sun.jna.Library;
import com.sun.jna.Native;

final class MacScreen {
    private interface Graphics extends Library {
        byte CGPreflightScreenCaptureAccess();
        byte CGRequestScreenCaptureAccess();
    }
    private static final Graphics GRAPHICS = Native.load("CoreGraphics", Graphics.class);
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

}
