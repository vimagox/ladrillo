package co.vimagox.ladrillo.field;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class StepsTest {

    @Test
    public void integersStepAndStopAtTheEnds() {
        Steps<Integer> s = Steps.integers(0, 10, 1);
        assertEquals(Integer.valueOf(0), s.first());
        assertEquals(Integer.valueOf(10), s.last());
        assertEquals(Integer.valueOf(4), s.step(3, 1));
        assertEquals(Integer.valueOf(2), s.step(3, -1));
        assertEquals("fewer than asked remain: the last", Integer.valueOf(10), s.step(5, 10));
        assertNull("already the last", s.step(10, 1));
        assertNull("already the first", s.step(0, -1));
        assertEquals("from nothing, up: the first", Integer.valueOf(0), s.step(null, 1));
        assertEquals("from nothing, down: the last", Integer.valueOf(10), s.step(null, -1));
    }

    @Test
    public void aMaximumOffTheStepsIsNotAStep() {
        Steps<Integer> s = Steps.integers(0, 10, 3);
        assertEquals(Integer.valueOf(9), s.last());
        assertFalse(s.contains(10));
        assertTrue(s.contains(9));
        assertFalse("beyond the last step is out of range", s.inRange(10));
    }

    @Test
    public void fromAValueBetweenStepsTheFirstStepIsTheNearestThatWay() {
        Steps<Integer> s = Steps.integers(0, 10, 5);
        assertFalse(s.contains(3));
        assertEquals(Integer.valueOf(5), s.step(3, 1));
        assertEquals(Integer.valueOf(0), s.step(3, -1));
        assertEquals(Integer.valueOf(10), s.step(3, 2));
        assertEquals(Integer.valueOf(5), s.nearest(3));
        assertEquals(Integer.valueOf(0), s.nearest(2));
    }

    @Test
    public void fromOutsideTheRangeStepsComeBackIn() {
        Steps<Integer> s = Steps.integers(0, 10, 1);
        assertFalse(s.inRange(-4));
        assertFalse(s.inRange(42));
        assertEquals(Integer.valueOf(0), s.step(-4, 1));
        assertNull("below, going down", s.step(-4, -1));
        assertEquals(Integer.valueOf(10), s.step(42, -1));
        assertNull("above, going up", s.step(42, 1));
        assertEquals("nearest is an end", Integer.valueOf(10), s.nearest(42));
    }

    @Test
    public void decimalsAreExactInDecimal() {
        Steps<Double> s = Steps.decimals(0, 1, 0.1);
        Double v = 0.0;
        for (int i = 0; i < 3; i++) {
            v = s.step(v, 1);
        }
        assertEquals(Double.valueOf(0.3), v);
        assertTrue(s.contains(0.3));
        assertTrue(s.contains(1.0));
        assertFalse(s.contains(0.37));
        assertEquals(Double.valueOf(0.4), s.nearest(0.37));
        assertEquals(Double.valueOf(0.4), s.step(0.37, 1));
        assertEquals(Double.valueOf(0.3), s.step(0.37, -1));
        assertEquals(Double.valueOf(1.0), s.last());
        assertTrue(s.inRange(1.0));
        assertFalse(s.inRange(1.05));
    }

    @Test
    public void decimalsBelowZero() {
        Steps<Double> s = Steps.decimals(-1, 1, 0.25);
        assertEquals(Double.valueOf(-0.75), s.step(-1.0, 1));
        assertEquals("no -0", "0.0", String.valueOf(s.step(-0.25, 1)));
        assertEquals(Double.valueOf(1.0), s.last());
    }

    @Test
    public void itemsWithoutAMeasureMatchOrNot() {
        Steps<String> s = Steps.items(Arrays.asList("Low", "Mid", "High"));
        assertEquals("Mid", s.step("Low", 1));
        assertNull(s.step("High", 1));
        assertNull("cannot measure", s.nearest("Max"));
        assertTrue("no range to be outside of", s.inRange("Max"));
        assertEquals("not an item, up: the first", "Low", s.step("Max", 1));
        assertEquals("not an item, down: the last", "High", s.step("Max", -1));
    }

    @Test
    public void itemsWithAMeasureHaveANearest() {
        Steps<Integer> s = Steps.items(Arrays.asList(100, 200, 400, 800, 1600), n -> n);
        assertEquals(Integer.valueOf(400), s.nearest(350));
        assertEquals(Integer.valueOf(200), s.nearest(250));
        assertEquals("as close to both: the first", Integer.valueOf(200), s.nearest(300));
        assertEquals(Integer.valueOf(400), s.step(300, 1));
        assertEquals(Integer.valueOf(200), s.step(300, -1));
        assertTrue(s.inRange(1600));
        assertFalse(s.inRange(50));
        assertFalse(s.contains(300));
    }

    @Test
    public void aListThatGoesDownByItsMeasure() {
        Steps<Integer> s = Steps.items(Arrays.asList(400, 200, 100), n -> n);
        assertEquals("up the list is down the measure", Integer.valueOf(100), s.step(150, 1));
        assertEquals(Integer.valueOf(200), s.step(150, -1));
    }

    @Test
    public void itemsThatAreNotNumbersMeasureByOne() {
        List<String> sizes = Arrays.asList("Small", "Medium", "Large");
        Steps<String> s = Steps.items(sizes, sizes::indexOf);
        assertEquals("Medium", s.nearest("Medium"));
        assertEquals("Large", s.step("Medium", 1));
    }

    @Test
    public void anObservableListIsWatched() {
        ObservableList<String> list = FXCollections.observableArrayList("Low", "Mid");
        assertEquals(Collections.singletonList(list), Steps.items(list).dependencies());
        assertTrue(Steps.items(Arrays.asList("Low")).dependencies().isEmpty());
        assertTrue(Steps.integers(0, 1, 1).dependencies().isEmpty());
    }

    @Test
    public void noItemsNoSteps() {
        Steps<String> s = Steps.items(Collections.<String>emptyList());
        assertNull(s.first());
        assertNull(s.step(null, 1));
        assertNull(s.step("Low", -1));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aStepMustMove() {
        Steps.integers(0, 10, 0);
    }
}
