package co.vimagox.ladrillo.search;

import co.vimagox.abanico.test.ResolvedLook;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

/**
 * The look of {@link SearchResults}, read back from the styles JavaFX resolved: the highlighted row as a focused list's
 * selected row, though the list never has the focus; the matched letters bold, in the row's colour; a shadow; an app's
 * override from the scene.
 */
public class SearchResultsStyleTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** A field with results open on "ar", the first row highlighted, and a focused ListView with its first row selected. */
    private static final class Open {
        final LadSearchField field = new LadSearchField();
        final SearchResults<String> results = SearchResults.attach(field);
        final ListView<String> plain = new ListView<>();
        final Stage stage = new Stage();
        final String focusedSelection;          // a focused list's selected row, read while it has the focus

        Open(String... stylesheets) {
            plain.getItems().addAll("Paris", "Parma");
            plain.setPrefHeight(80);
            results.setSource(Arrays.asList("Paris", "Parma", "Lima"), s -> s);
            Scene scene = new Scene(new VBox(field, plain), 300, 300);
            scene.getStylesheets().addAll(stylesheets);
            stage.setScene(scene);
            stage.show();
            plain.requestFocus();
            plain.getSelectionModel().select(0);
            plain.getFocusModel().focus(0);
            plain.applyCss();
            plain.layout();
            focusedSelection = String.valueOf(ResolvedLook.of(row(plain, 0)).fills().get(0));   // the bar, not the focus ring
            field.requestFocus();
            field.setText("ar");
            Event.fireEvent(field, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false));
            results.list().applyCss();
            results.list().layout();
            results.list().applyCss();         // rows drawn during the layout get their styles, as on the next frame
        }

        ListCell<?> row(ListView<?> list, int index) {
            for (Node n : list.lookupAll(".list-cell")) {
                if (n instanceof ListCell && ((ListCell<?>) n).getIndex() == index) {
                    return (ListCell<?>) n;
                }
            }
            throw new AssertionError("no row " + index);
        }

        Text part(int index, String styleClass) {
            for (Node n : ((TextFlow) row(results.list(), index).getGraphic()).getChildren()) {
                if (n.getStyleClass().contains(styleClass)) {
                    return (Text) n;
                }
            }
            throw new AssertionError("no " + styleClass);
        }

        void close() {
            results.detach();
            stage.hide();
        }
    }

    @Test
    public void theHighlightedRowIsDrawnAsAFocusedListsSelection() throws Exception {
        fx(() -> {
            Open o = new Open();
            assertTrue("the focus is in the text", o.field.isFocused());
            assertTrue(o.results.isShowing());
            String selected = o.focusedSelection;
            assertEquals(selected, String.valueOf(ResolvedLook.of(o.row(o.results.list(), 0)).fills().get(0)));
            assertNotEquals("the others are not", selected, String.valueOf(ResolvedLook.of(o.row(o.results.list(), 1)).fills().get(0)));
            o.close();
            return null;
        });
    }

    @Test
    public void theMatchIsBoldInTheRowsColour() throws Exception {
        fx(() -> {
            Open o = new Open();
            Text match = o.part(1, "result-match");
            Text rest = o.part(1, "result-text");
            assertEquals("bold", FontWeight.BOLD, weight(match));
            assertNotEquals(weight(rest), weight(match));
            assertEquals("the row's colour", rest.getFill(), match.getFill());
            Color onHighlight = (Color) o.part(0, "result-text").getFill();
            Color onPlain = (Color) rest.getFill();
            assertTrue("light on the highlight, dark elsewhere: " + onHighlight + ", " + onPlain, onHighlight.getBrightness() > onPlain.getBrightness());
            o.close();
            return null;
        });
    }

    private static FontWeight weight(Text t) {
        String style = t.getFont().getStyle().toLowerCase();
        return style.contains("bold") ? FontWeight.BOLD : FontWeight.NORMAL;
    }

    @Test
    public void raisedByAShadow() throws Exception {
        fx(() -> {
            Open o = new Open();
            assertNotNull(o.results.list().getEffect());
            o.close();
            return null;
        });
    }

    @Test
    public void anAppOverridesItFromTheScene() throws Exception {
        fx(() -> {
            File css = File.createTempFile("results", ".css");
            css.deleteOnExit();
            Files.write(css.toPath(), ".lad-search-results .result-match { -fx-fill: #8a3b12; }".getBytes(StandardCharsets.UTF_8));
            Open o = new Open(css.toURI().toString());
            assertEquals(Color.web("#8a3b12"), o.part(1, "result-match").getFill());
            o.close();
            return null;
        });
    }
}
