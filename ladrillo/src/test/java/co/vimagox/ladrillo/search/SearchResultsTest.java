package co.vimagox.ladrillo.search;

import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class SearchResultsTest {

    private static final List<String> CITIES = Arrays.asList("Paris", "Parma", "Porto", "Lisbon", "Lima", "Lyon",
            "Madrid", "Malaga", "Milan", "Munich", "Marseille", "Manchester", "Mainz", "Malmo", "Messina");

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** A field with results over the cities, in a shown window, with the focus. */
    private static final class Window {
        final LadSearchField field = new LadSearchField();
        final Button other = new Button("Other");
        final SearchResults<String> results = SearchResults.attach(field);
        final Stage stage = new Stage();
        final List<String> taken = new ArrayList<>();

        Window() {
            results.setSource(CITIES, s -> s);
            results.setOnTake(taken::add);
            stage.setScene(new Scene(new VBox(field, other), 300, 200));
            stage.show();
            field.requestFocus();
        }

        /** Presses {@code key} in the field; returns whether the results took it (the field never saw it as its own). */
        boolean press(KeyCode key) {
            KeyEvent e = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false);
            boolean[] consumed = {false};
            javafx.event.EventHandler<KeyEvent> after = x -> consumed[0] = x.isConsumed();
            field.addEventFilter(KeyEvent.KEY_PRESSED, after);       // after the results' filter, on the same node
            Event.fireEvent(field, e);
            field.removeEventFilter(KeyEvent.KEY_PRESSED, after);
            return consumed[0];
        }

        void close() {
            results.detach();
            stage.hide();
        }
    }

    @Test
    public void opensWithMatchesWhileTheFieldHasTheFocus() throws Exception {
        fx(() -> {
            Window w = new Window();
            assertFalse("no query, no list", w.results.isShowing());
            w.field.setText("pa");
            assertEquals(Arrays.asList("Paris", "Parma"), w.results.getItems());
            assertEquals(2, w.results.getResultCount());
            assertTrue(w.results.isShowing());
            w.field.setText("xyz");
            assertFalse("no rows, no list", w.results.isShowing());
            w.field.setText("pa");
            assertTrue(w.results.isShowing());
            w.other.requestFocus();
            assertFalse("the focus left", w.results.isShowing());
            w.field.requestFocus();
            assertTrue(w.results.isShowing());
            w.field.setText("");
            assertFalse("emptied", w.results.isShowing());
            assertTrue(w.results.getItems().isEmpty());
            w.close();
            return null;
        });
    }

    @Test
    public void theKeysMoveTheHighlightAndTheFocusStaysInTheText() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("pa");
            assertNull(w.results.getHighlighted());
            assertTrue(w.press(KeyCode.DOWN));
            assertEquals("Paris", w.results.getHighlighted());
            w.press(KeyCode.DOWN);
            assertEquals("Parma", w.results.getHighlighted());
            w.press(KeyCode.DOWN);
            assertEquals("past the last: it stays", "Parma", w.results.getHighlighted());
            w.press(KeyCode.UP);
            w.press(KeyCode.UP);
            assertNull("up from the first: none", w.results.getHighlighted());
            assertTrue(w.field.isFocused());
            assertEquals("the text is the query, never a row", "pa", w.field.getText());
            assertFalse("left and right are the caret's", w.press(KeyCode.LEFT));
            assertTrue(w.taken.isEmpty());
            w.close();
            return null;
        });
    }

    @Test
    public void aPageAtATime() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.results.setVisibleRows(4);
            w.field.setText("m");
            assertTrue(w.results.getItems().size() > 8);
            w.press(KeyCode.PAGE_DOWN);
            assertEquals(2, w.results.list().getSelectionModel().getSelectedIndex());
            w.press(KeyCode.PAGE_DOWN);
            assertEquals(5, w.results.list().getSelectionModel().getSelectedIndex());
            w.press(KeyCode.PAGE_UP);
            assertEquals(2, w.results.list().getSelectionModel().getSelectedIndex());
            w.close();
            return null;
        });
    }

    @Test
    public void enterTakesTheHighlightedRowAndOtherwiseGoesOn() throws Exception {
        fx(() -> {
            Window w = new Window();
            int[] actions = {0};
            w.field.setOnAction(e -> actions[0]++);
            w.field.setText("pa");
            assertFalse("nothing highlighted: Enter goes on", w.press(KeyCode.ENTER));
            assertTrue(w.taken.isEmpty());
            assertEquals(1, actions[0]);
            w.press(KeyCode.DOWN);
            w.press(KeyCode.DOWN);
            assertTrue(w.press(KeyCode.ENTER));
            assertEquals(Arrays.asList("Parma"), w.taken);
            assertEquals("a take is not the field's action", 1, actions[0]);
            assertFalse(w.results.isShowing());
            assertEquals("pa", w.field.getText());
            w.close();
            return null;
        });
    }

    @Test
    public void escapeClosesAndKeepsTheTextUntilTheTextChanges() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("pa");
            w.press(KeyCode.DOWN);
            assertTrue(w.press(KeyCode.ESCAPE));
            assertFalse(w.results.isShowing());
            assertEquals("the text stays", "pa", w.field.getText());
            assertFalse("Enter after Escape takes nothing", w.press(KeyCode.ENTER));
            assertTrue(w.taken.isEmpty());
            w.other.requestFocus();
            w.field.requestFocus();
            assertFalse("closed until the text changes", w.results.isShowing());
            w.field.setText("par");
            assertTrue(w.results.isShowing());
            w.press(KeyCode.ESCAPE);
            assertTrue("Down opens it again", w.press(KeyCode.DOWN));
            assertTrue(w.results.isShowing());
            w.results.close();
            w.press(KeyCode.ESCAPE);            // with the list closed: the field's, which empties the text
            assertEquals("", w.field.getText());
            w.close();
            return null;
        });
    }

    @Test
    public void newRowsClearTheHighlight() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("m");
            w.press(KeyCode.DOWN);
            assertNotNull(w.results.getHighlighted());
            w.field.setText("ma");
            assertNull(w.results.getHighlighted());
            assertTrue(w.results.list().getSelectionModel().isEmpty());
            w.close();
            return null;
        });
    }

    @Test
    public void thePointerHighlightsAndAClickTakes() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("pa");
            ListCell<?> second = cell(w, "Parma");
            Event.fireEvent(second, mouse(MouseEvent.MOUSE_MOVED));
            assertEquals("Parma", w.results.getHighlighted());
            Event.fireEvent(second, mouse(MouseEvent.MOUSE_PRESSED));
            assertTrue("a press never takes the focus from the text", w.field.isFocused());
            Event.fireEvent(second, mouse(MouseEvent.MOUSE_CLICKED));
            assertEquals(Arrays.asList("Parma"), w.taken);
            assertFalse(w.results.isShowing());
            w.close();
            return null;
        });
    }

    @Test
    public void aDefaultRowIsItsTextWithTheMatchInBold() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("ar");
            ListCell<?> paris = cell(w, "Paris");
            TextFlow flow = (TextFlow) paris.getGraphic();
            StringBuilder marked = new StringBuilder();
            for (Node n : flow.getChildren()) {
                Text t = (Text) n;
                marked.append(t.getStyleClass().contains("result-match") ? "[" + t.getText() + "]" : t.getText());
            }
            assertEquals("P[ar]is", marked.toString());
            assertEquals("Paris", paris.getAccessibleText());
            w.close();
            return null;
        });
    }

    @Test
    public void itOpensUnderTheFieldOrBesideAnotherNode() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("pa");
            Bounds f = w.field.localToScreen(w.field.getLayoutBounds());
            Bounds list = w.results.list().localToScreen(w.results.list().getLayoutBounds());
            assertEquals("under the field", f.getMaxY(), list.getMinY(), 1.5);
            assertEquals("as wide as the field", f.getWidth(), list.getWidth(), 1.5);
            assertEquals("as tall as its two rows", list.getHeight(),
                    2 * cell(w, "Paris").getHeight() + w.results.list().snappedTopInset() + w.results.list().snappedBottomInset(), 2);
            w.results.setAnchor(w.other, Side.RIGHT);
            Bounds o = w.other.localToScreen(w.other.getLayoutBounds());
            list = w.results.list().localToScreen(w.results.list().getLayoutBounds());
            assertEquals("to the right of the other node", o.getMaxX(), list.getMinX(), 1.5);
            assertEquals(o.getMinY(), list.getMinY(), 1.5);
            w.close();
            return null;
        });
    }

    @Test
    public void detachedTheKeysAreTheFieldsAgain() throws Exception {
        fx(() -> {
            Window w = new Window();
            w.field.setText("pa");
            w.results.detach();
            assertFalse(w.results.isShowing());
            w.field.setText("par");
            assertFalse(w.results.isShowing());
            assertFalse(w.press(KeyCode.DOWN));
            w.stage.hide();
            return null;
        });
    }

    @Test
    public void aFindOfTheAppsOwn() throws Exception {
        fx(() -> {
            Window w = new Window();
            List<String> asked = new ArrayList<>();
            w.results.setFind(q -> {
                asked.add(q);
                return Arrays.asList(q + " one", q + " two");
            });
            w.field.setText("  ab ");
            assertEquals("the query, trimmed", Arrays.asList("ab"), asked);
            assertEquals(Arrays.asList("ab one", "ab two"), w.results.getItems());
            w.close();
            return null;
        });
    }

    private static ListCell<?> cell(Window w, String item) {
        w.results.list().applyCss();
        w.results.list().layout();
        for (Node n : w.results.list().lookupAll(".list-cell")) {
            if (n instanceof ListCell && item.equals(((ListCell<?>) n).getItem())) {
                return (ListCell<?>) n;
            }
        }
        throw new AssertionError("no row for " + item);
    }

    private static MouseEvent mouse(javafx.event.EventType<MouseEvent> type) {
        return new MouseEvent(type, 5, 5, 5, 5, MouseButton.PRIMARY, 1,
                false, false, false, false, type == MouseEvent.MOUSE_PRESSED, false, false, true, false, true, null);
    }
}
