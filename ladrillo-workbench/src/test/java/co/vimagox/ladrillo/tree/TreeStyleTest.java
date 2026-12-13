package co.vimagox.ladrillo.tree;

import co.vimagox.abanico.test.ResolvedLook;
import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.field.LadTreePicker;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/** The tree's chevron and rows, the column browser's way taken, the tree picker's states. */
public class TreeStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    private static Stage show(javafx.scene.Parent root) {
        Motion.setEnabled(false);
        Stage stage = new Stage();
        stage.setScene(new Scene(root, 500, 300));
        stage.show();
        root.applyCss();
        root.layout();
        return stage;
    }

    @Test
    @SuppressWarnings("unchecked")
    public void aChevronAHandOnSectionsAndABoldSectionThatHoldsThePage() throws Exception {
        fx(() -> {
            TreeItem<String> root = new TreeItem<>("Home");
            TreeItem<String> kitchen = new TreeItem<>("Kitchen");
            TreeItem<String> bread = new TreeItem<>("Bread");
            kitchen.getChildren().add(bread);
            root.getChildren().addAll(kitchen, new TreeItem<>("Attic"));
            root.setExpanded(true);
            TreeView<String> plain = new TreeView<>(root);
            plain.setShowRoot(false);
            TreeFeel<String> feel = TreeFeel.install(plain);
            Stage stage = show(new VBox(plain));
            TreeCell<String> cell = null;
            for (Node n : plain.lookupAll(".tree-cell")) {
                if (((TreeCell<String>) n).getTreeItem() == kitchen) {
                    cell = (TreeCell<String>) n;
                }
            }
            assertNotNull(cell);
            Region arrow = (Region) cell.lookup(".arrow");
            assertTrue("the chevron's shape", arrow.getShape() != null
                    && arrow.getShape().getLayoutBounds().getWidth() > 0);
            assertEquals(Cursor.HAND, ResolvedLook.of(cell).cursor());
            feel.setNavigation(true);
            kitchen.setExpanded(true);
            feel.choose(bread);
            kitchen.setExpanded(false);
            plain.applyCss();
            plain.layout();
            TreeCell<String> holder = null;
            for (Node n : plain.lookupAll(".tree-cell")) {
                if (((TreeCell<String>) n).getTreeItem() == kitchen) {
                    holder = (TreeCell<String>) n;
                }
            }
            assertNotNull(holder);
            assertTrue(holder.getStyleClass().contains("holds-page"));
            assertTrue(holder.getFont().getStyle().toLowerCase().contains("bold"));
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    @Test
    public void theWayTakenIsMarkedInEachColumn() throws Exception {
        fx(() -> {
            Map<String, List<String>> kids = new HashMap<>();
            kids.put("", Arrays.asList("Food", "Garden"));
            kids.put("Food", Arrays.asList("Bread"));
            LadColumnBrowser<String> b = new LadColumnBrowser<>(TreeSource.of("",
                    (String s) -> kids.getOrDefault(s, Collections.<String>emptyList())));
            Stage stage = show(new VBox(b));
            b.getColumns().get(0).getSelectionModel().select("Food");
            b.applyCss();
            b.layout();
            ListCell<?> onPath = null;
            for (Node n : b.getColumns().get(0).lookupAll(".list-cell")) {
                if ("Food".equals(((ListCell<?>) n).getItem())) {
                    onPath = (ListCell<?>) n;
                }
            }
            assertNotNull(onPath);
            b.getColumns().get(1).requestFocus();
            b.applyCss();
            Color fill = Color.web(ResolvedLook.of(onPath).fills().get(0).colour());
            assertEquals("Modena's unfocused selection", Color.web("#D3D3D3"), fill);
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }

    @Test
    public void thePickerShowsAFieldsStates() throws Exception {
        fx(() -> {
            LadTreePicker<String> p = new LadTreePicker<>(TreeSource.of("",
                    (String s) -> s.isEmpty() ? Arrays.asList("Apples", "Pears") : Collections.<String>emptyList()));
            p.setPromptText("Choose");
            Stage stage = show(new VBox(p));
            Color prompt = (Color) p.getTextFill();
            p.select("Pears");
            p.applyCss();
            Color value = (Color) p.getTextFill();
            assertTrue("the prompt is fainter", prompt.getBrightness() > value.getBrightness());
            p.setValue("Plums");
            p.applyCss();
            assertTrue(ResolvedLook.of(p).fills().stream().anyMatch(f -> Color.web(f.colour())
                    .equals(Color.web("#C62828"))));
            stage.hide();
            Motion.setEnabled(true);
            return null;
        });
    }
}
