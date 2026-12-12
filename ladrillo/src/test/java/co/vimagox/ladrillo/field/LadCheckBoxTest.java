package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.submit.Submission;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadCheckBoxTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static boolean has(LadCheckBox<?> b, String pseudoClass) {
        return b.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    /** A flag that is 1 when on and 0 when off. */
    private static LadCheckBox<Integer> flag(Integer v) {
        LadCheckBox<Integer> b = new LadCheckBox<>(1, 0, v);
        b.setText("Enabled");
        return b;
    }

    /** Fires {@code e} at the box; returns whether the box consumed it. */
    private static boolean send(LadCheckBox<?> box, Event e) {
        boolean[] consumed = {false};
        javafx.event.EventHandler<Event> probe = x -> consumed[0] = x.isConsumed();
        box.addEventFilter(e.getEventType(), probe);
        box.fireEvent(e);
        box.removeEventFilter(e.getEventType(), probe);
        return consumed[0];
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type) {
        return new MouseEvent(type, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, false, false, false, null);
    }

    @Test
    public void showsItsValueAsCheckedOrNot() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> on = flag(1);
            assertTrue(on.isSelected());
            assertFalse(on.isIndeterminate());
            LadCheckBox<Integer> off = flag(0);
            assertFalse(off.isSelected());
            assertFalse(off.isIndeterminate());
            assertTrue(on.isValid());
            assertFalse(on.isEdited());
            assertTrue(on.getStyleClass().contains("lad-check-box"));
            assertTrue(on.getStyleClass().contains("check-box"));
            return null;
        });
    }

    @Test
    public void aBooleanCheckBoxStartsOffAsACheckBoxDoes() throws Exception {
        fx(() -> {
            LadCheckBox<Boolean> b = LadCheckBox.forBoolean("Remember");
            assertEquals(Boolean.FALSE, b.getValue());
            assertFalse(b.isSelected());
            assertEquals("Remember", b.getText());
            b.fire();
            assertEquals(Boolean.TRUE, b.getValue());
            return null;
        });
    }

    @Test
    public void aClickIsACommitBeforeTheActionRuns() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(0);
            List<Integer> atAction = new ArrayList<>();
            b.setOnAction(e -> atAction.add(b.getValue()));
            b.fire();
            assertEquals(Integer.valueOf(1), b.getValue());
            assertTrue(b.isSelected());
            b.fire();
            assertEquals(Integer.valueOf(0), b.getValue());
            assertEquals("the action sees the new value", java.util.Arrays.asList(1, 0), atAction);
            assertFalse(b.commit());
            return null;
        });
    }

    @Test
    public void anyTwoValuesOfAnyType() throws Exception {
        fx(() -> {
            LadCheckBox<String> b = new LadCheckBox<>("ON", "OFF", "ON");
            assertTrue(b.isSelected());
            b.fire();
            assertEquals("OFF", b.getValue());
            b.setValue("ON");
            assertTrue(b.isSelected());
            return null;
        });
    }

    @Test(expected = IllegalArgumentException.class)
    public void theTwoValuesMustDiffer() throws Exception {
        fx(() -> new LadCheckBox<>("A", "A"));
    }

    @Test
    public void nullIsIndeterminateAndOnlyARequiredCheckMindsIt() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(null);
            assertTrue(b.isIndeterminate());
            assertTrue(b.isValid());
            b.validate("required", Validators.required());
            assertFalse(b.isValid());
            assertTrue(has(b, "invalid"));
            b.fire();                                   // from neither, a click gives the on value
            assertEquals(Integer.valueOf(1), b.getValue());
            assertFalse(b.isIndeterminate());
            assertTrue(b.isValid());
            return null;
        });
    }

    @Test
    public void aValueThatIsNeitherIsAnErrorAndStaysAsItIs() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(2);
            assertTrue(b.isIndeterminate());
            assertFalse(b.isValid());
            assertTrue(has(b, "invalid"));
            assertEquals("Neither of the two values: 2", b.getMessages().get(0).getText());
            assertEquals(Integer.valueOf(2), b.getValue());
            assertEquals("Neither of the two values: 2", b.getTooltip().getText());
            b.setValue(0);
            assertTrue(b.isValid());
            assertNull(b.getTooltip());
            return null;
        });
    }

    @Test
    public void withAllowIndeterminateAPersonMayPickNeither() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(1);
            b.setAllowIndeterminate(true);
            b.fire();
            assertEquals(Integer.valueOf(0), b.getValue());
            b.fire();
            assertNull(b.getValue());
            assertTrue(b.isIndeterminate());
            b.fire();
            assertEquals(Integer.valueOf(1), b.getValue());
            return null;
        });
    }

    @Test
    public void selectedFromCodeIsTakenAsAClick() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(0);
            b.setSelected(true);
            assertEquals(Integer.valueOf(1), b.getValue());
            return null;
        });
    }

    @Test
    public void aSubmittedClickWaitsWithoutInputThenShowsTheAnswer() throws Exception {
        fx(() -> {
            List<Integer> sent = new ArrayList<>();
            Submission<Integer> s = new Submission<>(0, sent::add);
            s.setTimeout(Duration.INDEFINITE);
            LadCheckBox<Integer> b = flag(null);
            s.attach(b);
            assertEquals(Integer.valueOf(0), b.getValue());

            b.fire();
            assertEquals(java.util.Collections.singletonList(1), sent);
            assertEquals("the value is still the answered one", Integer.valueOf(0), b.getValue());
            assertTrue("it shows what was clicked", b.isSelected());
            assertTrue(has(b, "pending"));

            b.fire();                                   // no second click while it waits
            assertTrue(send(b, mouse(MouseEvent.MOUSE_PRESSED)));
            assertTrue(send(b, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false, false, false, false)));
            b.setSelected(false);                       // nor from code
            assertTrue(b.isSelected());
            assertEquals(1, sent.size());

            s.answer(0);                                // the other side says no
            assertFalse(has(b, "pending"));
            assertFalse(b.isSelected());
            assertEquals(Integer.valueOf(0), b.getValue());
            assertFalse(send(b, mouse(MouseEvent.MOUSE_PRESSED)));
            return null;
        });
    }

    @Test
    public void noAnswerInTimeShowsTheOldValueAgain() throws Exception {
        LadCheckBox<Integer> b = fx(() -> {
            Submission<Integer> s = new Submission<>(0, v -> { });
            s.setTimeout(Duration.millis(100));
            LadCheckBox<Integer> x = flag(0);
            s.attach(x);
            x.fire();
            assertTrue(x.isSelected());
            return x;
        });
        Thread.sleep(600);
        fx(() -> {
            assertFalse(b.isSelected());
            assertFalse(has(b, "pending"));
            return null;
        });
    }

    @Test
    public void aHandlerThatDoesNotTakeTheCommitLeavesTheValue() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(0);
            List<Integer> offered = new ArrayList<>();
            b.setCommitHandler(v -> {
                offered.add(v);
                return false;
            });
            b.fire();
            assertEquals(java.util.Collections.singletonList(1), offered);
            assertFalse(b.isSelected());
            assertEquals(Integer.valueOf(0), b.getValue());
            assertFalse(has(b, "pending"));
            return null;
        });
    }

    @Test
    public void aSenderThatAnswersAtOnceLeavesTheBoxIdle() throws Exception {
        fx(() -> {
            Submission<Integer> s = new Submission<>(0);
            s.setSender(s::answer);
            LadCheckBox<Integer> b = flag(0);
            s.attach(b);
            b.fire();
            assertEquals(Integer.valueOf(1), b.getValue());
            assertTrue(b.isSelected());
            assertFalse(has(b, "pending"));
            return null;
        });
    }

    @Test
    public void anAnswerNobodyAskedForShows() throws Exception {
        fx(() -> {
            Submission<Integer> s = new Submission<>(0);
            LadCheckBox<Integer> b = flag(0);
            s.attach(b);
            s.answer(1);
            assertTrue(b.isSelected());
            s.answer(7);
            assertTrue(b.isIndeterminate());
            assertFalse(b.isValid());
            return null;
        });
    }

    @Test
    public void theAppsTooltipAndAccessibleTextAreKept() throws Exception {
        fx(() -> {
            LadCheckBox<Integer> b = flag(0);
            Tooltip own = new Tooltip("Turns it on");
            b.setTooltip(own);
            b.setAccessibleText("Output enabled");
            b.setLabel("Enabled");
            assertEquals("Output enabled", b.getAccessibleText());
            b.setValue(5);
            assertNotSame(own, b.getTooltip());
            b.setValue(1);
            assertSame(own, b.getTooltip());
            return null;
        });
    }
}
