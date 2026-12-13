package co.vimagox.ladrillo.tree;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Words;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static co.vimagox.ladrillo.tree.TreeTestSupport.fx;
import static org.junit.Assert.*;

public class LadColumnBrowserTest {

    static final Map<String, List<String>> KIDS = new HashMap<>();

    static {
        KIDS.put("", Arrays.asList("Food", "Garden", "Empty"));
        KIDS.put("Food", Arrays.asList("Fruit", "Bread"));
        KIDS.put("Fruit", Arrays.asList("Apples", "Pears"));
        KIDS.put("Garden", Arrays.asList("Roses"));
        KIDS.put("Empty", Collections.emptyList());
    }

    static TreeSource<String> source() {
        return TreeSource.of("", (String s) -> KIDS.getOrDefault(s, Collections.<String>emptyList()))
                .withLeaf(s -> !KIDS.containsKey(s));
    }

    private Stage stage;
    private LadColumnBrowser<String> browser;
    private final List<String> chosen = new ArrayList<>();
    private int cancelled;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            Words.setLocale(Locale.ENGLISH);
            browser = new LadColumnBrowser<>(source());
            browser.setOnChosen(chosen::add);
            browser.setOnCancelled(() -> cancelled++);
            stage = new Stage();
            stage.setScene(new Scene(browser, 700, 300));
            stage.show();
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

    private ListView<String> column(int i) {
        return browser.getColumns().get(i);
    }

    private void press(ListView<String> list, KeyCode code) {
        list.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    @Test
    public void selectingABranchOpensItsColumnAndEnterChoosesALeaf() throws Exception {
        fx(() -> {
            assertEquals(1, browser.getColumns().size());
            assertEquals("Level 1", column(0).getAccessibleText());
            column(0).getSelectionModel().select("Food");
            assertEquals(2, browser.getColumns().size());
            column(1).getSelectionModel().select("Fruit");
            assertEquals(Arrays.asList("Food", "Fruit"), browser.getPath());
            column(2).getSelectionModel().select("Pears");
            press(column(2), KeyCode.ENTER);
            assertEquals("Pears", browser.getValue());
            assertEquals(Arrays.asList("Pears"), chosen);
            column(0).getSelectionModel().select("Garden");
            assertEquals("a new branch drops the columns after it", 2, browser.getColumns().size());
            assertEquals(Arrays.asList("Garden"), browser.getPath());
            press(column(1), KeyCode.ESCAPE);
            assertEquals(1, cancelled);
            return null;
        });
    }

    @Test
    public void aBranchIsNotChosenUnlessAskedAndAnEmptyOneIsStillABranch() throws Exception {
        fx(() -> {
            column(0).getSelectionModel().select("Food");
            press(column(0), KeyCode.ENTER);
            assertTrue(chosen.isEmpty());
            assertTrue("Enter on a branch goes into it", column(1).isFocused());
            column(0).getSelectionModel().select("Empty");
            assertEquals("an empty branch: an empty column", 2, browser.getColumns().size());
            assertTrue(column(1).getItems().isEmpty());
            browser.setPickBranches(true);
            column(0).getSelectionModel().select("Garden");
            press(column(0), KeyCode.ENTER);
            assertEquals(Arrays.asList("Garden"), chosen);
            return null;
        });
    }

    @Test
    public void openOnActivateAndTheArrowKeys() throws Exception {
        fx(() -> {
            browser.setOpenOn(LadColumnBrowser.OpenOn.ACTIVATE);
            column(0).getSelectionModel().select("Food");
            assertEquals("selecting only marks it", 1, browser.getColumns().size());
            column(0).requestFocus();
            press(column(0), KeyCode.RIGHT);
            assertEquals(2, browser.getColumns().size());
            assertTrue(column(1).isFocused());
            assertEquals("Fruit", column(1).getSelectionModel().getSelectedItem());
            press(column(1), KeyCode.LEFT);
            assertTrue(column(0).isFocused());
            return null;
        });
    }

    @Test
    public void revealOpensTheWayAndAPreviewFollowsALeaf() throws Exception {
        fx(() -> {
            browser.setPreview(s -> new Label("About " + s));
            browser.reveal(Arrays.asList("Food", "Fruit", "Apples"));
            assertEquals(Arrays.asList("Food", "Fruit", "Apples"), browser.getPath());
            assertEquals(3, browser.getColumns().size());
            assertNotNull(browser.lookup(".lad-column-preview"));
            KIDS.put("Fruit", Arrays.asList("Apples", "Pears", "Plums"));
            try {
                browser.refresh("Fruit");
                assertEquals(3, column(2).getItems().size());
                assertEquals("Apples", column(2).getSelectionModel().getSelectedItem());
            } finally {
                KIDS.put("Fruit", Arrays.asList("Apples", "Pears"));
            }
            return null;
        });
    }
}
