package naqalBuddy.services.api;

import org.junit.Test;
import static org.junit.Assert.*;

public class CodingTaskTest {
    @Test
    public void treatsMislabeledExamplesAsTestCases() {
        String transcript = """
                1. **Question:** Given an integer array `nums`, return `true` if any value appears more than once.
                **Choices:**
                1. Input: `nums = [1, 2, 3, 3]`
                   Output: `true`
                2. Input: `nums = [1, 2, 3, 4]`
                   Output: `false`
                """;
        assertTrue(CodingTask.matches(transcript));
        String prompt = CodingTask.prompt(transcript);
        assertFalse(prompt.contains("**Choices:**"));
        assertTrue(prompt.contains("Examples:"));
        assertTrue(prompt.contains("[1, 2, 3, 3]"));
    }

    @Test
    public void preservesStarterEvenWithoutExamples() {
        String starter = "class Solution:\n    def hasDuplicate(self, nums: List[int]) -> bool:";
        assertTrue(CodingTask.matches(starter));
        assertTrue(CodingTask.prompt(starter).contains(starter));
        assertFalse(CodingTask.matches("What does this return?\nA true\nB false\nC null\nD error"));
    }
}
