package co.vimagox.ladrillo.field;

import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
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

/**
 * A label column has no look of its own: what it draws is where the fields start. Read with the fonts JavaFX resolved,
 * Modena's, a window's larger text and an app's own: the fields after the labels start at one place, across boxes.
 */
public class LabelColumnStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static final class Form {
        final Label shortLabel = new Label("Mass");
        final LadLabel longLabel = new LadLabel("Oven temperature");
        final Label other = new Label("Proofing time");
        final TextField a = new TextField();
        final TextField b = new TextField();
        final TextField c = new TextField();
        final VBox root = new VBox(8, new HBox(8, shortLabel, a), new VBox(new HBox(8, longLabel, b)), new HBox(8, other, c));

        Form(String style) {
            longLabel.setQualifier("°C");
            LabelColumn.of(shortLabel, longLabel, other);
            root.setStyle(style);
            new Scene(root, 600, 300);
            settle();
        }

        void settle() {
            root.applyCss();
            root.layout();
            root.applyCss();
            root.layout();
        }

        double start(TextField f) {
            return f.localToScene(0, 0).getX();
        }

        void assertOneStart(String what) {
            assertEquals(what, start(a), start(b), 0.5);
            assertEquals(what, start(a), start(c), 0.5);
            assertTrue(what + ": past the longest label", start(b) >= longLabel.localToScene(0, 0).getX()
                    + longLabel.prefWidth(-1) - 0.5);
        }
    }

    @Test
    public void fieldsStartTogetherWithModenasFont() throws Exception {
        fx(() -> {
            new Form("").assertOneStart("Modena");
            return null;
        });
    }

    @Test
    public void andWithLargerText() throws Exception {
        fx(() -> {
            Form small = new Form("");
            Form large = new Form("-fx-font-size: 22;");
            large.assertOneStart("larger text");
            assertTrue("the column grew with the text", large.start(large.a) > small.start(small.a));
            return null;
        });
    }

    @Test
    public void andWithAnAppsOwnFontOnOneLabel() throws Exception {
        fx(() -> {
            Form f = new Form("");
            double before = f.start(f.a);
            File css = File.createTempFile("labels", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".wide { -fx-font-size: 30; -fx-font-weight: bold; }\n".getBytes(StandardCharsets.UTF_8));
            f.root.getScene().getStylesheets().add(css.toURI().toString());
            f.other.getStyleClass().add("wide");
            f.settle();
            assertTrue("the restyled label set the width", f.start(f.a) > before);
            f.assertOneStart("an app's font");
            return null;
        });
    }
}
