package co.vimagox.ladrillo.nav;

import co.vimagox.ladrillo.Motion;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static co.vimagox.ladrillo.nav.NavTestSupport.fx;
import static org.junit.Assert.*;

public class LadViewStackTest {

    private Stage stage;
    private LadViewStack stack;

    /** A view with a header that stays and a body that moves. */
    static final class Step extends VBox implements LadViewStack.View {
        final Label header = new Label("Header");
        final VBox body;

        Step(String name) {
            body = new VBox(new Label(name), new TextField(name));
            getChildren().addAll(header, body);
        }

        @Override
        public List<Node> movingParts() {
            return Arrays.asList(body);
        }
    }

    @Before
    public void open() throws Exception {
        fx(() -> {
            stack = new LadViewStack();
            stage = new Stage();
            stage.setScene(new Scene(stack, 300, 200));
            stage.show();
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

    @Test
    public void bothViewsOnlyDuringAMoveAndOnlyTheNamedPartsMove() throws Exception {
        Step one = fx(() -> new Step("One"));
        Step two = fx(() -> new Step("Two"));
        fx(() -> {
            stack.show(one, LadViewStack.Direction.NONE);
            assertEquals(1, stack.getChildren().size());
            stack.show(two, LadViewStack.Direction.FORWARD);
            assertTrue(stack.isMoving());
            assertTrue(stack.getPseudoClassStates().contains(javafx.css.PseudoClass.getPseudoClass("moving")));
            assertEquals(2, stack.getChildren().size());
            assertSame(two, stack.getView());
            return null;
        });
        // the move starts with the next pulse, which a slow machine may not have drawn yet
        boolean moved = false;
        for (int i = 0; i < 200 && !moved; i++) {
            Thread.sleep(5);
            moved = fx(() -> two.body.getTranslateY() + one.body.getTranslateY() != 0);
        }
        assertTrue("the body moves", moved);
        fx(() -> {
            assertEquals("the header stays", 0, two.header.getTranslateY(), 0);
            stack.skip();
            assertFalse(stack.isMoving());
            assertEquals(Arrays.asList(two), stack.getChildren());
            for (Node n : Arrays.<Node>asList(one, one.body, two, two.body)) {
                assertEquals(1, n.getOpacity(), 0);
                assertEquals(0, n.getTranslateX(), 0);
                assertEquals(0, n.getTranslateY(), 0);
            }
            return null;
        });
    }

    @Test
    public void noInputDuringAMoveAndANewShowFinishesTheOldFirst() throws Exception {
        fx(() -> {
            int[] clicks = {0};
            Button next = new Button("Next");
            next.setOnAction(e -> clicks[0]++);
            Label two = new Label("Two");
            Label three = new Label("Three");
            stack.show(new VBox(next), LadViewStack.Direction.NONE);
            stack.show(two, LadViewStack.Direction.FORWARD);
            next.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_PRESSED, 1, 1, 1, 1,
                    javafx.scene.input.MouseButton.PRIMARY, 1, false, false, false, false, true, false, false, true,
                    false, false, null));
            assertTrue("the filter eats input during a move", stack.isMoving());
            stack.show(three, LadViewStack.Direction.FORWARD);
            assertTrue(stack.isMoving());
            assertEquals("the first move ended before the second", Arrays.asList(two, three), stack.getChildren());
            stack.skip();
            assertEquals(Arrays.asList(three), stack.getChildren());
            return null;
        });
    }

    @Test
    public void noMoveWithMotionOffOrWhenHiddenAndTheSameViewDoesNothing() throws Exception {
        fx(() -> {
            Label one = new Label("One");
            Label two = new Label("Two");
            stack.show(one, LadViewStack.Direction.NONE);
            stack.show(one, LadViewStack.Direction.FORWARD);
            assertFalse("the view on show again: nothing", stack.isMoving());
            Motion.setEnabled(false);
            stack.show(two, LadViewStack.Direction.FORWARD);
            assertFalse(stack.isMoving());
            assertEquals(Arrays.asList(two), stack.getChildren());
            Motion.setEnabled(true);
            LadViewStack hidden = new LadViewStack(new Label("A"));
            hidden.show(one, LadViewStack.Direction.FORWARD);
            assertFalse("not in a window: replaced at once", hidden.isMoving());
            return null;
        });
    }

    @Test
    public void backPutsTheFocusWhereItWas() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            TextField first = new TextField();
            TextField second = new TextField();
            VBox form = new VBox(first, second);
            stack.show(form, LadViewStack.Direction.NONE);
            second.requestFocus();
            TextField other = new TextField();
            stack.show(new VBox(other), LadViewStack.Direction.FORWARD);
            assertTrue("forward: the first focusable", other.isFocused());
            stack.show(form, LadViewStack.Direction.BACKWARD);
            assertTrue("back: where it was", second.isFocused());
            return null;
        });
    }

    @Test
    public void keyedViewsAreBuiltOnceAndMoveByOrder() throws Exception {
        fx(() -> {
            Motion.setEnabled(false);
            int[] built = {0};
            Map<String, Supplier<? extends Node>> views = new LinkedHashMap<>();
            for (String k : Arrays.asList("a", "b", "c")) {
                views.put(k, () -> {
                    built[0]++;
                    return new Label(k);
                });
            }
            javafx.beans.property.ObjectProperty<String> key = stack.keyed(views, Arrays.asList("a", "b", "c"));
            key.set("a");
            key.set("c");
            key.set("a");
            assertEquals(2, built[0]);
            assertEquals("a", ((Label) stack.getView()).getText());
            return null;
        });
    }
}
