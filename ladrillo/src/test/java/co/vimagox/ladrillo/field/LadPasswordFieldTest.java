package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadPasswordFieldTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static Stage show(javafx.scene.Parent root) {
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 300, 120));
        stage.show();
        root.applyCss();
        root.layout();
        return stage;
    }

    private static KeyEvent pressed(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    private static KeyEvent typed(String c, boolean shift) {
        return new KeyEvent(KeyEvent.KEY_TYPED, c, "", KeyCode.UNDEFINED, shift, false, false, false);
    }

    @Test
    public void hiddenUntilShownAndHiddenAgainWhenTheFocusLeaves() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            LadPasswordField p = new LadPasswordField();
            Button other = new Button("Other");
            Stage stage = show(new VBox(p, other));
            p.requestFocus();
            p.editor().replaceText(0, 0, "abc123");
            assertTrue(p.editor() instanceof PasswordField);
            assertEquals("abc123", p.getValue());
            assertEquals("Show password", p.revealButton().getAccessibleText());
            p.editor().positionCaret(3);
            p.revealButton().fire();
            assertTrue(p.isRevealed());
            assertTrue(p.editor() instanceof TextField && !(p.editor() instanceof PasswordField));
            assertEquals("abc123", p.editor().getText());
            assertEquals("the caret stays", 3, p.editor().getCaretPosition());
            assertEquals("Hide password", p.revealButton().getAccessibleText());
            assertTrue(p.getPseudoClassStates().contains(PseudoClass.getPseudoClass("revealed")));
            p.editor().selectAll();
            p.editor().copy();
            p.editor().cut();
            assertEquals("never cut", "abc123", p.getText());
            other.requestFocus();
            assertFalse("hidden again", p.isRevealed());
            p.setRevealable(false);
            p.setRevealed(true);
            assertFalse(p.isRevealed());
            assertFalse(p.revealButton().isVisible());
            stage.hide();
            Words.reset();
            return null;
        });
    }

    @Test
    public void checksAndASubmissionTakeItOnEnterOnly() throws Exception {
        fx(() -> {
            LadPasswordField p = new LadPasswordField();
            p.validate("long", Validators.<String>rule(s -> s != null && s.length() >= 8, Message.error("At least 8 characters")));
            List<String> sent = new ArrayList<>();
            p.setCommitHandler(v -> {
                sent.add(v);
                return true;
            });
            Button other = new Button("Other");
            Stage stage = show(new VBox(p, other));
            p.requestFocus();
            p.setText("short");
            assertTrue(p.isEdited());
            assertFalse(p.isValid());
            Event.fireEvent(p.editor(), pressed(KeyCode.ENTER));
            assertTrue(sent.isEmpty());
            p.setText("long enough");
            other.requestFocus();
            assertTrue("leaving does not send it", sent.isEmpty());
            p.requestFocus();
            Event.fireEvent(p.editor(), pressed(KeyCode.ENTER));
            assertEquals(1, sent.size());
            assertEquals("long enough", sent.get(0));
            p.setText("edit");
            Event.fireEvent(p.editor(), pressed(KeyCode.ESCAPE));
            assertEquals("Escape drops the edit", "", p.getText());
            stage.hide();
            return null;
        });
    }

    @Test
    public void capsLockWarnsWhileTypingAndForgetClearsAll() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            LadPasswordField p = new LadPasswordField();
            Stage stage = show(new VBox(p));
            p.requestFocus();
            Event.fireEvent(p.editor(), typed("A", false));
            assertTrue(p.isCapsLock());
            assertTrue(p.getMessages().stream().anyMatch(m -> m.getText().equals("Caps Lock is on")));
            assertTrue(p.getPseudoClassStates().contains(PseudoClass.getPseudoClass("warning")));
            Event.fireEvent(p.editor(), typed("a", false));
            assertFalse(p.isCapsLock());
            assertTrue(p.getMessages().isEmpty());
            p.setText("secret");
            p.setRevealed(true);
            p.forget();
            assertEquals("", p.getText());
            assertEquals("", p.getValue());
            assertFalse(p.isRevealed());
            assertEquals(Boolean.TRUE, p.getProperties().get(LadPasswordField.SENSITIVE));
            assertEquals(Boolean.TRUE, p.editor().getProperties().get(LadPasswordField.SENSITIVE));
            stage.hide();
            Words.reset();
            return null;
        });
    }
}
