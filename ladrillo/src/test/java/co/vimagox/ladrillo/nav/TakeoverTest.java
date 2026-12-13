package co.vimagox.ladrillo.nav;

import co.vimagox.ladrillo.Motion;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static co.vimagox.ladrillo.nav.NavTestSupport.fx;
import static org.junit.Assert.*;

public class TakeoverTest {

    private Stage stage;
    private LadViewStack stack;
    private Takeover takeover;
    private TextField name;
    private TextField folder;
    private VBox form;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            name = new TextField();
            folder = new TextField();
            form = new VBox(name, folder);
            stack = new LadViewStack(form);
            takeover = new Takeover(stack);
            stage = new Stage();
            stage.setScene(new Scene(stack, 300, 200));
            stage.show();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    @Test
    public void useHandsTheValueBackAndTheFormIsAsItWas() throws Exception {
        fx(() -> {
            name.setText("typed before");
            folder.requestFocus();
            TextField picker = new TextField();
            Takeover.Trip<String> trip = takeover.open(new VBox(picker), folder::setText);
            assertEquals(1, takeover.getDepth());
            assertNotSame(form, stack.getView());
            trip.use("Pictures");
            assertSame(form, stack.getView());
            assertEquals("typed before", name.getText());
            assertEquals("Pictures", folder.getText());
            assertTrue("the focus back where it was", folder.isFocused());
            assertEquals(0, takeover.getDepth());
            trip.use("again");
            assertEquals("a trip over is over", "Pictures", folder.getText());
            return null;
        });
    }

    @Test
    public void escapeAndCloseChangeNothingAndTripsNest() throws Exception {
        fx(() -> {
            List<String> used = new ArrayList<>();
            TextField a = new TextField();
            TextField b = new TextField();
            VBox first = new VBox(a);
            takeover.open(first, v -> used.add("first"));
            Takeover.Trip<String> inner = takeover.open(new VBox(b), v -> used.add("inner"));
            assertEquals(2, takeover.getDepth());
            b.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false, false, false));
            assertFalse(inner.isOpen());
            assertSame(first, stack.getView());
            takeover.close();
            assertSame(form, stack.getView());
            assertTrue(used.isEmpty());
            return null;
        });
    }
}
