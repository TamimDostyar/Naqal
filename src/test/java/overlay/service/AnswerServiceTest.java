package overlay.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.image.BufferedImage;
import org.junit.Test;

public class AnswerServiceTest {
    @Test
    public void rejectedVisionCredentialsAreNotScreenPermissionFailures() {
        for (int status : new int[]{401, 403}) {
            var failure = naqalBuddy.services.api.ModelFailure.http(status, "private details");
            String message = AnswerService.screenFailure("Vision model: " + failure.name());
            assertTrue(message.contains("Keychain"));
            assertFalse(message.contains("permission"));
            assertFalse(message.contains("private details"));
        }
        assertTrue(AnswerService.screenFailure("Vision model: KEYCHAIN").contains("Allow Keychain"));
        assertTrue(AnswerService.screenFailure("Vision model: MODEL").contains("registration"));
    }

    @Test
    public void skipsRedundantSizeButStillRetriesAt1280() throws Exception {
        for (int width : new int[] {1600, 1920}) {
            var widths = new java.util.ArrayList<Integer>();
            AnswerService service = new AnswerService() {
                @Override java.util.Map<String, String> askVision(byte[] png, String text, Runnable done)
                        throws java.io.IOException {
                    widths.add(javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png)).getWidth());
                    return widths.size() == 1
                            ? java.util.Map.of("failure", "Vision model: exceeds the available context size")
                            : java.util.Map.of("success", "ok");
                }
            };
            assertEquals("ok", service.answerScreen(new BufferedImage(width, 320, BufferedImage.TYPE_INT_RGB), () -> {}));
            assertEquals(java.util.List.of(width, 1280), widths);
        }
    }

    @Test
    public void downsizesVisionRetryAndPreservesAspectRatio() {
        BufferedImage image = new BufferedImage(3840, 2160, BufferedImage.TYPE_INT_RGB);

        BufferedImage resized = AnswerService.resizeForVision(image, 1920);

        assertEquals(1920, resized.getWidth());
        assertEquals(1080, resized.getHeight());
    }

    @Test
    public void leavesImagesBelowVisionLimitUnchanged() {
        BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);

        assertSame(image, AnswerService.resizeForVision(image, 1920));
    }

    @Test
    public void retriesOnlyWhenVisionContextLimitWasExceeded() {
        assertTrue(AnswerService.isVisionContextLimitFailure(
                "Vision model: request exceeds the available context size"));
        assertFalse(AnswerService.isVisionContextLimitFailure(
                "Vision model: Request timed out"));
        assertFalse(AnswerService.isVisionContextLimitFailure(
                "Text model: request exceeds the available context size"));
    }
}
