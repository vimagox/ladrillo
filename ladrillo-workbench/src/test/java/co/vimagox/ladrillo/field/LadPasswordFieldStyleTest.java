package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** Each state of {@link LadPasswordField} looks as {@link LadTextField} does in it; the eye takes the accent when shown. */
public class LadPasswordFieldStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static final Validator<String> LONG = Validators.rule(s -> s != null && s.length() >= 8,
            Message.error("At least 8 characters"));
    private static final Validator<String> WEAK = Validators.rule(s -> s == null || !s.equals("password"),
            Message.warning("Easy to guess"));

    @Test
    public void eachStateLooksAsATextFieldsDoes() throws Exception {
        fx(() -> {
            String[][] states = {{"plain", "long enough"}, {"invalid", "short"}, {"warning", "password"},
                    {"edited", "typed"}};
            for (String[] s : states) {
                LadPasswordField p = new LadPasswordField();
                LadTextField<String> t = LadTextField.forText();
                for (LadField<String> f : java.util.Arrays.<LadField<String>>asList(p, t)) {
                    f.getValidators().put("long", LONG);
                    f.getValidators().put("weak", WEAK);
                    if (s[0].equals("edited")) {
                        f.getValidators().clear();
                        f.setCommitHandler(v -> true);
                    }
                }
                p.setValue("long enough");
                t.setValue("long enough");
                p.setText(s[1]);
                t.setText(s[1]);
                VBox root = new VBox(p, t);
                new Scene(root);
                root.applyCss();
                ResolvedLook inner = ResolvedLook.of(p.editor());
                ResolvedLook text = ResolvedLook.of(t);
                assertEquals(s[0] + " border", text.border(), inner.border());
                assertEquals(s[0] + " fills", text.fills().toString(), inner.fills().toString());
            }
            return null;
        });
    }

    @Test
    public void theEyeIsGreyHiddenAndAccentShown() throws Exception {
        fx(() -> {
            LadPasswordField p = new LadPasswordField();
            VBox root = new VBox(p);
            new Scene(root);
            root.applyCss();
            javafx.scene.layout.Region eye = (javafx.scene.layout.Region) p.revealButton().getGraphic();
            Color grey = Color.web(ResolvedLook.of(eye).fills().get(0).colour());
            assertNotNull(eye.getShape());
            p.setRevealed(true);
            root.applyCss();
            Color accent = Color.web(ResolvedLook.of(eye).fills().get(0).colour());
            assertEquals(Color.web("#0096C9"), accent);
            assertNotEquals(grey, accent);
            assertEquals(javafx.scene.Cursor.HAND, ResolvedLook.of(p.revealButton()).cursor());
            return null;
        });
    }
}
