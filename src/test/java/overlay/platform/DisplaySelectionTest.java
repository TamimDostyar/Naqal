package overlay.platform;

import static org.junit.Assert.assertEquals;
import java.util.List;
import javafx.geometry.Rectangle2D;
import org.junit.Test;

public class DisplaySelectionTest {
    private final Rectangle2D primary = new Rectangle2D(0, 0, 1440, 900);
    private final Rectangle2D left = new Rectangle2D(-1920, 0, 1920, 1080);
    private final List<Rectangle2D> displays = List.of(primary, left);

    @Test public void overlayDeterminesTheActiveDisplayRegardlessOfListOrder() throws Exception {
        var main = new MacBridge.Display(8, 0, 0, 1440, 900, true, false, true);
        var secondary = new MacBridge.Display(11, -1920, 0, 1920, 1080, false, false, true);
        var inactive = new MacBridge.Display(7, -1920, 0, 1920, 1080, false, false, false);
        assertEquals(secondary, ScreenCapture.currentDisplay(
                new Rectangle2D(-900, 50, 1200, 800), List.of(inactive, main, secondary)));
    }

    @Test(expected = java.io.IOException.class)
    public void neverSubstitutesThePrimaryDisplayAfterDisconnect() throws Exception {
        var main = new MacBridge.Display(8, 0, 0, 1440, 900, true, false, true);
        ScreenCapture.currentDisplay(left, List.of(main));
    }

    @Test
    public void followsBrowserOnSecondaryDisplay() {
        assertEquals(left, ScreenCapture.displayFor(new Rectangle2D(-1600, 20, 1200, 800), displays));
    }

    @Test
    public void picksLargestVisiblePartOfSpanningWindow() {
        assertEquals(primary, ScreenCapture.displayFor(new Rectangle2D(-250, 50, 1200, 800), displays));
        assertEquals(left, ScreenCapture.displayFor(new Rectangle2D(-900, 50, 1200, 800), displays));
    }

    @Test(expected = IllegalStateException.class)
    public void refusesToGuessWhenWindowIsOffScreen() {
        ScreenCapture.displayFor(new Rectangle2D(2000, -900, 800, 600), displays);
    }
}
