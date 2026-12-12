package co.vimagox.ladrillo.field;

import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class FitTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static HBox laidOut(javafx.scene.Node... nodes) {
        HBox root = new HBox(nodes);
        new Scene(root, 900, 100);
        root.applyCss();
        root.layout();
        root.applyCss();
        root.layout();
        return root;
    }

    @Test
    public void aFieldAsWideAsItsTextNotCut() throws Exception {
        fx(() -> {
            TextField name = new TextField("Weekly shopping");
            Fit.toText(name, 3);
            HBox root = laidOut(name);
            double w = name.getWidth();
            javafx.scene.Node text = name.lookup(".text");
            assertTrue("the whole text shows", text.getLayoutBounds().getWidth()
                    <= w - name.snappedLeftInset() - name.snappedRightInset());
            assertTrue("not much more", w < text.getLayoutBounds().getWidth() + name.snappedLeftInset()
                    + name.snappedRightInset() + 6);
            name.setText("Weekly shopping for the whole family");
            root.layout();
            assertTrue("it follows the text", name.getWidth() > w + 50);
            name.setText("");
            root.layout();
            assertTrue("a small minimum", name.getWidth() > name.snappedLeftInset() + name.snappedRightInset() + 10);
            name.setStyle("-fx-font-size: 24px;");
            name.setText("Weekly shopping");
            root.applyCss();
            root.layout();
            assertTrue("measured in its font after CSS", name.getWidth() > w * 1.5);
            Fit.stop(name);
            root.layout();
            assertEquals(TextField.USE_COMPUTED_SIZE, name.getPrefWidth(), 0);
            return null;
        });
    }

    @Test
    public void aComboBoxAsWideAsItsWidestItem() throws Exception {
        fx(() -> {
            ComboBox<String> size = new ComboBox<>(FXCollections.observableArrayList("S", "M", "Extra large"));
            size.setValue("S");
            Fit.toItems(size);
            HBox root = laidOut(size);
            double w = size.getWidth();
            size.setValue("Extra large");
            root.applyCss();
            root.layout();
            assertEquals("choosing another does not resize it", w, size.getWidth(), 0.5);
            assertTrue("room for the widest", size.getWidth() >= Fit.width(size, "Extra large"));
            size.getItems().add("Extra extra large");
            root.layout();
            assertTrue(size.getWidth() > w);
            return null;
        });
    }

    @Test
    public void aFieldAsWideAsItsWidestSample() throws Exception {
        fx(() -> {
            TextField time = new TextField("1:05");
            Fit.toSamples(time, "00:00:00");
            HBox root = laidOut(time);
            double w = time.getWidth();
            time.setText("12:45:10");
            root.layout();
            assertEquals(w, time.getWidth(), 0.5);
            return null;
        });
    }
}
