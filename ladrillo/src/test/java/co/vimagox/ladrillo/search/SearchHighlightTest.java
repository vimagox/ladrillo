package co.vimagox.ladrillo.search;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.junit.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class SearchHighlightTest {

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    /** A page of rows in two sections, the second closed, in a scroll pane, and a tab with more rows. */
    private static final class Page {
        final List<HBox> rows = new ArrayList<>();
        final List<Label> labels = new ArrayList<>();
        final TitledPane general = section("General", 0, 30);
        final TitledPane advanced = section("Advanced", 30, 30);
        final TextField field = new TextField("volume up");
        final Label inTab = new Label("Volume in a tab");
        final Tab other = new Tab("Other", new VBox(inTab));
        final TabPane tabs = new TabPane(new Tab("First", new Label("Nothing")), other);
        final Text text = new Text("Volume as plain text");
        final TextFlow flow = new TextFlow(text);
        final VBox content = new VBox(general, advanced, field, flow, tabs);
        final ScrollPane scroll = new ScrollPane(content);
        final SearchHighlight highlight = SearchHighlight.over(scroll);

        Page() {
            advanced.setExpanded(false);
            scroll.setFitToWidth(true);
            scroll.setPrefSize(300, 200);
        }

        private TitledPane section(String title, int from, int n) {
            VBox box = new VBox();
            for (int i = from; i < from + n; i++) {
                Label l = new Label(i == 5 ? "Volume" : i == 50 ? "Alert volume" : "Row " + i);
                CheckBox c = new CheckBox();
                HBox row = new HBox(8, l, c);
                labels.add(l);
                rows.add(row);
                box.getChildren().add(row);
            }
            return new TitledPane(title, box);
        }

        Stage show() {
            Stage stage = new Stage();
            stage.setScene(new Scene(scroll, 300, 200));
            stage.show();
            scroll.applyCss();
            scroll.layout();
            return stage;
        }
    }

    @Test
    public void marksEveryMatchingTextInTheWalksOrder() throws Exception {
        fx(() -> {
            Page p = new Page();
            List<Node> marked = p.highlight.apply("volume");
            assertEquals(4, marked.size());
            assertSame(p.labels.get(5), marked.get(0));
            assertSame("in a closed section, found all the same", p.labels.get(50), marked.get(1));
            assertSame("a Text is marked on the region it is drawn in", p.flow, marked.get(2));
            assertSame(p.inTab, marked.get(3));
            assertSame("a titled pane's title too", p.general, p.highlight.apply("general").get(0));
            assertFalse("a field's text is not searched by default", p.highlight.apply("volume").contains(p.field));
            for (Node n : p.highlight.apply("volume")) {
                assertTrue(n.getStyleClass().contains(SearchHighlight.MATCH));
            }
            assertEquals(4, p.highlight.getCount());
            return null;
        });
    }

    @Test
    public void theFirstIsCurrentAndShown() throws Exception {
        fx(() -> {
            Page p = new Page();
            Stage stage = p.show();
            p.highlight.apply("alert");
            Label alert = p.labels.get(50);
            assertTrue(alert.getStyleClass().contains(SearchHighlight.CURRENT));
            assertTrue("its section opened", p.advanced.isExpanded());
            assertTrue("and still animated as before", p.advanced.isAnimated());
            double y = alert.localToScene(alert.getLayoutBounds()).getMinY();
            assertTrue("scrolled into view: " + y, y >= 0 && y < 200);
            stage.hide();
            return null;
        });
    }

    @Test
    public void nextAndPreviousStopAtTheEnds() throws Exception {
        fx(() -> {
            Page p = new Page();
            Stage stage = p.show();
            p.highlight.apply("volume");
            assertFalse(p.highlight.previous());
            assertTrue(p.highlight.next());
            assertEquals(1, p.highlight.getCurrent());
            assertFalse(p.labels.get(5).getStyleClass().contains(SearchHighlight.CURRENT));
            assertTrue(p.labels.get(5).getStyleClass().contains(SearchHighlight.MATCH));
            p.highlight.setCurrent(3);
            assertSame("its tab is selected", p.other, p.tabs.getSelectionModel().getSelectedItem());
            assertFalse("at the last it stays", p.highlight.next());
            assertEquals(3, p.highlight.getCurrent());
            stage.hide();
            return null;
        });
    }

    @Test
    public void aRowInsteadOfItsLabel() throws Exception {
        fx(() -> {
            Page p = new Page();
            p.highlight.setTarget(n -> n.getParent() instanceof HBox ? n.getParent() : null);
            List<Node> marked = p.highlight.apply("volume");
            assertSame(p.rows.get(5), marked.get(0));
            assertSame("no row: the text's own", p.flow, marked.get(2));
            return null;
        });
    }

    @Test
    public void marksGoWithTheQueryAndGiveBackWhatWasThere() throws Exception {
        fx(() -> {
            Page p = new Page();
            Label l = p.labels.get(5);
            Background own = l.getBackground();
            p.highlight.apply("volume");
            assertNotNull("tinted", l.getBackground());
            assertNotEquals(own, l.getBackground());
            p.highlight.apply("");
            assertFalse(l.getStyleClass().contains(SearchHighlight.MATCH));
            assertEquals(own, l.getBackground());
            assertEquals(0, p.highlight.getCount());
            assertEquals(-1, p.highlight.getCurrent());
            return null;
        });
    }

    @Test
    public void theCurrentTintIsStrongerThanTheOthers() throws Exception {
        fx(() -> {
            Page p = new Page();
            p.highlight.apply("volume");
            javafx.scene.paint.Color current = (javafx.scene.paint.Color) p.labels.get(5).getBackground().getFills().get(0).getFill();
            javafx.scene.paint.Color other = (javafx.scene.paint.Color) p.labels.get(50).getBackground().getFills().get(0).getFill();
            assertTrue(current.getSaturation() > other.getSaturation());
            return null;
        });
    }

    @Test
    public void fieldTextWhenAsked() throws Exception {
        fx(() -> {
            Page p = new Page();
            p.highlight.setIncludesFieldText(true);
            assertTrue(p.highlight.apply("volume up").contains(p.field));
            return null;
        });
    }

    @Test
    public void aPageNotInASceneYetIsScrolledWhenShown() throws Exception {
        fx(() -> {
            Page p = new Page();
            p.highlight.apply("alert");
            assertTrue(p.advanced.isExpanded());
            Stage stage = p.show();
            Label alert = p.labels.get(50);
            double y = alert.localToScene(alert.getLayoutBounds()).getMinY();
            assertTrue("scrolled once shown: " + y, y >= 0 && y < 200);
            stage.hide();
            return null;
        });
    }

    @Test
    public void anotherPageMovesTheMarks() throws Exception {
        fx(() -> {
            Page p = new Page();
            Label elsewhere = new Label("Volume elsewhere");
            p.highlight.apply("volume");
            p.highlight.setRoot(new VBox(elsewhere));
            assertFalse(p.labels.get(5).getStyleClass().contains(SearchHighlight.MATCH));
            assertTrue(elsewhere.getStyleClass().contains(SearchHighlight.MATCH));
            assertEquals(1, p.highlight.getCount());
            p.highlight.clear();
            assertFalse(elsewhere.getStyleClass().contains(SearchHighlight.MATCH));
            return null;
        });
    }
}
