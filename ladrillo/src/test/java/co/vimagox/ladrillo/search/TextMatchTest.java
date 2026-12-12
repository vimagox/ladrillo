package co.vimagox.ladrillo.search;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class TextMatchTest {

    private static String marked(TextMatch m, String text) {
        StringBuilder b = new StringBuilder(text);
        List<TextMatch.Span> spans = m.spans(text);
        for (int i = spans.size() - 1; i >= 0; i--) {
            b.insert(spans.get(i).getEnd(), ']');
            b.insert(spans.get(i).getStart(), '[');
        }
        return b.toString();
    }

    @Test
    public void everyWordInAnyOrderCaseAside() {
        TextMatch m = TextMatch.of("rate max");
        assertTrue(m.matches("Max rate"));
        assertTrue(m.matches("the RATE, at its max"));
        assertFalse("every word", m.matches("Max speed"));
        assertFalse(m.matches(null));
    }

    @Test
    public void spansAreInTheTextAsGiven() {
        assertEquals("[Max] [rate]", marked(TextMatch.of("rate max"), "Max rate"));
        assertEquals("every place", "[ban]ana [ban]d", marked(TextMatch.of("ban"), "banana band"));
        assertEquals("touching ones are joined", "b[anana]", marked(TextMatch.of("ana"), "banana"));
        assertEquals("no match, no marks", Collections.emptyList(), TextMatch.of("x").spans("banana"));
    }

    @Test
    public void separatorsAsideWhenAsked() {
        TextMatch m = TextMatch.of("maxrate").ignoringSeparators();
        assertTrue(m.matches("max_rate"));
        assertTrue(m.matches("Max Rate"));
        assertTrue(m.matches("max-rate"));
        assertTrue("the query's too", TextMatch.of("max rate").ignoringSeparators().matches("maxrate"));
        assertFalse(TextMatch.of("maxrate").matches("max_rate"));
        assertEquals("the separator inside is marked", "the [max_rate] here", marked(m, "the max_rate here"));
    }

    @Test
    public void accentsAsideWhenAsked() {
        assertFalse(TextMatch.of("cafe").matches("Café"));
        TextMatch m = TextMatch.of("cafe").ignoringAccents();
        assertTrue(m.matches("Café"));
        assertEquals("[Café] noir", marked(m, "Café noir"));
        assertTrue("an accent in the query too", TextMatch.of("café").ignoringAccents().matches("CAFE"));
    }

    @Test
    public void caseDoesNotDependOnTheMachinesLanguage() {
        assertTrue(TextMatch.of("title").matches("TITLE"));
        assertTrue(TextMatch.of("TITLE").matches("title"));
    }

    @Test
    public void aBlankQueryMatchesEverythingAndMarksNothing() {
        for (String q : Arrays.asList("", "   ", null)) {
            TextMatch m = TextMatch.of(q);
            assertTrue(m.isBlank());
            assertTrue(m.matches("anything"));
            assertTrue(m.matches(null));
            assertTrue(m.spans("anything").isEmpty());
        }
        assertTrue("separators only", TextMatch.of(" _- ").ignoringSeparators().isBlank());
    }

    @Test
    public void optionsKeepTheQuery() {
        TextMatch m = TextMatch.of("Max rate").ignoringSeparators().ignoringAccents();
        assertEquals("Max rate", m.getQuery());
        assertTrue(m.matches("máx_rate"));
    }
}
