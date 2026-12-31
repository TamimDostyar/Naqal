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

    @Test
    public void rejectsTestResultsAndPartialImplementations() {
        String starter = "class Solution:\n    def isPalindrome(self, s: str) -> bool:";
        String problem = "Given a string, return true for a palindrome. Ignore case and punctuation.\n" + starter;
        assertTrue(CodingTask.matches(problem));
        assertTrue(CodingTask.needsRevision(problem, "**Question 1:** True\n**Question 2:** False"));
        assertTrue(CodingTask.needsRevision(problem, "return s == [::-1]"));
        assertTrue(CodingTask.needsRevision(problem, "def palindrome(s):\n    return True"));
        assertFalse(CodingTask.needsRevision(problem, starter
                + "\n        t = ''.join(c.lower() for c in s if c.isalnum())\n        return t == t[::-1]"));
    }

    @Test
    public void separatesFailedEditorCodeFromTheProblem() {
        String header = "class Solution:\n    def isPalindrome(self, s: str) -> bool:";
        String attempt = header + "\n        return s == s[::-1]";
        assertTrue(CodingTask.missingStatement(attempt));
        String rules = "Given a string, return true for a palindrome. Ignore case and punctuation.";
        String combined = rules + "\n" + attempt;
        assertFalse(CodingTask.missingStatement(combined));
        assertEquals(rules + "\n" + header, CodingTask.prompt(combined));
    }

    @Test
    public void nativeReadingKeepsRulesAndSignatureWithoutTheFailedBody() {
        String screen = """
                Browser tabs
                Valid Palindrome
                Given a string, return true if it is a palindrome.
                It is case-insensitive and ignores all non-alphanumeric characters.
                Example 1:
                Input: Was it a car or a cat I saw?
                Output: true
                Example 2:
                Input: tab a cat
                Output: false
                Solution 1 | Python
                class Solution:
                def isPalindrome(self, s: str) → bool:
                return s == s[::-1]
                Wrong Answer
                """;
        String task = CodingTask.fromScreenText(screen);
        assertTrue(task.contains("def isPalindrome(self, s: str) -> bool:"));
        assertTrue(task.contains("tab a cat"));
        assertFalse(task.contains("Wrong Answer"));
        assertFalse(task.contains("[::-1]"));
        assertFalse(task.contains("Browser tabs"));
        assertTrue(CodingTask.prompt(task).contains("isalnum"));
        assertTrue(CodingTask.prompt(task).contains("c.lower()"));
        assertTrue(CodingTask.needsRevision(task, task + "\n        return filter(str, s)"));
        assertEquals("", CodingTask.fromScreenText("What is the weather?"));
    }

    @Test
    public void rejoinsRetinaEditorLinesWithoutRequiringExamples() {
        String screen = """
                Given a string s, return true if it is a palindrome.
                Ignore case and punctuation.
                Python
                Solution 1
                1 class
                Solution:
                2 def isPalindrome(self,
                s: str) → bool:
                3 return s == s[::-1]
                """;
        String task = CodingTask.fromScreenText(screen);
        assertTrue(task.contains("def isPalindrome(self, s: str) -> bool:"));
        assertTrue(task.contains("Ignore case and punctuation."));
        assertFalse(task.contains("return s =="));
    }

    @Test
    public void combinesNativeStatementAndVisionSignatureWhenLinesAreScrambled() {
        String screen = "Given a string, return true if it is a palindrome.\nSolution 1\nclass\nSolution:\n"
                + "def isPalindrome(self,\nreturn s == s[::-1]\nstr) → bool:";
        String editor = "class Solution:\n    def isPalindrome(self, s: str) -> bool:\n        return s == s[::-1]";
        assertEquals("", CodingTask.fromScreenText(screen));
        String task = CodingTask.combine(screen, editor);
        assertTrue(task.startsWith("Given a string"));
        assertTrue(task.endsWith("def isPalindrome(self, s: str) -> bool:"));
        assertFalse(task.contains("[::-1]"));
    }
}
