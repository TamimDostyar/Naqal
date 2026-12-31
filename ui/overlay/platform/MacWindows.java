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

    static boolean dockVisible() {
        return MESSAGE.invokeLong(new Object[]{APP, selector("activationPolicy")}) == 0;
    }

    static void showDock(boolean visible) {
        // NSApplicationActivationPolicyRegular / Accessory
        MESSAGE.invokeInt(new Object[]{APP, selector("setActivationPolicy:"), visible ? 0L : 1L});
    }

}
