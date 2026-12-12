package co.vimagox.ladrillo.button;

import javafx.scene.Node;
import javafx.scene.Parent;

import java.util.List;

/** A control's own children list, for the parts a Ladrillo button draws over its skin. */
final class Children {

    private Children() {
    }

    static List<Node> of(Parent p) {
        if (p instanceof Owner) {
            return ((Owner) p).ownChildren();
        }
        throw new IllegalArgumentException("not a Ladrillo button");
    }

    /** A button that gives its children list to its support. */
    interface Owner {
        List<Node> ownChildren();
    }
}
