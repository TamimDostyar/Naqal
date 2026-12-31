package naqalBuddy.services.api;

import org.junit.Test;
import static org.junit.Assert.*;

public class QuizQuestionTest {
    @Test public void removesExtraLabelsOnlyForSingleDirectAnswers() {
        String labelled = "**Question 1:** The birds flew.";
        assertEquals("The birds flew.", Generative.directAnswer("Only return the sentence.", labelled));
        assertEquals(labelled, Generative.directAnswer("Question 1. Only return the sentence.", labelled));
        String multiple = labelled + "\n**Question 2:** 40";
        assertEquals(multiple, Generative.directAnswer("Just return the answers.", multiple));
    }

    private static final String QUESTION =
            "If sunlight suddenly stopped leaving the Sun, how long would Earth still receive sunlight?";
    private static final String ICON =
            "<div class=\"tabs-tab\"><span class=\"tab-icon\"><svg><path d=\"M12 3.76\"/></svg></span></div>\n";

    @Test
    public void skipsRepeatedBrowserMarkupAndSeparatesJoinedChoices() {
        String raw = ICON.repeat(4) + "Quick Ten2 correct\n**Question 4 of 10**\nSpace\n" + QUESTION
                + "\n**AAbout 8 minutesBAbout 1 secondCAbout 1 hourDAbout 24 hours**\nChoose one answer";
        QuizQuestion quiz = QuizQuestion.parse(Generative.cleanTranscript(raw));
        assertNotNull(quiz);
        assertFalse(quiz.prompt().contains("svg"));
        assertEquals("Question 4: A. About 8 minutes", quiz.answer("A"));
        assertEquals("Question 4: D. About 24 hours", quiz.answer("D."));
        assertNull(quiz.answer(ICON));
    }

    @Test
    public void acceptsVisionOutputWithoutQuestionNumber() {
        String raw = "Question: " + QUESTION
                + "\nChoices:\nA About 8 minutes\nB About 1 second\nC About 1 hour\nD About 24 hours";
        QuizQuestion quiz = QuizQuestion.parse(raw);
        assertNotNull(quiz);
        assertEquals("B. About 1 second", quiz.answer("B"));
    }

    @Test
    public void rejectsTruncatedIconLoopAndLeavesCodeTasksAlone() {
        assertEquals("", Generative.cleanTranscript(ICON.repeat(4)));
        String code = "Fix my SVG\n```html\n" + ICON.repeat(2) + "```";
        assertEquals(code, Generative.cleanTranscript(code));
        assertNull(QuizQuestion.parse(code));
        assertNull(QuizQuestion.parse("Question 4 of 10\n" + QUESTION + "\nA About 8 minutes"));
    }
}
