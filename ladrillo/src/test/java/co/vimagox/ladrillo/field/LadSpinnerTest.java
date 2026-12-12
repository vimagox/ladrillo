package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadSpinnerTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static boolean has(Node n, String pseudoClass) {
        return n.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    /** [s] in a scene, with its skin made. */
    private static <T> LadSpinner<T> inScene(LadSpinner<T> s) {
        VBox root = new VBox(s);
        new Scene(root);
        root.applyCss();
        root.layout();
        return s;
    }

    private static LadSpinner<Integer> count(int value) {
        LadSpinner<Integer> s = inScene(LadSpinner.forInteger(0, 10));
        s.setValue(value);
        return s;
    }

    private static LadSpinner<Double> tenths() {
        return inScene(LadSpinner.forDecimal(0, 1, 0.1, "0.00", ""));
    }

    private static void key(LadSpinner<?> s, KeyCode code) {
        s.getEditor().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    /** Types [text] as the person would, replacing what is there. */
    private static void type(LadSpinner<?> s, String text) {
        s.getEditor().selectAll();
        s.getEditor().replaceSelection(text);
    }

    private static List<String> texts(List<Message> messages) {
        List<String> t = new ArrayList<>();
        for (Message m : messages) {
            t.add(m.getText());
        }
        return t;
    }

    @Test
    public void showsItsValueAndTheKeysStep() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            assertEquals("3", s.getEditor().getText());
            assertTrue(s.getStyleClass().containsAll(Arrays.asList("spinner", "lad-spinner")));
            key(s, KeyCode.UP);
            assertEquals(Integer.valueOf(4), s.getValue());
            assertEquals("4", s.getEditor().getText());
            key(s, KeyCode.DOWN);
            key(s, KeyCode.DOWN);
            assertEquals(Integer.valueOf(2), s.getValue());
            key(s, KeyCode.PAGE_UP);
            assertEquals("ten steps, or the last", Integer.valueOf(10), s.getValue());
            assertFalse("at the end, no further", s.increment());
            key(s, KeyCode.PAGE_DOWN);
            assertEquals(Integer.valueOf(0), s.getValue());
            return null;
        });
    }

    @Test
    public void theArrowsStepAndAreOffAtTheEnds() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(9);
            Node up = s.arrows().get(0);
            Node down = s.arrows().get(1);
            up.fireEvent(press());
            assertEquals(Integer.valueOf(10), s.getValue());
            up.fireEvent(release());
            assertTrue("the last step: up is off", up.isDisable());
            assertFalse(down.isDisable());
            down.fireEvent(press());
            down.fireEvent(release());
            assertEquals(Integer.valueOf(9), s.getValue());
            assertFalse(up.isDisable());
            return null;
        });
    }

    @Test
    public void wrapsWhenAsked() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(10);
            s.setWrapAround(true);
            assertFalse(s.arrows().get(0).isDisable());
            s.increment();
            assertEquals(Integer.valueOf(0), s.getValue());
            s.decrement();
            assertEquals(Integer.valueOf(10), s.getValue());
            return null;
        });
    }

    @Test
    public void typedTextIsTakenWhenTheFocusLeaves() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = LadSpinner.forInteger(0, 10);
            TextField other = new TextField();
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(s, other)));
            stage.show();
            try {
                s.requestFocus();
                assertTrue("the editor takes the focus", s.getEditor().isFocused());
                assertTrue("and the spinner shows it", s.isFocused());
                type(s, "7");
                assertEquals("not yet: Enter or leaving takes it", Integer.valueOf(0), s.getValue());
                assertTrue(s.isEdited());
                assertTrue(has(s, "edited"));
                other.requestFocus();
                assertEquals(Integer.valueOf(7), s.getValue());
                assertFalse(s.isEdited());
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void enterTakesTypedTextAndEscapeDropsIt() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            type(s, "8");
            key(s, KeyCode.ENTER);
            assertEquals(Integer.valueOf(8), s.getValue());
            type(s, "5");
            key(s, KeyCode.ESCAPE);
            assertEquals(Integer.valueOf(8), s.getValue());
            assertEquals("8", s.getEditor().getText());
            return null;
        });
    }

    @Test
    public void outOfRangeIsInvalidNeverPulledIn() throws Exception {
        fx(() -> {
            for (LadSpinner.Fit fit : LadSpinner.Fit.values()) {
                LadSpinner<Integer> s = count(3);
                s.setFit(fit);
                type(s, "42");
                key(s, KeyCode.ENTER);
                assertEquals(fit + ": the value stays", Integer.valueOf(3), s.getValue());
                assertEquals(fit + ": as typed", "42", s.getEditor().getText());
                assertFalse(s.isValid());
                assertTrue(has(s, "invalid"));
                assertEquals(Arrays.asList("From 0 to 10"), texts(s.getMessages()));
            }
            return null;
        });
    }

    @Test
    public void aValueBetweenStepsIsKeptByDefault() throws Exception {
        fx(() -> {
            LadSpinner<Double> s = tenths();
            type(s, "0.37");
            key(s, KeyCode.ENTER);
            assertEquals(Double.valueOf(0.37), s.getValue());
            assertTrue(s.isValid());
            s.increment();
            assertEquals("back on the steps", Double.valueOf(0.4), s.getValue());
            return null;
        });
    }

    @Test
    public void nearestRoundsTypedValuesAndRewritesTheText() throws Exception {
        fx(() -> {
            LadSpinner<Double> s = tenths();
            s.setFit(LadSpinner.Fit.NEAREST);
            type(s, "0.37");
            key(s, KeyCode.ENTER);
            assertEquals(Double.valueOf(0.4), s.getValue());
            assertEquals("0.40", s.getEditor().getText());
            s.setValue(0.37);
            assertEquals("a value from code is never rounded", Double.valueOf(0.37), s.getValue());
            assertTrue(s.isValid());
            return null;
        });
    }

    @Test
    public void exactRefusesAValueBetweenSteps() throws Exception {
        fx(() -> {
            LadSpinner<Double> s = tenths();
            s.setFit(LadSpinner.Fit.EXACT);
            type(s, "0.37");
            key(s, KeyCode.ENTER);
            assertEquals(Double.valueOf(0.0), s.getValue());
            assertEquals(Arrays.asList("Not a step: 0.30 or 0.40"), texts(s.getMessages()));
            s.revert();
            s.setValue(0.37);
            assertFalse("from code too", s.isValid());
            return null;
        });
    }

    @Test
    public void theBuiltInChecksCanBeReplaced() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            s.validate("range", s.rangeCheck((first, last) -> "Entre " + first + " et " + last));
            s.setValue(42);
            assertEquals(Arrays.asList("Entre 0 et 10"), texts(s.getMessages()));
            s.getValidators().remove("range");
            assertTrue(s.isValid());
            return null;
        });
    }

    @Test
    public void aStepFromTypedTextTakesTheTextFirst() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            type(s, "7");
            s.increment();
            assertEquals(Integer.valueOf(8), s.getValue());
            type(s, "seven");
            assertFalse("not a value: no step", s.increment());
            assertEquals(Integer.valueOf(8), s.getValue());
            assertEquals("seven", s.getEditor().getText());
            return null;
        });
    }

    @Test
    public void aStepACheckRefusesIsShownNotTaken() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            s.validate("at most 3", Validators.atMost(3));
            assertFalse(s.increment());
            assertEquals(Integer.valueOf(3), s.getValue());
            assertEquals("4", s.getEditor().getText());
            assertTrue(s.isEdited());
            assertEquals(Arrays.asList("At most 3"), texts(s.getMessages()));
            return null;
        });
    }

    @Test
    public void theValueStaysWhenTheStepsChange() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(8);
            s.setSteps(Steps.integers(0, 5, 1));
            assertEquals(Integer.valueOf(8), s.getValue());
            assertEquals(Arrays.asList("From 0 to 5"), texts(s.getMessages()));
            assertTrue("up is off above the range", s.arrows().get(0).isDisable());
            assertTrue(s.commitValue(s.getSteps().nearest(s.getValue())));
            assertEquals(Integer.valueOf(5), s.getValue());
            assertTrue(s.isValid());
            return null;
        });
    }

    @Test
    public void itemsThatChangeAreWatched() throws Exception {
        fx(() -> {
            ObservableList<String> sizes = FXCollections.observableArrayList("Small", "Medium", "Large");
            LadSpinner<String> s = inScene(LadSpinner.of(Steps.items(sizes)));
            s.setFit(LadSpinner.Fit.EXACT);
            s.setValue("Large");
            assertTrue(s.isValid());
            sizes.remove("Large");
            assertEquals("the value stays", "Large", s.getValue());
            assertEquals(Arrays.asList("Not one of the choices"), texts(s.getMessages()));
            assertTrue(s.decrement());
            assertEquals("down from a value not among them: the last", "Medium", s.getValue());
            type(s, "  small ");
            key(s, KeyCode.ENTER);
            assertEquals("typed as shown, case and spaces aside", "Small", s.getValue());
            return null;
        });
    }

    @Test
    public void itemsWithAMeasureRoundToTheNearest() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = inScene(LadSpinner.of(Steps.items(Arrays.asList(100, 200, 400, 800), n -> n),
                    Converters.integer()));
            s.setFit(LadSpinner.Fit.NEAREST);
            type(s, "350");
            key(s, KeyCode.ENTER);
            assertEquals(Integer.valueOf(400), s.getValue());
            type(s, "50");
            key(s, KeyCode.ENTER);
            assertEquals(Arrays.asList("From 100 to 800"), texts(s.getMessages()));
            return null;
        });
    }

    @Test
    public void submittedAStepWaitsForItsAnswer() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            List<Integer> sent = new ArrayList<>();
            Submission<Integer> sub = new Submission<>(3, sent::add);
            sub.setTimeout(Duration.INDEFINITE);
            sub.attach(s);
            key(s, KeyCode.UP);
            assertEquals(Arrays.asList(4), sent);
            assertTrue(s.isPending());
            assertTrue(has(s, "pending"));
            assertEquals("the value is the answer's", Integer.valueOf(3), s.getValue());
            assertEquals("4", s.getEditor().getText());
            assertTrue(s.arrows().get(0).isDisable());
            assertTrue(s.arrows().get(1).isDisable());
            key(s, KeyCode.UP);
            key(s, KeyCode.UP);
            assertEquals("no step while waiting", Arrays.asList(4), sent);
            sub.answer(4);
            assertFalse(s.isPending());
            key(s, KeyCode.UP);
            assertEquals("on from the answered value", Arrays.asList(4, 5), sent);
            return null;
        });
    }

    @Test
    public void heldArrowsRepeatOnlyWithoutAHandler() throws Exception {
        LadSpinner<Integer> s = fx(() -> {
            LadSpinner<Integer> c = count(0);
            c.arrows().get(0).fireEvent(press());
            return c;
        });
        Thread.sleep(800);
        int held = fx(() -> {
            s.arrows().get(0).fireEvent(release());
            return s.getValue();
        });
        assertTrue("held: " + held, held > 2);

        LadSpinner<Integer> h = fx(() -> {
            LadSpinner<Integer> c = count(0);
            c.setCommitHandler(v -> {
                c.setValue(v);
                return true;
            });
            c.arrows().get(0).fireEvent(press());
            return c;
        });
        Thread.sleep(800);
        int once = fx(() -> {
            h.arrows().get(0).fireEvent(release());
            return h.getValue();
        });
        assertEquals(1, once);
    }

    @Test
    public void readOnlyTakesNoStep() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            s.setEditable(false);
            assertTrue(has(s, "read-only"));
            assertFalse(s.increment());
            key(s, KeyCode.UP);
            assertEquals(Integer.valueOf(3), s.getValue());
            assertTrue(s.arrows().get(0).isDisable());
            return null;
        });
    }

    @Test
    public void theAppsTooltipAndAccessibleTextGoToTheEditor() throws Exception {
        fx(() -> {
            LadSpinner<Integer> s = count(3);
            Tooltip own = new Tooltip("How many");
            s.setTooltip(own);
            assertSame(own, s.getEditor().getTooltip());
            s.setValue(42);
            assertEquals("From 0 to 10", s.getEditor().getTooltip().getText());
            s.setValue(4);
            assertSame("the app's again after", own, s.getEditor().getTooltip());
            s.setLabel("Copies");
            assertEquals("Copies", s.getEditor().getAccessibleText());
            return null;
        });
    }

    private static MouseEvent press() {
        return new MouseEvent(MouseEvent.MOUSE_PRESSED, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, false, null);
    }

    private static MouseEvent release() {
        return new MouseEvent(MouseEvent.MOUSE_RELEASED, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, false, false, false, false, false, false, null);
    }

    @Test
    public void itsUnitIsItsEditorsAndInItsMessages() throws Exception {
        fx(() -> {
            LadSpinner<Double> s = LadSpinner.forDecimal(0, 100, 5, "0", "%");
            assertEquals("%", s.getUnit());
            assertEquals(UnitPlacement.INSIDE, s.getUnitPlacement());
            s.setValue(40.0);
            s.getEditor().setText("120 %");
            assertEquals("From 0 % to 100 %", s.getMessages().get(0).getText());
            s.setUnitPlacement(UnitPlacement.IN_TEXT);
            s.getEditor().setText("45");
            ((LadTextField<?>) s.getEditor()).commit();
            assertEquals("45 %", s.getEditor().getText());
            assertSame(s, s.unitLabel().getLabelFor());
            return null;
        });
    }
}
