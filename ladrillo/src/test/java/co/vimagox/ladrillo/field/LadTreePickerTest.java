package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import co.vimagox.ladrillo.tree.TreeSource;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class LadTreePickerTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static TreeSource<String> source(Map<String, List<String>> kids, String... disabled) {
        List<String> off = Arrays.asList(disabled);
        return TreeSource.of("", (String s) -> kids.getOrDefault(s, Collections.<String>emptyList()))
                .withLeaf(s -> !kids.containsKey(s))
                .withDisabled(off::contains);
    }

    private static Map<String, List<String>> food() {
        Map<String, List<String>> k = new HashMap<>();
        k.put("", Arrays.asList("Fruit", "Bread", "Closed"));
        k.put("Fruit", Arrays.asList("Apples", "Pears", "Out of season"));
        k.put("Bread", Arrays.asList("Country loaf with a very long name"));
        k.put("Closed", Arrays.asList("Cakes"));
        return k;
    }

    private Stage stage;
    private LadTreePicker<String> picker;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Words.setLocale(Locale.ENGLISH);
            picker = new LadTreePicker<>(source(food(), "Out of season", "Closed"));
            picker.setPromptText("Choose a food");
            stage = new Stage();
            stage.setScene(new Scene(new VBox(picker), 400, 200));
            stage.show();
            picker.applyCss();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            Motion.setEnabled(true);
            Words.reset();
            return null;
        });
    }

    @Test
    public void onlyAnEnabledLeafCanBeChosen() throws Exception {
        fx(() -> {
            assertEquals("Choose a food", picker.getText());
            assertFalse("a branch", picker.select("Fruit"));
            assertFalse("a disabled leaf", picker.select("Out of season"));
            assertFalse("a leaf under a disabled branch", picker.select("Cakes"));
            assertNull(picker.getValue());
            assertTrue(picker.select("Pears"));
            assertEquals("Pears", picker.getValue());
            assertEquals("Pears", picker.getText());
            picker.setDisplay(picker.parentAndLeaf(" › "));
            assertEquals("Fruit › Pears", picker.getText());
            return null;
        });
    }

    @Test
    public void aValueNoLongerInTheTreeStaysAndIsInvalid() throws Exception {
        fx(() -> {
            picker.select("Apples");
            Map<String, List<String>> fewer = food();
            fewer.put("Fruit", Arrays.asList("Pears"));
            picker.setSource(source(fewer));
            assertEquals("Apples", picker.getValue());
            assertFalse(picker.isValid());
            assertEquals("Not one of the choices: Apples", picker.getMessages().get(0).getText());
            picker.setSource(source(food()));
            assertTrue("back in a new tree, equal by value", picker.isValid());
            return null;
        });
    }

    @Test
    public void withAHandlerAPickIsTheHandlers() throws Exception {
        fx(() -> {
            List<String> sent = new ArrayList<>();
            picker.setCommitHandler(v -> {
                sent.add(v);
                picker.setPending(true);
                return true;
            });
            picker.select("Apples");
            assertEquals(Arrays.asList("Apples"), sent);
            assertNull("the value is the handler's to set", picker.getValue());
            assertEquals("the pick shows while it waits", "Apples", picker.getText());
            picker.setValue("Apples");
            picker.setPending(false);
            assertEquals("Apples", picker.getText());
            return null;
        });
    }

    @Test
    public void recentPicksAndAWidthThatHoldsStill() throws Exception {
        fx(() -> {
            picker.setRecentLimit(2);
            picker.select("Apples");
            picker.select("Pears");
            picker.select("Apples");
            picker.select("Country loaf with a very long name");
            assertEquals(Arrays.asList("Country loaf with a very long name", "Apples"), picker.getRecent());
            double longest = Fit.width(picker, "Country loaf with a very long name");
            assertTrue(picker.getPrefWidth() >= longest);
            double w = picker.getPrefWidth();
            picker.select("Pears");
            assertEquals(w, picker.getPrefWidth(), 0);
            Map<String, List<String>> fewer = food();
            fewer.put("Bread", Collections.<String>emptyList());
            picker.setSource(source(fewer));
            assertFalse("a recent pick no longer in the tree goes", picker.getRecent().contains(
                    "Country loaf with a very long name"));
            return null;
        });
    }

    @Test
    public void itOpensAndClosesAndASmallTreeCascades() throws Exception {
        fx(() -> {
            picker.open();
            assertTrue(picker.isOpen());
            picker.select("Apples");
            assertFalse("a pick closes it", picker.isOpen());
            picker.setCascadeBelow(10);
            picker.open();
            assertTrue(picker.isOpen());
            picker.select("Pears");
            assertFalse(picker.isOpen());
            return null;
        });
    }
}
