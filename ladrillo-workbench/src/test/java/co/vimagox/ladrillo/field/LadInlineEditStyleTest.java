package co.vimagox.ladrillo.field;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The inline edit at rest (no border, no fill) and editing (a focused field's look), read from what JavaFX resolved. */
public class LadInlineEditStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static boolean allClear(TextField f) {
        return ResolvedLook.of(f).fills().stream().allMatch(fill -> Color.web(fill.colour()).getOpacity() == 0);
    }

    @Test
    public void plainAtRestAFocusedFieldWhileEditing() throws Exception {
        fx(() -> {
            LadTextField<String> name = LadTextField.forText();
            name.setText("Weekly shopping");
            TextField plainName = new TextField("Weekly shopping");
            LadInlineEdit edit = new LadInlineEdit(name);
            LadInlineEdit plainEdit = new LadInlineEdit(plainName);
            LadTextField<String> reference = LadTextField.forText();
            Button away = new Button("Away");
            VBox root = new VBox(edit, plainEdit, reference, away);
            Stage stage = new Stage();
            stage.setScene(new Scene(root, 400, 300));
            stage.show();
            away.requestFocus();
            root.applyCss();
            assertTrue("a LadTextField at rest: clear", allClear(name));
            assertTrue("a TextField at rest: clear", allClear(plainName));
            name.requestFocus();
            root.applyCss();
            String editing = String.valueOf(ResolvedLook.of(name).fills());
            reference.requestFocus();
            root.applyCss();
            assertEquals("editing: a focused field", String.valueOf(ResolvedLook.of(reference).fills()), editing);
            Color pencil = (Color) ((SVGPath) edit.pencil().getGraphic()).getFill();
            Color text = (Color) ((javafx.scene.text.Text) name.lookup(".text")).getFill();
            assertTrue("the pencil paler than the text", pencil.getBrightness() > text.getBrightness());
            stage.hide();
            return null;
        });
    }
}
