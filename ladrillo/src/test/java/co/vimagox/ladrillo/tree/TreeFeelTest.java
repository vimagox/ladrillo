package co.vimagox.ladrillo.tree;

import co.vimagox.ladrillo.Motion;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.testfx.util.WaitForAsyncUtils;

import static co.vimagox.ladrillo.tree.TreeTestSupport.fx;
import static org.junit.Assert.*;

public class TreeFeelTest {

    private Stage stage;
    private TreeView<String> tree;
    private TreeFeel<String> feel;
    private TreeItem<String> kitchen;
    private TreeItem<String> bread;
    private TreeItem<String> garden;

    @Before
    @SuppressWarnings("unchecked")
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            TreeItem<String> root = new TreeItem<>("Home");
            kitchen = new TreeItem<>("Kitchen");
            bread = new TreeItem<>("Bread");
            kitchen.getChildren().addAll(bread, new TreeItem<>("Soup"));
            garden = new TreeItem<>("Garden");
            garden.getChildren().addAll(new TreeItem<>("Roses"), new TreeItem<>("Tomatoes"));
            root.getChildren().addAll(kitchen, garden, new TreeItem<>("Attic"));
            root.setExpanded(true);
            tree = new TreeView<>(root);
            tree.setShowRoot(false);
            feel = TreeFeel.install(tree);
            stage = new Stage();
            stage.setScene(new Scene(tree, 300, 300));
            stage.show();
            tree.layout();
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

    @SuppressWarnings("unchecked")
    private TreeCell<String> cell(TreeItem<String> item) {
        tree.layout();
        for (Node n : tree.lookupAll(".tree-cell")) {
            if (n instanceof TreeCell && ((TreeCell<String>) n).getTreeItem() == item && n.isVisible()) {
                return (TreeCell<String>) n;
            }
        }
        throw new AssertionError("no cell for " + item);
    }

    /** A click in the middle of the row, past its arrow. */
    private static void click(Node target, int count, boolean shift) {
        javafx.geometry.Point2D at = target.localToScene(target.getLayoutBounds().getWidth() / 2,
                target.getLayoutBounds().getHeight() / 2);
        for (javafx.event.EventType<MouseEvent> type : java.util.Arrays.asList(MouseEvent.MOUSE_PRESSED,
                MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED)) {
            target.fireEvent(new MouseEvent(type, at.getX(), at.getY(), at.getX(), at.getY(), MouseButton.PRIMARY,
                    count, shift, false, false, false, true, false, false, true, false, true, null));
        }
    }

    private void press(KeyCode code) {
        tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    @Test
    public void aClickOnTheRowOpensASectionAndADoubleClickDoesNotUndoIt() throws Exception {
        fx(() -> {
            assertFalse(kitchen.isExpanded());
            assertTrue("marked a section", cell(kitchen).getStyleClass().contains("section-row"));
            click(cell(kitchen), 1, false);
            assertTrue("a click opens it", kitchen.isExpanded());
            click(cell(kitchen), 2, false);
            assertTrue("the second click of a double click does nothing", kitchen.isExpanded());
            click(cell(garden), 1, true);
            assertFalse("with Shift, only the selection", garden.isExpanded());
            feel.setRowClickToggles(false);
            click(cell(kitchen), 1, false);
            assertTrue("off: a click on the row does not shut it", kitchen.isExpanded());
            return null;
        });
    }

    @Test
    public void inNavigationTheArrowsMoveTheFocusAndEnterChoosesThePage() throws Exception {
        fx(() -> {
            feel.setNavigation(true);
            tree.requestFocus();
            tree.getFocusModel().focus(0);
            press(KeyCode.RIGHT);
            assertTrue("Right opens a section", kitchen.isExpanded());
            press(KeyCode.RIGHT);
            assertEquals("and goes into it", bread, tree.getFocusModel().getFocusedItem());
            assertNull("the focus moved, not the page", feel.getPage());
            assertTrue(tree.getSelectionModel().isEmpty());
            press(KeyCode.ENTER);
            assertEquals(bread, feel.getPage());
            assertEquals(bread, tree.getSelectionModel().getSelectedItem());
            press(KeyCode.DOWN);
            assertEquals(bread, feel.getPage());
            press(KeyCode.LEFT);
            assertEquals("Left goes to the parent", kitchen, tree.getFocusModel().getFocusedItem());
            return null;
        });
    }

    @Test
    public void shuttingTheSectionThatHoldsThePageKeepsIt() throws Exception {
        fx(() -> {
            feel.setNavigation(true);
            kitchen.setExpanded(true);
            feel.choose(bread);
            kitchen.setExpanded(false);
            return null;
        });
        WaitForAsyncUtils.waitForFxEvents();
        fx(() -> {
            assertEquals(bread, feel.getPage());
            assertTrue(feel.isPageHidden());
            assertTrue(cell(kitchen).getStyleClass().contains("holds-page"));
            assertNotEquals("the shut section is not taken for a page", kitchen,
                    tree.getSelectionModel().getSelectedItem());
            feel.revealPage();
            assertTrue(kitchen.isExpanded());
            assertFalse(feel.isPageHidden());
            assertEquals(bread, tree.getSelectionModel().getSelectedItem());
            assertTrue(cell(bread).getStyleClass().contains("page-row"));
            return null;
        });
    }

    @Test
    public void openAndShutAll() throws Exception {
        fx(() -> {
            TreeFeel.expandAll(tree.getRoot());
            assertTrue(kitchen.isExpanded() && garden.isExpanded());
            TreeFeel.collapseAll(tree.getRoot());
            assertFalse(kitchen.isExpanded() || garden.isExpanded() || tree.getRoot().isExpanded());
            TreeFeel.expandTo(bread);
            assertTrue(kitchen.isExpanded() && tree.getRoot().isExpanded());
            assertSame(feel, TreeFeel.install(tree));
            return null;
        });
    }
}
