package co.vimagox.ladrillo.field;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadInlineEditTest {

    private Stage stage;

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            if (stage != null) {
                stage.hide();
            }
            return null;
        });
    }

    private LadInlineEdit shown(TextField field, Button after) {
        LadInlineEdit edit = new LadInlineEdit(field);
        HBox row = new HBox(edit, after);
        HBox.setHgrow(edit, Priority.ALWAYS);
        edit.setMaxWidth(Double.MAX_VALUE);
        stage = new Stage();
        stage.setScene(new Scene(new VBox(row, new Button("Below")), 500, 200));
        stage.show();
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().layout();
        after.requestFocus();                // a window that opens puts the focus in the first field: not here
        return edit;
    }

    private static void key(TextField f, KeyCode code) {
        f.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    @Test
    public void plainAtRestAFieldWhileEditing() throws Exception {
        TextField name = fx(() -> new TextField("Weekly shopping"));
        LadInlineEdit edit = fx(() -> shown(name, new Button("Badge")));
        fx(() -> {
            assertFalse(edit.isEditing());
            assertTrue("no fill at rest", name.getStyle().contains("transparent"));
            double rest = name.getWidth();
            assertTrue("as wide as its text", rest < 200);
            double textAt = name.lookup(".text").localToScene(0, 0).getX();
            assertEquals("the pencil hidden, its room kept", 0, edit.pencil().getOpacity(), 0);
            edit.pencil().fire();
            assertTrue(edit.isEditing());
            assertFalse("its own look while editing", name.getStyle().contains("transparent"));
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertTrue("grows to the room", name.getWidth() > rest + 50);
            assertEquals("the text does not move", textAt, name.lookup(".text").localToScene(0, 0).getX(), 1);
            return null;
        });
        WaitForAsyncUtils.waitForFxEvents();
        fx(() -> {
            assertEquals("all selected", name.getText(), name.getSelectedText());
            return null;
        });
    }

    @Test
    public void escapePutsTheTextBackAndIsUsedUp() throws Exception {
        TextField name = fx(() -> new TextField("Weekly shopping"));
        LadInlineEdit edit = fx(() -> shown(name, new Button("Badge")));
        fx(() -> {
            boolean[] reached = {false};
            stage.getScene().getRoot().addEventHandler(KeyEvent.KEY_PRESSED, e -> reached[0] = true);
            edit.pencil().fire();
            name.setText("Monthly");
            key(name, KeyCode.ESCAPE);
            assertEquals("Weekly shopping", name.getText());
            assertFalse(edit.isEditing());
            assertTrue("the focus rests on the control", edit.isFocused());
            assertFalse("Escape used up", reached[0]);
            edit.pencil().fire();
            name.setText("Monthly shopping");
            key(name, KeyCode.ENTER);
            assertEquals("Monthly shopping", name.getText());
            assertFalse(edit.isEditing());
            return null;
        });
    }

    @Test
    public void aLadFieldCommitsAndReverts() throws Exception {
        LadTextField<Double> weight = fx(() -> LadTextField.forDecimal("0.0", "kg"));
        LadInlineEdit edit = fx(() -> {
            weight.setValue(2.5);
            weight.setCommitHandler(v -> {
                weight.setValue(v);
                return true;
            });
            weight.validate("max", Validators.atMost(10));
            return shown(weight, new Button("Badge"));
        });
        fx(() -> {
            edit.pencil().fire();
            weight.setText("40");
            key(weight, KeyCode.ENTER);
            assertTrue("invalid: the edit goes on", edit.isEditing());
            weight.setText("4");
            key(weight, KeyCode.ENTER);
            assertFalse(edit.isEditing());
            assertEquals(4.0, weight.getValue(), 0);
            edit.pencil().fire();
            weight.setText("7");
            key(weight, KeyCode.ESCAPE);
            assertEquals(4.0, weight.getValue(), 0);
            assertEquals("4.0", weight.getText());
            return null;
        });
    }

    @Test
    public void thePencilSaysWhatItDoesAndTheAppsStyleStays() throws Exception {
        fx(() -> {
            TextField name = new TextField("List");
            name.setStyle("-fx-font-weight: bold;");
            LadInlineEdit edit = new LadInlineEdit(name);
            assertEquals("Edit", edit.pencil().getAccessibleText());
            assertTrue(name.getStyle().startsWith("-fx-font-weight: bold;"));
            name.setStyle("-fx-font-size: 18px");
            assertTrue("the app's new style, with the rest look", name.getStyle().startsWith("-fx-font-size: 18px;")
                    && name.getStyle().contains("transparent"));
            edit.setPencilText("Rename the list");
            assertEquals("Rename the list", edit.pencil().getAccessibleText());
            return null;
        });
    }
}
