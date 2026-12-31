package overlay.service;

import java.io.IOException;
import java.util.*;
import static org.junit.Assert.*;
import org.junit.Test;
import overlay.platform.CaptureService.*;
import naqalBuddy.configuration.Config;
import naqalBuddy.services.api.BaseReq;

public class CapturePipelineTest {
    private static final Line QUESTION = new Line("What is the capital of France?", 0.99, 0, 0, .45, .1);
    private static final Config LOCAL = new Config(Map.of("NaqalSettings",
            Map.of("url","http://127.0.0.1:8080/v1/chat/completions","visionModel","test")));
    private static final class Fixture implements Frame {
        final List<Integer> sizes = new ArrayList<>();
        final List<Line> lines;
        boolean closed;
        Fixture(Line... lines) { this.lines = List.of(lines); }
        public int dimension() { return 1600; }
        public List<Line> lines() { return lines; }
        public byte[] png(int size) { sizes.add(size); return new byte[]{1}; }
        public void close() { closed = true; }
    }
    private AnswerService mock(Fixture frame) {
        return new AnswerService(LOCAL) {
            @Override BaseReq client(List<Map<String,String>> history) {
                return new BaseReq() {
                    @Override public HashMap<String,Object> getResponseFromVision(String input, String url) {
                        if (frame.sizes.size() == 1) return new HashMap<>(Map.of("failure","LIMIT"));
                        return new HashMap<>(Map.of("success", QUESTION.text()));
                    }
                    @Override public HashMap<String,Object> getResponseFromLLM(String question) {
                        assertTrue(frame.closed);
                        assertTrue(question.contains(QUESTION.text()));
                        return new HashMap<>(Map.of("success","Paris"));
                    }
                };
            }
        };
    }
    @Test public void textDoesNotEncodeAnImage() throws Exception {
        var frame = new Fixture(QUESTION);
        assertEquals("Paris", mock(frame).answerScreen(frame, () -> {}));
        assertTrue(frame.sizes.isEmpty());
    }
    @Test public void ambiguousColumnsUseVisionAndSkipRedundantSize() throws Exception {
        var frame = new Fixture(QUESTION, new Line("Other text", .97, .65, 0, .25, .1));
        assertEquals("Paris", mock(frame).answerScreen(frame, () -> {}));
        assertEquals(List.of(1600,1280), frame.sizes);
    }
    @Test public void lowConfidenceAndBlankAreNotTrusted() {
        assertFalse(AnswerService.reliable(List.of()));
        assertFalse(AnswerService.reliable(List.of(new Line("Some detected words", .3, 0,0,1,.1))));
    }
    @Test public void findsQuestionAmidUnrelatedDesktopText() {
        var question = new Line("Which planet is known as the Red Planet?", .99, .3, .4, .35, .025);
        var choice = new Line("A. Mars", .99, .3, .46, .1, .025);
        var noise = new Line("Unread messages", .76, .8, .4, .12, .02);
        var menu = new Line("File Edit View", .96, .25, .02, .15, .02);
        assertEquals(List.of(question, choice), ScreenQuestions.focus(List.of(menu, noise, choice, question)));
        var other = new Line("What is 3 plus 4?", .98, .75, .4, .18, .02);
        var both = List.of(question, choice, other);
        assertEquals(both, ScreenQuestions.focus(both));
        var separated = List.of(question, choice, new Line("B. Venus", .98, .78, .46, .12, .02));
        assertEquals(separated, ScreenQuestions.focus(separated));
    }
    @Test public void unreadableImageDoesNotReachTheTextModel() {
        var service = new AnswerService(LOCAL) {
            @Override BaseReq client(List<Map<String,String>> history) {
                return new BaseReq() {
                    @Override public HashMap<String,Object> getResponseFromVision(String input, String url) {
                        return new HashMap<>(Map.of("success", "NO_QUESTION"));
                    }
                    @Override public HashMap<String,Object> getResponseFromLLM(String question) {
                        throw new AssertionError("No text inference expected");
                    }
                };
            }
        };
        try (var frame = new Fixture()) {
            service.answerScreen(frame, () -> fail("Nothing was transcribed"));
            fail("Expected an unreadable image error");
        } catch (IOException failure) {
            assertTrue(failure.getMessage().contains("No readable question"));
        }
    }
}
