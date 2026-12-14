package co.vimagox.ladrillo.display;

import javafx.scene.control.Label;

/**
 * A line that says what an action will do, or what to do instead: under a button, under a step's buttons, in an empty
 * list. Smaller and fainter than the text around it, and larger with it (a window's larger text); it wraps, and it takes
 * no room while it has no text.
 *
 * <p>Its size and faintness come from its stylesheet ({@code 0.92em}, opacity 0.8: still readable at 4.5:1 on the
 * backgrounds Modena draws text on), so an app's CSS overrides them. Style class {@code lad-hint}.
 */
public class LadHint extends Label {

    public LadHint() {
        this("");
    }

    public LadHint(String text) {
        super(text);
        getStyleClass().add("lad-hint");
        setWrapText(true);
        visibleProperty().bind(textProperty().isNotEmpty());
        managedProperty().bind(visibleProperty());
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadHint.class.getResource("lad-hint.css").toExternalForm();
    }
}
