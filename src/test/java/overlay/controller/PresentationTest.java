package overlay.controller;
import java.util.List;
import org.junit.Test;
import overlay.platform.MacBridge.Display;
import overlay.platform.MacBridge.Shortcuts;
import static org.junit.Assert.*;

public class PresentationTest {
    @Test public void showsOnlyRegisteredShortcutsAsUsable() {
        assertTrue(PresentationController.shortcutLabel(new Shortcuts(true,true)).contains("⌘\\   or"));
        assertTrue(PresentationController.shortcutLabel(new Shortcuts(false,true)).contains("⌘\\ unavailable"));
        assertTrue(PresentationController.shortcutLabel(new Shortcuts(true,false)).contains("Hide or restore   ⌘\\"));
        assertTrue(PresentationController.shortcutLabel(new Shortcuts(false,false)).contains("Shortcuts unavailable"));
    }

    @Test public void requiresStableExtendedDisplay() {
        Display main = new Display(1,0,0,1920,1080,true,false,true);
        Display other = new Display(2,-1440,0,1440,900,false,false,true);
        Display mirror = new Display(1,0,0,1920,1080,true,true,true);
        assertTrue(PresentationController.safe(other,List.of(main,other)));
        assertFalse(PresentationController.safe(main,List.of(main,other)));
        assertFalse(PresentationController.safe(other,List.of(mirror,other)));
        assertFalse(PresentationController.safe(other,List.of(main)));
        assertFalse(PresentationController.safe(null,List.of(main)));
    }
}
