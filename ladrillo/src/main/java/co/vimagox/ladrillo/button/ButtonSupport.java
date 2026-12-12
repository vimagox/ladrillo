package co.vimagox.ladrillo.button;

import co.vimagox.ladrillo.Tooltips;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What LadButton and LadToggleButton share: the kind, attention, the icon form and the widths that hold still. */
final class ButtonSupport {

    static final PseudoClass ATTENTION = PseudoClass.getPseudoClass("attention");

    final ButtonBase button;
    final ObjectProperty<ButtonKind> kind;
    final BooleanProperty attention;
    final Circle dot = new Circle(3.5);
    final List<String> widthTexts = new ArrayList<>();

    ButtonSupport(ButtonBase button) {
        this.button = button;
        kind = new SimpleObjectProperty<>(button, "kind", ButtonKind.DEFAULT);
        attention = new SimpleBooleanProperty(button, "attention");
        kind.addListener((o, was, now) -> {
            if (was != null && was.styleClass != null) {
                button.getStyleClass().remove(was.styleClass);
            }
            if (now != null && now.styleClass != null) {
                button.getStyleClass().add(now.styleClass);
            }
        });
        dot.getStyleClass().add("attention-dot");
        dot.setManaged(false);
        dot.setVisible(false);
        attention.addListener((o, was, now) -> {
            button.pseudoClassStateChanged(ATTENTION, now);
            dot.setVisible(now);
        });
    }

    /** The dot goes in the button's children once it has a skin, and is placed at the top end corner. */
    void adopt() {
        button.skinProperty().addListener(o -> {
            if (button.getSkin() != null && !childrenOf(button).contains(dot)) {
                childrenOf(button).add(dot);
            }
        });
    }

    void place() {
        if (button.getSkin() != null && !childrenOf(button).contains(dot)) {
            childrenOf(button).add(dot);
        }
        double r = dot.getRadius();
        dot.relocate(button.getWidth() - r * 2 - 3, 3);
        dot.toFront();
    }

    private static List<Node> childrenOf(ButtonBase b) {
        return Children.of(b);
    }

    /** The widest of the texts the button will show, and its own, in its font: added to its insets and graphic. */
    double prefWidth(double base) {
        if (widthTexts.isEmpty()) {
            return base;
        }
        double own = textWidth(button.getText());
        double widest = own;
        for (String t : widthTexts) {
            widest = Math.max(widest, textWidth(t));
        }
        return Math.ceil(base - own + widest);
    }

    double textWidth(String s) {
        if (s == null || s.isEmpty() || button.getContentDisplay() == ContentDisplay.GRAPHIC_ONLY) {
            return 0;
        }
        Text t = new Text(s);
        t.setFont(button.getFont());
        return t.getLayoutBounds().getWidth();
    }

    void widthFor(String... texts) {
        widthTexts.clear();
        widthTexts.addAll(Arrays.asList(texts));
        button.requestLayout();
    }

    /** An icon-only button: the glyph, and a name that is its tooltip and its accessible text. */
    static void icon(ButtonBase b, Node glyph, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("An icon-only button needs a name: it is its tooltip and accessible text");
        }
        b.setGraphic(glyph);
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.getStyleClass().add("icon-only");
        b.setAccessibleText(name);
        Tooltips.install(b, name);
    }

    /** Gives every button the width of the widest, kept so as their texts and fonts change. */
    static void sameWidth(ButtonBase... buttons) {
        boolean[] fitting = {false};
        InvalidationListener fit = o -> {
            if (fitting[0]) {
                return;
            }
            fitting[0] = true;
            try {
                double w = 0;
                for (ButtonBase b : buttons) {
                    double own = b.getMinWidth();
                    b.setMinWidth(Region.USE_COMPUTED_SIZE);
                    w = Math.max(w, b.prefWidth(-1));
                    b.setMinWidth(own);
                }
                for (ButtonBase b : buttons) {
                    if (b.getMinWidth() != w) {
                        b.setMinWidth(w);
                    }
                }
            } finally {
                fitting[0] = false;
            }
        };
        for (ButtonBase b : buttons) {
            b.textProperty().addListener(fit);
            b.fontProperty().addListener(fit);
            b.graphicProperty().addListener(fit);
            b.needsLayoutProperty().addListener(fit);
        }
        fit.invalidated(null);
    }
}
