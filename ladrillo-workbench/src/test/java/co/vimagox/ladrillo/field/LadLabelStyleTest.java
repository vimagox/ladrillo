package co.vimagox.ladrillo.field;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The look of {@link LadLabel}'s parts, read back from what JavaFX resolved, against a plain Label's. */
public class LadLabelStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static Text part(LadLabel l, String styleClass) {
        return (Text) l.flow().getChildren().stream().filter(n -> n.getStyleClass().contains(styleClass)).findFirst().get();
    }

    @Test
    public void theNameAsALabelsTextTheOtherPartsPaler() throws Exception {
        fx(() -> {
            LadLabel l = new LadLabel("Copies").qualifier("each").reference("PRINT_COPIES");
            Label plain = new Label("Copies");
            VBox root = new VBox(l, plain);
            new Scene(root, 300, 100);
            root.applyCss();
            root.layout();
            assertEquals("the name in the label's colour", plain.getTextFill(), part(l, "name").getFill());
            assertEquals("and its font", plain.getFont(), part(l, "name").getFont());
            Color name = (Color) part(l, "name").getFill();
            assertTrue(((Color) part(l, "qualifier").getFill()).getBrightness() > name.getBrightness());
            Text ref = part(l, "reference");
            assertTrue(((Color) ref.getFill()).getBrightness() > name.getBrightness());
            assertTrue("smaller", ref.getFont().getSize() < plain.getFont().getSize());
            assertNotEquals("monospaced", plain.getFont().getFamily(), ref.getFont().getFamily());
            assertEquals("as tall as a label on one line", plain.getHeight(), l.getHeight(), 1.5);
            return null;
        });
    }

    @Test
    public void theReferenceHiddenByOneRule() throws Exception {
        fx(() -> {
            File css = File.createTempFile("label", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-label .reference { visibility: hidden; }".getBytes(StandardCharsets.UTF_8));
            LadLabel l = new LadLabel("Copies").reference("PRINT_COPIES");
            VBox root = new VBox(l);
            Scene scene = new Scene(root, 300, 100);
            scene.getStylesheets().add(css.toURI().toString());
            root.applyCss();
            assertFalse(part(l, "reference").isVisible());
            return null;
        });
    }
}
