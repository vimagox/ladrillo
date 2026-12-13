package co.vimagox.ladrillo.nav;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class NavHistoryTest {

    @Test
    public void backAndForwardAsABrowser() {
        NavHistory<String> h = new NavHistory<>();
        assertFalse(h.canGoBackProperty().get());
        h.go("a");
        h.go("b");
        h.go("c");
        assertEquals("b", h.back());
        assertEquals("a", h.back());
        assertNull(h.back());
        assertTrue(h.canGoForwardProperty().get());
        h.go("d");
        assertFalse("a new place drops the steps forward", h.canGoForwardProperty().get());
        assertEquals(Arrays.asList("a"), h.getBackList());
        h.go("d");
        assertEquals("the place on show again: no step", Arrays.asList("a"), h.getBackList());
        h.replace("e");
        assertEquals("a replacement is not a step", Arrays.asList("a"), h.getBackList());
        assertEquals("e", h.getPlace());
    }

    @Test
    public void recentOncePerPlaceLatestFirstAndSameByKey() {
        NavHistory<String> h = new NavHistory<>(String::toLowerCase);
        h.recentLimitProperty().set(3);
        for (String p : Arrays.asList("a", "b", "A", "c", "d")) {
            h.go(p);
        }
        assertEquals(Arrays.asList("d", "c", "A"), h.getRecent());
        h.limitProperty().set(2);
        assertEquals(2, h.getBackList().size());
    }

    @Test
    public void placesThatGoAwayLeaveEveryListAndBackSkipsThem() {
        NavHistory<String> h = new NavHistory<>();
        h.go("a");
        h.go("gone");
        h.go("b");
        h.pin("gone");
        h.pin("a");
        h.remove("gone");
        assertEquals("a", h.back());
        assertEquals(Arrays.asList("a"), h.getPinned());
        assertFalse(h.getRecent().contains("gone"));
    }

    @Test
    public void pinnedInTheirOrderAndSavedAsText() {
        NavHistory<String> h = new NavHistory<>();
        h.pin("a");
        h.pin("b");
        h.pin("a");
        h.pin("c");
        h.movePin("c", 0);
        assertEquals(Arrays.asList("c", "a", "b"), h.getPinned());
        h.go("x");
        NavHistory.Snapshot s = h.snapshot(p -> p.toUpperCase());
        NavHistory<String> again = new NavHistory<>();
        again.restore(s, t -> t.equals("B") ? null : t.toLowerCase());
        assertEquals("a key that no longer resolves is skipped", Arrays.asList("c", "a"), again.getPinned());
        assertEquals(Arrays.asList("x"), again.getRecent());
    }
}
