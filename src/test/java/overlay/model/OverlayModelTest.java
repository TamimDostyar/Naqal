package overlay.model;

import static org.junit.Assert.*;

import org.junit.Test;
import overlay.model.OverlayModel.Phase;

public class OverlayModelTest {
    private final OverlayModel model = new OverlayModel("test", false);

    @Test
    public void typedRequestKeepsEditsMadeWhileWaiting() {
        model.promptProperty().set("   ");
        assertEquals("", model.startQuestion());
        assertFalse(model.busyProperty().get());

        model.promptProperty().set("  first  ");
        assertEquals("first", model.startQuestion());
        assertEquals(Phase.THINKING, model.phaseProperty().get());
        model.promptProperty().set("second");
        assertEquals("", model.startQuestion());
        assertFalse(model.startCapture());
        model.finish("response");
        assertEquals("response", model.answerProperty().get());
        assertEquals("second", model.promptProperty().get());
        assertFalse(model.busyProperty().get());
    }

    @Test
    public void captureRunsThroughBothModelStages() {
        assertTrue(model.startCapture());
        assertEquals(Phase.CAPTURING, model.phaseProperty().get());
        assertFalse(model.startCapture());
        model.reading();
        assertEquals(Phase.READING, model.phaseProperty().get());
        model.transcribed();
        assertEquals(Phase.THINKING, model.phaseProperty().get());
        model.finish("A");
        assertEquals(Phase.IDLE, model.phaseProperty().get());
        assertEquals("A", model.answerProperty().get());
    }

    @Test
    public void clearDiscardsLateProgressAndPreservesSettings() {
        model.promptProperty().set("draft");
        model.finish("previous");
        model.startCapture();
        model.reading();
        model.clear();
        model.transcribed();
        assertEquals(Phase.IDLE, model.phaseProperty().get());
        assertEquals("", model.promptProperty().get());
        assertEquals("", model.answerProperty().get());
        assertFalse(model.showDockProperty().get());
        assertTrue(model.limitCaptureProperty().get());
    }
}
