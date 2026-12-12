package co.vimagox.ladrillo.field;

import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;
import co.vimagox.ladrillo.submit.Submission;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadTextFieldTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** A field that takes the edit on Enter or leaving, as a submitted one does: most tests are about that edit. */
    private static LadTextField<Double> kilos(double v) {
        LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
        f.setCommitPolicy(LadTextField.CommitPolicy.ENTER_OR_FOCUS_LOSS);
        f.setValue(v);
        return f;
    }

    /** Presses {@code key} on the field; returns whether the field consumed it. */
    private static boolean press(LadTextField<?> field, KeyCode key) {
        boolean[] consumed = {false};
        javafx.event.EventHandler<KeyEvent> probe = e -> consumed[0] = e.isConsumed();
        field.addEventFilter(KeyEvent.KEY_PRESSED, probe);
        field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
        field.removeEventFilter(KeyEvent.KEY_PRESSED, probe);
        return consumed[0];
    }

    private static boolean has(LadTextField<?> f, String pseudoClass) {
        return f.getPseudoClassStates().contains(PseudoClass.getPseudoClass(pseudoClass));
    }

    @Test
    public void showsItsValueThroughItsConverter() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            assertEquals("2.5", f.getText());
            assertFalse(f.isEdited());
            assertTrue(f.isValid());
            assertTrue(f.getStyleClass().contains("lad-text-field"));
            assertTrue(f.getStyleClass().contains("text-field"));
            return null;
        });
    }

    @Test
    public void enterTakesTheEdit() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            List<Double> seen = new ArrayList<>();
            f.valueProperty().addListener((o, was, now) -> seen.add(now));
            f.setText("3.75");
            assertTrue(f.isEdited());
            assertTrue(has(f, "edited"));
            press(f, KeyCode.ENTER);
            assertEquals(Double.valueOf(3.75), f.getValue());
            assertEquals("3.75", f.getText());
            assertFalse(f.isEdited());
            assertFalse(has(f, "edited"));
            assertEquals(1, seen.size());
            return null;
        });
    }

    @Test
    public void textThatIsNotAValueIsInvalidAndEnterLeavesItAsTyped() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setText("12a");
            assertFalse(f.isValid());
            assertTrue(has(f, "invalid"));
            assertEquals("Not a number", f.getMessages().get(0).getText());
            assertEquals("Not a number", f.getTooltip().getText());
            assertTrue("Enter is consumed, so a default button does not act", press(f, KeyCode.ENTER));
            assertEquals(Double.valueOf(2.5), f.getValue());
            assertEquals("12a", f.getText());
            return null;
        });
    }

    @Test
    public void outOfRangeIsInvalidWithItsMessageAndNeverClamped() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.validate("max", Validators.atMost(5));
            f.setText("9");
            assertFalse(f.commit());
            assertEquals("At most 5", f.getMessages().get(0).getText());
            assertEquals(Double.valueOf(2.5), f.getValue());
            assertEquals("9", f.getText());
            return null;
        });
    }

    @Test
    public void aWarningIsShownButDoesNotStopTheCommit() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.validate("high", Validators.rule(v -> v <= 4, Message.warning("Above 4")));
            f.setText("4.5");
            assertTrue(f.isValid());
            assertTrue(has(f, "warning"));
            assertTrue(f.commit());
            assertEquals(Double.valueOf(4.5), f.getValue());
            assertTrue("the value itself is still flagged", has(f, "warning"));
            return null;
        });
    }

    @Test
    public void escapeDropsTheEditAndOtherwiseGoesOn() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            assertFalse("nothing to drop: Escape goes on (to close a dialog)", press(f, KeyCode.ESCAPE));
            f.setText("8");
            assertTrue(press(f, KeyCode.ESCAPE));
            assertEquals("2.5", f.getText());
            assertFalse(f.isEdited());
            return null;
        });
    }

    @Test
    public void anEmptyFieldIsNullAndOnlyARequiredCheckMindsIt() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.validate("max", Validators.atMost(5));
            f.setText("");
            assertTrue(f.isValid());
            assertTrue(f.commit());
            assertNull(f.getValue());
            f.validate("required", Validators.required());
            assertFalse(f.isValid());
            assertEquals("Required", f.getMessages().get(0).getText());
            return null;
        });
    }

    @Test
    public void anotherWayToWriteTheSameValueChangesNothing() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            List<Double> seen = new ArrayList<>();
            f.valueProperty().addListener((o, was, now) -> seen.add(now));
            f.setText("2.50");
            assertFalse(f.commit());
            assertEquals("2.5", f.getText());
            assertTrue(seen.isEmpty());
            return null;
        });
    }

    @Test
    public void aValueWithMoreDigitsThanShownIsKeptAsGiven() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(1.23456);
            assertEquals("1.235", f.getText());
            assertFalse(f.isEdited());
            assertFalse(f.commit());
            assertEquals(Double.valueOf(1.23456), f.getValue());
            return null;
        });
    }

    @Test
    public void aValueFromCodeShowsUnlessThePersonIsTyping() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setValue(3.0);
            assertEquals("3.0", f.getText());
            f.setText("7");
            f.setValue(4.0);
            assertEquals("the typing stays", "7", f.getText());
            assertTrue(f.isEdited());
            press(f, KeyCode.ESCAPE);
            assertEquals("4.0", f.getText());
            return null;
        });
    }

    @Test
    public void aCheckWithABoundChecksAgainWhenTheBoundMoves() throws Exception {
        fx(() -> {
            SimpleObjectProperty<Number> max = new SimpleObjectProperty<>(5);
            LadTextField<Double> f = kilos(3);
            f.validate("max", Validators.atMost(max, b -> "At most " + b));
            assertTrue(f.isValid());
            max.set(2);
            assertFalse(f.isValid());
            assertTrue(has(f, "invalid"));
            f.getValidators().remove("max");
            max.set(1);
            assertTrue(f.isValid());
            return null;
        });
    }

    @Test
    public void everyChangeCommitsEachValidEdit() throws Exception {
        fx(() -> {
            LadTextField<Integer> f = LadTextField.forInteger();
            f.setCommitPolicy(LadTextField.CommitPolicy.EVERY_CHANGE);
            f.setText("1");
            f.setText("12");
            f.setText("12x");
            assertEquals(Integer.valueOf(12), f.getValue());
            assertEquals("12x", f.getText());
            return null;
        });
    }

    @Test
    public void aSubmittedEditWaitsWithoutInputThenShowsTheAnswer() throws Exception {
        fx(() -> {
            List<Double> sent = new ArrayList<>();
            Submission<Double> s = new Submission<>(2.5, sent::add);
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            s.attach(f);
            assertEquals("2.5", f.getText());
            f.setText("4");
            assertTrue(f.commit());
            assertEquals(1, sent.size());
            assertTrue(has(f, "pending"));
            f.replaceSelection("9");
            f.deletePreviousChar();
            assertEquals("no input while it waits", "4.0", f.getText());
            assertTrue("editable stays the app's", f.isEditable());
            assertFalse(has(f, "edited"));
            assertFalse(has(f, "read-only"));
            assertEquals("4.0", f.getText());
            assertEquals("the value is still the answered one", Double.valueOf(2.5), f.getValue());
            assertFalse("no second request", f.commit());
            s.answer(3.9);                                   // corrected
            assertFalse(has(f, "pending"));
            f.positionCaret(f.getText().length());
            f.replaceSelection("!");
            assertEquals("input again once answered", "3.9!", f.getText());
            f.revert();
            assertEquals(Double.valueOf(3.9), f.getValue());
            assertEquals("3.9", f.getText());
            return null;
        });
    }

    @Test
    public void noAnswerInTimeShowsTheOldValueAgain() throws Exception {
        LadTextField<Double> f = fx(() -> {
            Submission<Double> s = new Submission<>(2.5, v -> { });
            s.setTimeout(Duration.millis(100));
            LadTextField<Double> x = LadTextField.forDecimal("0.0##", "kg");
            s.attach(x);
            x.setText("4");
            x.commit();
            return x;
        });
        Thread.sleep(600);
        fx(() -> {
            assertEquals("2.5", f.getText());
            assertFalse(has(f, "pending"));
            assertTrue(f.isEditable());
            return null;
        });
    }

    @Test
    public void anAnswerWhileThePersonTypesLeavesTheTyping() throws Exception {
        fx(() -> {
            Submission<Double> s = new Submission<>(2.5, v -> { });
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            s.attach(f);
            f.setText("6");
            s.answer(3.0);
            assertEquals("6", f.getText());
            assertEquals(Double.valueOf(3.0), f.getValue());
            assertTrue(f.isEdited());
            s.answer(4.0);
            press(f, KeyCode.ESCAPE);
            assertEquals("4.0", f.getText());
            return null;
        });
    }

    @Test
    public void aSenderThatAnswersAtOnceLeavesTheFieldIdle() throws Exception {
        fx(() -> {
            Submission<Double> s = new Submission<>(2.5);
            s.setSender(v -> s.answer(Math.min(v, 5.0)));
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            s.attach(f);
            f.setText("9");
            press(f, KeyCode.ENTER);
            assertEquals(Double.valueOf(5.0), f.getValue());
            assertEquals("5.0", f.getText());
            assertTrue(f.isEditable());
            assertFalse(has(f, "pending"));
            return null;
        });
    }

    @Test
    public void readOnlyStaysReadOnlyAfterARequest() throws Exception {
        fx(() -> {
            Submission<Double> s = new Submission<>(2.5, v -> { });
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            s.attach(f);
            f.setText("4");
            f.commit();
            f.setEditable(false);                            // the app makes it read-only while the request is out
            s.answer(4.0);
            assertFalse(f.isEditable());
            assertTrue(has(f, "read-only"));
            s.answer(5.0);
            assertEquals("a read-only field shows every answer", "5.0", f.getText());
            return null;
        });
    }

    @Test
    public void leavingTheFieldTakesTheEdit() throws Exception {
        fx(() -> {
            LadTextField<Double> a = kilos(2.5);
            LadTextField<Double> b = kilos(1.0);
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(a, b)));
            stage.show();
            try {
                a.requestFocus();
                a.setText("3");
                b.requestFocus();
                assertEquals(Double.valueOf(3.0), a.getValue());
                b.setText("abc");
                a.requestFocus();
                assertEquals("an error is left as typed, not dropped", "abc", b.getText());
                assertEquals(Double.valueOf(1.0), b.getValue());
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void itsLabelIsItsAccessibleTextAndItsMessagesItsHelp() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setLabel("Level");
            f.setHelp("The level to hold");
            assertEquals("Level, kg", f.getAccessibleText());
            assertEquals("The level to hold", f.getAccessibleHelp());
            f.setText("x");
            assertEquals("Not a number", f.getAccessibleHelp());
            return null;
        });
    }

    // ---- as a plain field (no commit handler, the default policy)

    @Test
    public void onItsOwnTheValueFollowsTheTextWithoutRewritingIt() throws Exception {
        fx(() -> {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setValue(2.5);
            List<Double> seen = new ArrayList<>();
            f.valueProperty().addListener((o, was, now) -> seen.add(now));
            f.setText("3");
            assertEquals(Double.valueOf(3.0), f.getValue());
            assertEquals("what the person typed stays as typed", "3", f.getText());
            assertFalse("text that is the value is no edit", f.isEdited());
            assertFalse(has(f, "edited"));
            f.setText("3.5x");
            assertTrue(has(f, "invalid"));
            assertEquals("text that is not a value leaves the value alone", Double.valueOf(3.0), f.getValue());
            f.setText("3.5");
            assertEquals(Double.valueOf(3.5), f.getValue());
            assertEquals(java.util.Arrays.asList(3.0, 3.5), seen);
            assertFalse("Enter goes on, as on a TextField (onAction, a default button)", press(f, KeyCode.ENTER));
            assertEquals("Enter writes it the value's way", "3.5", f.getText());
            assertFalse("nothing to drop: Escape goes on", press(f, KeyCode.ESCAPE));
            return null;
        });
    }

    @Test
    public void onItsOwnAValueFromCodeShowsOverTextThatIsTheValue() throws Exception {
        fx(() -> {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setText("3");
            f.setValue(4.0);
            assertEquals("4.0", f.getText());
            return null;
        });
    }

    @Test
    public void aCommitHandlerTakesTheCommitsInPlaceOfTheValueAndWaitsForEnter() throws Exception {
        fx(() -> {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setValue(2.5);
            List<Double> taken = new ArrayList<>();
            f.setCommitHandler(v -> taken.add(v));
            f.setText("3");
            assertTrue("with a handler the edit waits", f.isEdited());
            assertTrue(taken.isEmpty());
            press(f, KeyCode.ENTER);
            assertEquals(java.util.Collections.singletonList(3.0), taken);
            assertEquals("the handler sets the value, not the field", Double.valueOf(2.5), f.getValue());
            return null;
        });
    }

    @Test
    public void anAppCanHoldAFieldPending() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setPending(true);
            assertTrue(has(f, "pending"));
            f.replaceSelection("9");
            assertEquals("2.5", f.getText());
            assertFalse(f.commit());
            f.setPending(false);
            f.selectAll();
            f.replaceSelection("7");
            assertEquals("7", f.getText());
            return null;
        });
    }

    @Test
    public void aDetachedSubmissionLeavesAPlainField() throws Exception {
        fx(() -> {
            Submission<Double> s = new Submission<>(2.5, v -> { });
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            s.attach(f);
            assertNotNull(f.getCommitHandler());
            s.detach(f);
            assertNull(f.getCommitHandler());
            f.setText("4");
            assertEquals(Double.valueOf(4.0), f.getValue());
            s.answer(1.0);
            assertEquals("a detached field no longer follows the answers", Double.valueOf(4.0), f.getValue());
            return null;
        });
    }

    @Test(expected = IllegalStateException.class)
    public void aFieldWhoseCommitsGoElsewhereIsNotAttached() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setCommitHandler(v -> true);
            new Submission<>(2.5, v -> { }).attach(f);
            return null;
        });
    }

    // ---- what the app set stays the app's

    @Test
    public void theAppsAccessibleTextIsKept() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setAccessibleText("Output level");
            f.setLabel("Level");
            assertEquals("Output level", f.getAccessibleText());
            f.setAccessibleText(null);
            f.setLabel("Level 2");
            assertEquals("without the app's, the label", "Level 2, kg", f.getAccessibleText());
            return null;
        });
    }

    @Test
    public void theAppsTooltipComesBackWhenTheMessagesGo() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            Tooltip mine = new Tooltip("The level to hold");
            f.setTooltip(mine);
            f.setText("x");
            assertEquals("Not a number", f.getTooltip().getText());
            press(f, KeyCode.ESCAPE);
            assertSame(mine, f.getTooltip());
            return null;
        });
    }

    @Test
    public void theAppsAccessibleHelpComesBackWhenTheMessagesGo() throws Exception {
        fx(() -> {
            LadTextField<Double> f = kilos(2.5);
            f.setHelp("from the field's help");
            f.setAccessibleHelp("the app's own");
            f.setText("x");
            assertEquals("Not a number", f.getAccessibleHelp());
            press(f, KeyCode.ESCAPE);
            assertEquals("the app's own", f.getAccessibleHelp());
            return null;
        });
    }

    private static <F extends javafx.scene.Parent> F laidOut(F node) {
        VBox root = new VBox(node);
        new Scene(root, 300, 100);
        root.applyCss();
        root.layout();
        return node;
    }

    @Test
    public void theUnitIsDrawnInsideTheBoxByDefault() throws Exception {
        fx(() -> {
            LadTextField<Double> f = laidOut(LadTextField.forDecimal("0.0##", "kg"));
            f.setValue(2.5);
            assertEquals(UnitPlacement.INSIDE, f.getUnitPlacement());
            assertEquals("the text is the number", "2.5", f.getText());
            f.getParent().layout();
            javafx.scene.text.Text unit = f.unitNode();
            assertTrue(f.getChildrenUnmodifiable().contains(unit));
            assertTrue(unit.isVisible());
            assertEquals("kg", unit.getText());
            javafx.geometry.Bounds b = unit.getBoundsInParent();
            assertEquals("at the end of the box, before the padding", f.getWidth() - f.snappedRightInset() + f.getBorder().getInsets().getRight(),
                    b.getMaxX(), 1.5);
            assertTrue("the text area stops before it", f.snappedRightInset() > unit.getLayoutBounds().getWidth());
            return null;
        });
    }

    @Test
    public void theUnitIsReadTypedOrNot() throws Exception {
        fx(() -> {
            for (UnitPlacement where : UnitPlacement.values()) {
                LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
                f.setUnitPlacement(where);
                for (String typed : new String[]{"2.5", "2.5 kg", "2.5kg", " 2.5  kg "}) {
                    f.setText(typed);
                    assertEquals(where + ": " + typed, Double.valueOf(2.5), f.getValue());
                    f.setValue(1.0);
                }
                f.setText("2.5 g");
                assertFalse(where + ": another unit is not a number", f.isValid());
                f.setText("2.5 KG");
                assertFalse(where + ": a unit is written one way", f.isValid());
            }
            return null;
        });
    }

    @Test
    public void inTheTextTheUnitIsWrittenAfterTheNumber() throws Exception {
        fx(() -> {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setValue(2.5);
            f.setUnitPlacement(UnitPlacement.IN_TEXT);
            assertEquals("2.5 kg", f.getText());
            assertFalse(f.isEdited());
            f.setUnitPlacement(UnitPlacement.OUTSIDE);
            assertEquals("2.5", f.getText());
            f.setText("3");
            f.setUnitPlacement(UnitPlacement.IN_TEXT);
            assertEquals("an edit stays as typed", "3", f.getText());
            f.setUnit("g");
            assertEquals("3", f.getText());
            return null;
        });
    }

    @Test
    public void outsideTheFieldDrawsNoUnitAndGivesALabel() throws Exception {
        fx(() -> {
            LadTextField<Double> f = laidOut(LadTextField.forDecimal("0.0##", "kg"));
            double inside = f.prefWidth(-1);
            f.setUnitPlacement(UnitPlacement.OUTSIDE);
            f.getParent().layout();
            assertFalse(f.unitNode().isVisible());
            assertTrue("the box gives back the unit's room", f.prefWidth(-1) < inside);
            javafx.scene.control.Label l = f.unitLabel();
            assertEquals("kg", l.getText());
            assertSame(f, l.getLabelFor());
            assertTrue(l.getStyleClass().contains("lad-unit"));
            f.setUnit("g");
            assertEquals("it follows the unit", "g", l.getText());
            return null;
        });
    }

    @Test
    public void noUnitNoRoom() throws Exception {
        fx(() -> {
            LadTextField<Double> withUnit = laidOut(LadTextField.forDecimal("0.0##", "kg"));
            LadTextField<Double> without = laidOut(LadTextField.forDecimal("0.0##", ""));
            assertFalse(without.unitNode().isVisible());
            assertNull(without.getBorder());
            assertTrue(withUnit.prefWidth(-1) > without.prefWidth(-1));
            withUnit.setUnit("");
            assertNull("the room goes with the unit", withUnit.getBorder());
            LadTextField<String> text = LadTextField.forText();
            text.setText("  as typed ");
            assertEquals("no unit: the text is the converter's as typed", "  as typed ", text.getValue());
            return null;
        });
    }

    @Test
    public void rightToLeftTheUnitIsAtTheLeft() throws Exception {
        fx(() -> {
            LadTextField<Double> f = LadTextField.forDecimal("0.0##", "kg");
            f.setValue(2.5);
            f.setNodeOrientation(javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);
            laidOut(f);
            f.getParent().layout();
            javafx.geometry.Bounds unit = f.unitNode().localToScene(f.unitNode().getLayoutBounds());
            javafx.geometry.Bounds box = f.localToScene(f.getLayoutBounds());
            javafx.scene.Node text = f.lookup(".text");
            javafx.geometry.Bounds number = text.localToScene(text.getLayoutBounds());
            assertTrue("in the left half: " + unit + " of " + box, unit.getMaxX() < box.getMinX() + box.getWidth() / 2);
            assertTrue("left of the number: " + unit + ", " + number, unit.getMaxX() <= number.getMinX());
            return null;
        });
    }
}
