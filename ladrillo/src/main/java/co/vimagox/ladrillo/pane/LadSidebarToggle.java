package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.geometry.Side;
import javafx.scene.control.ToggleButton;
import javafx.scene.shape.SVGPath;

/**
 * The button that opens and shuts a {@link LadSidebar}, kept outside it so it stays reachable when the panel is shut. It
 * is a real toggle: selected while the panel is open, Space and Enter press it, and a screen reader hears it as pressed
 * or not. Its tooltip and accessible text say what a press will do. Its glyph is mirrored for a panel on the right.
 *
 * <p>Style class {@code lad-sidebar-toggle}, with {@code glyph}, drawn in the button's text colour.
 */
public class LadSidebarToggle extends ToggleButton {

    // drawn for Ladrillo, in a 16-unit box: a window with a panel at its left
    private static final String GLYPH = "M2 2h12a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H2a1 1 0 0 1-1-1V3a1 1 0 0 1 1-1zm0 1.5v9h3.5v-9z"
            + "m5 0v9H14v-9z";

    public LadSidebarToggle(LadSidebar sidebar) {
        getStyleClass().add("lad-sidebar-toggle");
        SVGPath glyph = new SVGPath();
        glyph.setContent(GLYPH);
        glyph.getStyleClass().add("glyph");
        glyph.scaleXProperty().bind(Bindings.when(sidebar.sideProperty().isEqualTo(Side.RIGHT)).then(-1).otherwise(1));
        setGraphic(glyph);
        selectedProperty().bindBidirectional(sidebar.openProperty());
        StringBinding words = Bindings.createStringBinding(
                () -> Words.get(isSelected() ? "sidebar.hide" : "sidebar.show"), selectedProperty());
        accessibleTextProperty().bind(words);
        Tooltips.install(this, words);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSidebarToggle.class.getResource("lad-sidebar-toggle.css").toExternalForm();
    }
}
