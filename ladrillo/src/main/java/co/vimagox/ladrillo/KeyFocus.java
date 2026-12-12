package co.vimagox.ladrillo;

import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TouchEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The {@code :key-focus} pseudo-class: on the focused node when the person is using the keyboard, so a focus ring shows
 * after Tab and not after a click. Installed once per scene; no UI.
 *
 * <p>The rule: the focus owner has {@code :key-focus} when the last input was a key press. A key pressed while the focus
 * stays (a click on a button, then an arrow key) gives it too. Focus moved by code follows the last input. A text input
 * (a text field, an editable combo box or spinner) has it whenever it is focused, since it is typed in.
 *
 * <p>For an app's plain JavaFX controls, the optional stylesheet {@link #STYLESHEET} hides Modena's focus colours
 * unless the node has {@code :key-focus}.
 */
public final class KeyFocus {

    /** The pseudo-class. */
    public static final PseudoClass KEY_FOCUS = PseudoClass.getPseudoClass("key-focus");

    /** Modena's focus ring only on {@code :key-focus}, for every control in the scene: add it to a scene's stylesheets. */
    public static final String STYLESHEET = KeyFocus.class.getResource("key-focus.css").toExternalForm();

    private static final Map<Scene, KeyFocus> INSTALLED = new WeakHashMap<>();

    private final Scene scene;
    private boolean keyboard;
    private Node marked;
    private final EventHandler<KeyEvent> onKey = e -> onKey();
    private final EventHandler<MouseEvent> onMouse = e -> keyboard = false;
    private final EventHandler<TouchEvent> onTouch = e -> keyboard = false;
    private final ChangeListener<Node> onFocus = (o, was, now) -> mark(now);

    private void onKey() {
        keyboard = true;
        mark(scene.getFocusOwner());
    }

    private KeyFocus(Scene scene) {
        this.scene = scene;
    }

    /** Sets {@code :key-focus} in {@code scene} from now on; installing twice does nothing. */
    public static void install(Scene scene) {
        if (INSTALLED.containsKey(scene)) {
            return;
        }
        KeyFocus k = new KeyFocus(scene);
        INSTALLED.put(scene, k);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, k.onKey);
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, k.onMouse);
        scene.addEventFilter(TouchEvent.TOUCH_PRESSED, k.onTouch);
        scene.focusOwnerProperty().addListener(k.onFocus);
        k.mark(scene.getFocusOwner());
    }

    /** Stops, and takes {@code :key-focus} off the node that has it. */
    public static void uninstall(Scene scene) {
        KeyFocus k = INSTALLED.remove(scene);
        if (k == null) {
            return;
        }
        scene.removeEventFilter(KeyEvent.KEY_PRESSED, k.onKey);
        scene.removeEventFilter(MouseEvent.MOUSE_PRESSED, k.onMouse);
        scene.removeEventFilter(TouchEvent.TOUCH_PRESSED, k.onTouch);
        scene.focusOwnerProperty().removeListener(k.onFocus);
        k.mark(null);
    }

    /** Whether {@code scene} has it installed. */
    public static boolean isInstalled(Scene scene) {
        return INSTALLED.containsKey(scene);
    }

    /** Whether {@code node} has {@code :key-focus} now. */
    public static boolean isKeyFocused(Node node) {
        return node.getPseudoClassStates().contains(KEY_FOCUS);
    }

    private void mark(Node owner) {
        Node now = owner != null && (keyboard || typedIn(owner)) ? owner : null;
        if (marked != null && marked != now) {
            marked.pseudoClassStateChanged(KEY_FOCUS, false);
        }
        marked = now;
        if (now != null) {
            now.pseudoClassStateChanged(KEY_FOCUS, true);
        }
    }

    private static boolean typedIn(Node n) {
        return n instanceof TextInputControl && ((TextInputControl) n).isEditable()
                || n instanceof ComboBoxBase && ((ComboBoxBase<?>) n).isEditable()
                || n instanceof Spinner && ((Spinner<?>) n).isEditable();
    }
}
