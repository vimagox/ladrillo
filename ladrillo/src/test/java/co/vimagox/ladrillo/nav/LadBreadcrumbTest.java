package co.vimagox.ladrillo.nav;

import co.vimagox.ladrillo.Words;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static co.vimagox.ladrillo.nav.NavTestSupport.fx;
import static org.junit.Assert.*;

public class LadBreadcrumbTest {

    private Stage stage;
    private LadBreadcrumb<String> crumb;
    private final List<String> went = new ArrayList<>();

    @Before
    public void open() throws Exception {
        fx(() -> {
            Words.setLocale(Locale.ENGLISH);
            crumb = new LadBreadcrumb<>("Home", "Kitchen", "Recipes", "Bread");
            crumb.setOnStep(went::add);
            Pane root = new Pane(crumb);
            stage = new Stage();
            stage.setScene(new Scene(root, 600, 80));
            stage.show();
            crumb.resize(crumb.prefWidth(-1), crumb.prefHeight(-1));
            crumb.layout();
            return null;
        });
    }

    @After
    public void close() throws Exception {
        fx(() -> {
            stage.hide();
            Words.reset();
            return null;
        });
    }

    private List<Labeled> steps() {
        return crumb.getChildrenUnmodifiable().stream()
                .filter(n -> n.getStyleClass().contains("lad-breadcrumb-step")
                        && !n.getStyleClass().contains("lad-breadcrumb-overflow"))
                .map(n -> (Labeled) n).collect(Collectors.toList());
    }

    @Test
    public void parentsAreLinksTheCurrentStepIsNot() throws Exception {
        fx(() -> {
            List<Labeled> s = steps();
            assertEquals(4, s.size());
            assertTrue(s.get(0) instanceof Hyperlink);
            assertTrue(s.get(3) instanceof Label);
            assertTrue(s.get(3).getPseudoClassStates().contains(PseudoClass.getPseudoClass("current")));
            assertEquals("Bread, the current page", s.get(3).getAccessibleText());
            ((Hyperlink) s.get(1)).fire();
            assertEquals("Kitchen", went.get(0));
            assertEquals("Home › Kitchen › Recipes › Bread", crumb.pathText());
            crumb.setClickable(LadBreadcrumb.Clickable.NONE);
            assertTrue(steps().stream().noneMatch(n -> n instanceof Hyperlink));
            return null;
        });
    }

    @Test
    public void enterPressesAStepAndRightMovesToTheNext() throws Exception {
        fx(() -> {
            List<Labeled> s = steps();
            s.get(0).requestFocus();
            s.get(0).fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.RIGHT, false, false, false, false));
            assertTrue(s.get(1).isFocused());
            s.get(1).fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
            assertEquals("Kitchen", went.get(0));
            return null;
        });
    }

    @Test
    public void aNarrowPathLosesItsStartNotItsEnd() throws Exception {
        fx(() -> {
            crumb.getPath().setAll("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "The current page");
            crumb.applyCss();
            crumb.resize(200, crumb.prefHeight(-1));
            crumb.layout();
            assertTrue(crumb.firstShown() > 0);
            Node overflow = crumb.lookup(".lad-breadcrumb-overflow");
            assertTrue(overflow.isVisible());
            assertTrue("the ellipsis is clickable, like the steps it stands for",
                    overflow.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("clickable")));
            Labeled last = steps().get(steps().size() - 1);
            assertTrue(last.isVisible());
            assertTrue("the current step fits", last.getBoundsInParent().getMaxX() <= 200 + 0.5);
            return null;
        });
    }

    @Test
    public void theLeadingMarkStaysAcrossPathChanges() throws Exception {
        fx(() -> {
            Rectangle mark = new Rectangle(4, 12);
            crumb.setLeading(mark);
            crumb.getPath().setAll("A", "B");
            assertSame(mark, crumb.getChildrenUnmodifiable().get(0));
            return null;
        });
    }
}
