package overlay.platform;

import com.sun.jna.Function;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

/** AppKit calls for this process only. Use on the JavaFX application thread. */
public final class MacWindows {
    private static final NativeLibrary OBJC = NativeLibrary.getInstance("objc");
    private static final Function MESSAGE = OBJC.getFunction("objc_msgSend");
    private static final Pointer APP = MESSAGE.invokePointer(new Object[]{
            OBJC.getFunction("objc_getClass").invokePointer(new Object[]{"NSApplication"}),
            selector("sharedApplication")});

    private static Pointer selector(String name) {
        return OBJC.getFunction("sel_registerName").invokePointer(new Object[]{name});
    }

    static void endEditing(long window) {
        MESSAGE.invokeVoid(new Object[]{new Pointer(window), selector("resignKeyWindow")});
    }

    static boolean dockVisible() {
        return MESSAGE.invokeLong(new Object[]{APP, selector("activationPolicy")}) == 0;
    }

    static void showDock(boolean visible) {
        // NSApplicationActivationPolicyRegular / Accessory
        MESSAGE.invokeInt(new Object[]{APP, selector("setActivationPolicy:"), visible ? 0L : 1L});
    }

    /** Verify the AppKit attribute only. ScreenCaptureKit may ignore it. */
    /**
     * Applies or removes the selected AppKit window-sharing restriction.
     *
     * <p>Modern screen-recording implementations can ignore this legacy attribute,
     * so callers should also direct users to share a specific window or tab.</p>
     *
     * @param limit whether Naqal's windows should be hidden from legacy window sharing
     * @return {@code true} if every application window matches the requested sharing state
     */
    public static boolean limitCapture(boolean limit) {
        long desired = limit ? 0L : 1L; // NSWindowSharingNone / ReadOnly
        Pointer windows = MESSAGE.invokePointer(new Object[]{APP, selector("windows")});
        if (windows == null) return false;
        long count = MESSAGE.invokeLong(new Object[]{windows, selector("count")});
        boolean applied = count > 0;
        for (long index = 0; index < count; index++) {
            Pointer window = MESSAGE.invokePointer(new Object[]{windows, selector("objectAtIndex:"), index});
            if (MESSAGE.invokeLong(new Object[]{window, selector("sharingType")}) != desired) {
                MESSAGE.invokeVoid(new Object[]{window, selector("setSharingType:"), desired});
            }
            applied &= MESSAGE.invokeLong(new Object[]{window, selector("sharingType")}) == desired;
        }
        return applied;
    }
}
