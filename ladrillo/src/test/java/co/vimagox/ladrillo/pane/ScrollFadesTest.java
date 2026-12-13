package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static co.vimagox.ladrillo.pane.PaneTestSupport.fx;
import static org.junit.Assert.*;

public class ScrollFadesTest {

    private Stage stage;
    private Region content;
    private ScrollPane pane;
    private ScrollFades fades;

    @Before
    public void open() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            content = new Region();
            content.setPrefSize(200, 100);
            pane = ScrollFades.fit(new ScrollPane(content));
            fades = new ScrollFades(pane);
            stage = new Stage();
            stage.setScene(new Scene(fades, 300, 200));
            stage.show();
            fades.applyCss();
            fades.layout();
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

    private void settle() {
        fades.applyCss();
        fades.layout();
        pane.layout();
    }

    @Test
    public void contentThatFitsShowsNoFade() throws Exception {
        fx(() -> {
            assertFalse(fades.isMoreAbove());
            assertFalse(fades.isMoreBelow());
            assertFalse(fades.lookup(".lad-scroll-fade.top").isVisible());
            assertFalse(fades.lookup(".lad-scroll-fade.bottom").isVisible());
            return null;
        });
    }

    @Test
    public void aFadeOnlyWhereThereIsMore() throws Exception {
        fx(() -> {
            content.setPrefHeight(1000);
            settle();
            assertFalse(fades.isMoreAbove());
            assertTrue(fades.isMoreBelow());
            assertTrue(pane.getPseudoClassStates().contains(PseudoClass.getPseudoClass("more-below")));
            assertTrue(fades.lookup(".lad-scroll-fade.bottom").isVisible());
            assertTrue("the fades take no clicks", fades.lookup(".lad-scroll-fade.bottom").isMouseTransparent());
            pane.setVvalue(0.5);
            assertTrue(fades.isMoreAbove());
            assertTrue(fades.isMoreBelow());
            pane.setVvalue(pane.getVmax());
            assertTrue(fades.isMoreAbove());
            assertFalse(fades.isMoreBelow());
            assertFalse(fades.lookup(".lad-scroll-fade.bottom").isVisible());
            return null;
        });
    }

    @Test
    public void fitAndQuiet() throws Exception {
        fx(() -> {
            assertTrue(pane.isFitToWidth());
            assertEquals(ScrollPane.ScrollBarPolicy.NEVER, pane.getHbarPolicy());
            ListView<String> list = ScrollFades.quiet(new ListView<>());
            ScrollFades.quiet(list);
            assertEquals(1, list.getStyleClass().stream().filter("lad-quiet-scroll"::equals).count());
            assertEquals(1, list.getStylesheets().size());
            return null;
        });
    }
}
