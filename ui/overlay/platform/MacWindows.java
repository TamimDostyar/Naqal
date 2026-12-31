package overlay.platform;

import com.sun.jna.Function;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;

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

    @Structure.FieldOrder({"x", "y"})
    public static class HotSpot extends Structure implements Structure.ByValue {
        public double x;
        public double y;
    }

    /** Sample on entry, before Glass replaces the cursor with the popup's own cursor. */
    static boolean hasTextCursor() {
        Pointer cursor = OBJC.getFunction("objc_getClass").invokePointer(new Object[]{"NSCursor"});
        Pointer current = MESSAGE.invokePointer(new Object[]{cursor, selector("currentSystemCursor")});
        if (current == null) return false;
        Pointer beam = MESSAGE.invokePointer(new Object[]{cursor, selector("IBeamCursor")});
        return beam != null && hotSpot(current).equals(hotSpot(beam));
    }

    private static javafx.geometry.Point2D hotSpot(Pointer cursor) {
        HotSpot point = (HotSpot) MESSAGE.invoke(HotSpot.class, new Object[]{cursor, selector("hotSpot")});
        return new javafx.geometry.Point2D(point.x, point.y);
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
