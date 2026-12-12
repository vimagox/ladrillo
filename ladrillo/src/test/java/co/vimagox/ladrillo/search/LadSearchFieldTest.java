package co.vimagox.ladrillo.search;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadSearchFieldTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static LadSearchField inScene(LadSearchField f) {
        VBox root = new VBox(f);
        new Scene(root, 300, 100);
        root.applyCss();
        root.layout();
        return f;
    }

    private static KeyEvent key(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type) {
        return new MouseEvent(type, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null);
    }

    @Test
    public void readsAsSearch() throws Exception {
        fx(() -> {
            LadSearchField f = inScene(new LadSearchField());
            assertEquals("Search", f.getPromptText());
            assertTrue(f.getStyleClass().containsAll(java.util.Arrays.asList("lad-search-field", "lad-text-field", "text-field")));
            assertTrue("the magnifier is drawn", f.getChildrenUnmodifiable().contains(f.magnifier()));
            assertTrue(f.getChildrenUnmodifiable().contains(f.clearButton()));
            assertFalse("nothing to clear", f.clearButton().isVisible());
            f.setText("max");
            assertTrue(f.clearButton().isVisible());
            return null;
        });
    }

    @Test
    public void theGlyphsSitInTheRoomLeftForThem() throws Exception {
        fx(() -> {
            LadSearchField f = inScene(new LadSearchField("max"));
            Node m = f.magnifier();
            Node c = f.clearButton();
            double left = f.getInsets().getLeft();
            assertTrue("the magnifier, before the text", m.getBoundsInParent().getMaxX() <= left);
            assertTrue(m.getBoundsInParent().getMinX() > 0);
            assertEquals("a target's width", 24, c.getLayoutBounds().getWidth(), 0.01);
            assertTrue("the clear button, at the end", c.getBoundsInParent().getMaxX() <= f.getWidth());
            assertTrue(c.getBoundsInParent().getMinX() >= f.getWidth() - f.getInsets().getRight() - 2);
            assertEquals("centred", f.getHeight() / 2, c.getBoundsInParent().getMinY() + c.getBoundsInParent().getHeight() / 2, 1);
            return null;
        });
    }

    @Test
    public void theClearButtonEmptiesTheTextAndKeepsTheFocus() throws Exception {
        fx(() -> {
            LadSearchField f = new LadSearchField("max rate");
            TextField other = new TextField();
            Stage stage = new Stage();
            stage.setScene(new Scene(new VBox(f, other), 300, 100));
            stage.show();
            try {
                other.requestFocus();
                Node c = f.clearButton();
                c.fireEvent(mouse(MouseEvent.MOUSE_PRESSED));
                c.fireEvent(mouse(MouseEvent.MOUSE_RELEASED));
                c.fireEvent(mouse(MouseEvent.MOUSE_CLICKED));
                assertEquals("", f.getText());
                assertEquals("", f.getQuery());
                assertTrue("the focus goes to the field", f.isFocused());
                assertFalse(c.isVisible());
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void escapeEmptiesTheTextThenGoesOn() throws Exception {
        fx(() -> {
            LadSearchField f = inScene(new LadSearchField("max"));
            boolean[] reached = {false};
            f.getParent().addEventHandler(KeyEvent.KEY_PRESSED, e -> reached[0] = true);
            f.fireEvent(key(KeyCode.ESCAPE));
            assertEquals("", f.getText());
            assertFalse("taken by the field", reached[0]);
            f.fireEvent(key(KeyCode.ESCAPE));
            assertTrue("with no text, it goes on (a dialog closes)", reached[0]);
            return null;
        });
    }

    @Test
    public void theQueryIsTheTextTrimmed() throws Exception {
        fx(() -> {
            LadSearchField f = inScene(new LadSearchField());
            f.setText("  max rate ");
            assertEquals("max rate", f.getQuery());
            assertEquals("the value is the text as typed", "  max rate ", f.getValue());
            return null;
        });
    }

    @Test
    public void theQueryWaitsForAPauseWhenAsked() throws Exception {
        LadSearchField f = fx(() -> {
            LadSearchField s = inScene(new LadSearchField());
            s.setDebounce(Duration.millis(300));
            s.setText("m");
            s.setText("ma");
            s.setText("max");
            assertEquals("not yet", "", s.getQuery());
            return s;
        });
        Thread.sleep(700);
        assertEquals("max", fx(f::getQuery));
        fx(() -> {
            f.setText("");
            assertEquals("emptied at once", "", f.getQuery());
            return null;
        });
    }

    @Test
    public void aFocusKeyForEachPartOfTheWindow() throws Exception {
        fx(() -> {
            LadSearchField leftSearch = new LadSearchField("old");
            TextField leftOther = new TextField();
            VBox left = new VBox(leftSearch, leftOther);
            LadSearchField rightSearch = new LadSearchField();
            TextField rightOther = new TextField();
            VBox right = new VBox(rightSearch, rightOther);
            HBox window = new HBox(left, right);
            Stage stage = new Stage();
            stage.setScene(new Scene(window, 400, 200));
            stage.show();
            try {
                KeyCombination find = KeyCombination.keyCombination("Shortcut+F");
                Runnable removeLeft = leftSearch.focusOn(find, left);
                rightSearch.focusOn(find, right);
                KeyEvent press = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F, false, false, false, false);
                KeyEvent shortcut = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F,
                        false, !isMac(), false, isMac());   // shift, control, alt, meta: the shortcut is Ctrl, or Cmd on a Mac

                leftOther.requestFocus();
                leftOther.fireEvent(shortcut.copyFor(leftOther, leftOther));
                assertTrue("the key of the part with the focus", leftSearch.isFocused());
                assertEquals("its text selected", "old", leftSearch.getSelectedText());

                rightOther.requestFocus();
                rightOther.fireEvent(shortcut.copyFor(rightOther, rightOther));
                assertTrue(rightSearch.isFocused());

                leftOther.requestFocus();
                leftOther.fireEvent(press.copyFor(leftOther, leftOther));
                assertTrue("F alone is not the key", leftOther.isFocused());

                removeLeft.run();
                leftOther.fireEvent(shortcut.copyFor(leftOther, leftOther));
                assertTrue("removed", leftOther.isFocused());
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void theInnerPartTakesTheKeyAndCanRevealItsField() throws Exception {
        fx(() -> {
            LadSearchField outerSearch = new LadSearchField();
            LadSearchField innerSearch = new LadSearchField();
            innerSearch.setVisible(false);
            TextField inside = new TextField();
            VBox inner = new VBox(innerSearch, inside);
            VBox outer = new VBox(outerSearch, inner);
            Stage stage = new Stage();
            stage.setScene(new Scene(outer, 300, 200));
            stage.show();
            try {
                KeyCombination find = KeyCombination.keyCombination("Shortcut+F");
                outerSearch.focusOn(find, outer);
                innerSearch.focusOn(find, inner, () -> innerSearch.setVisible(true));
                inside.requestFocus();
                inside.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F, false, !isMac(), false, isMac())
                        .copyFor(inside, inside));
                assertTrue("revealed", innerSearch.isVisible());
                assertTrue("the inner one", innerSearch.isFocused());
            } finally {
                stage.hide();
            }
            return null;
        });
    }

    @Test
    public void readOnlyOrDisabledHasNothingToClear() throws Exception {
        fx(() -> {
            LadSearchField f = inScene(new LadSearchField("max"));
            f.setEditable(false);
            assertFalse(f.clearButton().isVisible());
            f.clearQuery();
            assertEquals("max", f.getText());
            f.setEditable(true);
            f.setDisable(true);
            assertFalse(f.clearButton().isVisible());
            return null;
        });
    }

    private static boolean isMac() {
        return System.getProperty("os.name").toLowerCase().contains("mac");
    }

    @Test
    public void rightToLeftTheGlyphsSwapSides() throws Exception {
        fx(() -> {
            LadSearchField f = new LadSearchField("max");
            f.setNodeOrientation(javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);
            inScene(f);
            javafx.geometry.Bounds box = f.localToScene(f.getLayoutBounds());
            double middle = box.getMinX() + box.getWidth() / 2;
            assertTrue("the magnifier at the right", f.magnifier().localToScene(f.magnifier().getLayoutBounds()).getMinX() > middle);
            assertTrue("the clear button at the left", f.clearButton().localToScene(f.clearButton().getLayoutBounds()).getMaxX() < middle);
            return null;
        });
    }
}
