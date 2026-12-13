package co.vimagox.ladrillo.pane;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class LadCardGridTest {

    private Stage stage;
    private LadCardGrid grid;
    private Region[] cards;

    @Before
    public void open() throws Exception {
        fx(() -> {
            cards = new Region[7];
            for (int i = 0; i < cards.length; i++) {
                cards[i] = new Region();
                cards[i].setPrefSize(100, i == 1 ? 90 : 50);
            }
            grid = new LadCardGrid(cards);
            grid.setMinColumnWidth(100);
            grid.setHgap(10);
            grid.setVgap(10);
            stage = new Stage();
            stage.setScene(new Scene(new StackPane(grid), 340, 400));
            stage.show();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            return null;
        });
    }

    private void lay(double width) {
        grid.resize(width, grid.prefHeight(width));
        grid.layout();
    }

    @Test
    public void asManyEqualColumnsAsFitStretchedToTheRow() throws Exception {
        fx(() -> {
            lay(340);
            assertEquals(3, grid.getColumns());
            double w = (340 - 20) / 3.0;
            assertEquals(w, cards[0].getWidth(), 0.5);
            assertEquals(w, cards[2].getWidth(), 0.5);
            assertEquals("no ragged gap", 340, cards[2].getBoundsInParent().getMaxX(), 0.5);
            lay(209);
            assertEquals(1, grid.getColumns());
            lay(210);
            assertEquals(2, grid.getColumns());
            grid.setMaxColumns(2);
            lay(1000);
            assertEquals(2, grid.getColumns());
            return null;
        });
    }

    @Test
    public void eachRowAsTallAsItsTallestCard() throws Exception {
        fx(() -> {
            lay(340);
            assertEquals("the row's cards share its height", 90, cards[0].getHeight(), 0.5);
            assertEquals(50, cards[3].getHeight(), 0.5);
            assertEquals(100, cards[3].getLayoutY(), 0.5);
            grid.setUniformRows(true);
            lay(340);
            assertEquals(90, cards[3].getHeight(), 0.5);
            assertEquals(90 * 3 + 20, grid.prefHeight(340), 0.5);
            return null;
        });
    }

    @Test
    public void choosingByClickAndByKeys() throws Exception {
        fx(() -> {
            lay(340);
            assertFalse(cards[0].isFocusTraversable());
            grid.setSelectionMode(LadCardGrid.SelectionMode.SINGLE);
            assertTrue(cards[0].isFocusTraversable());
            grid.choose(cards[0], false);
            grid.choose(cards[4], false);
            assertEquals(Arrays.<Node>asList(cards[4]), grid.getSelected());
            assertTrue(cards[4].getPseudoClassStates().contains(PseudoClass.getPseudoClass("selected")));
            assertFalse(cards[0].getPseudoClassStates().contains(PseudoClass.getPseudoClass("selected")));
            cards[1].requestFocus();
            press(KeyCode.DOWN);
            assertTrue("down a row", cards[4].isFocused());
            press(KeyCode.DOWN);
            assertTrue("down to a shorter last row: its last card", cards[6].isFocused());
            press(KeyCode.HOME);
            assertTrue(cards[0].isFocused());
            press(KeyCode.RIGHT);
            press(KeyCode.SPACE);
            assertSame(cards[1], grid.getSelectedCard());
            grid.setSelectionMode(LadCardGrid.SelectionMode.MULTIPLE);
            grid.choose(cards[2], true);
            assertEquals(Arrays.<Node>asList(cards[1], cards[2]), grid.getSelected());
            grid.choose(cards[1], true);
            assertEquals(Arrays.<Node>asList(cards[2]), grid.getSelected());
            return null;
        });
    }

    private void press(KeyCode code) {
        Node focus = stage.getScene().getFocusOwner();
        focus.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
    }

    @Test
    public void cardsLineUpWithAnEmptySubtitle() throws Exception {
        fx(() -> {
            LadCard with = new LadCard("Bread", "Baked today", new Label("A country loaf."));
            LadCard without = new LadCard("Soup", "", new Label("Tomato and basil."));
            LadCardGrid row = new LadCardGrid(with, without);
            row.setMinColumnWidth(120);
            stage.getScene().setRoot(new StackPane(row));
            row.applyCss();
            row.resize(300, row.prefHeight(300));
            row.layout();
            Node a = with.getContent().getParent();
            Node b = without.getContent().getParent();
            assertEquals("the bodies start at the same height; subtitles " + with.subtitleLabel().getHeight() + " and "
                    + without.subtitleLabel().getHeight(), a.getLayoutY(), b.getLayoutY(), 0.5);
            without.setKeepSlots(false);
            row.layout();
            assertTrue(b.getLayoutY() < a.getLayoutY());
            assertEquals("Bread", with.getAccessibleText());
            return null;
        });
    }

    @Test
    public void anEmptySubtitleKeepsALineOfItsOwnSize() throws Exception {
        fx(() -> {
            LadCard with = new LadCard("Bread", "Fresh", new Label("A country loaf."));
            LadCard without = new LadCard("Soup", "", new Label("Tomato and basil."));
            for (LadCard card : new LadCard[] {with, without}) {
                card.subtitleLabel().setStyle("-fx-font-size: 23; -fx-padding: 3 0 5 0;");
            }
            LadCardGrid row = new LadCardGrid(with, without);
            row.setMinColumnWidth(120);
            stage.getScene().setRoot(new StackPane(row));
            row.applyCss();
            row.resize(300, row.prefHeight(300));
            row.layout();
            assertEquals("a subtitle bigger than its title", with.getContent().getParent().getLayoutY(),
                    without.getContent().getParent().getLayoutY(), 0.5);
            return null;
        });
    }
}
