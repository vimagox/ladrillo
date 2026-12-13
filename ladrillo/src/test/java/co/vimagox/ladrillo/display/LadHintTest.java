package co.vimagox.ladrillo.display;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadHintTest {

    @Test
    public void noTextNoRoom() throws Exception {
        FxToolkit.registerPrimaryStage();
        WaitForAsyncUtils.asyncFx(() -> {
            LadHint hint = new LadHint();
            Button b = new Button("Send");
            VBox box = new VBox(b, hint);
            new Scene(box);
            box.applyCss();
            assertFalse(hint.isManaged());
            double empty = box.prefHeight(-1);
            hint.setText("Sends a copy to everyone on the list.");
            assertTrue(hint.isVisible());
            assertTrue(box.prefHeight(-1) > empty);
            assertTrue(hint.isWrapText());
            assertTrue(hint.getFont().getSize() < b.getFont().getSize());
            return null;
        }).get(30, TimeUnit.SECONDS);
    }
}
