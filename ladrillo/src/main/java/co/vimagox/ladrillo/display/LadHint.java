package co.vimagox.ladrillo.display;

import javafx.scene.control.Label;
import javafx.scene.text.Font;

/**
 * A line that says what an action will do, or what to do instead: under a button, under a step's buttons, in an empty
 * list. Smaller and fainter than the text around it, it wraps, and it takes no room while it has no text.
 *
 * <p>It has no stylesheet of its own, so whatever it sits in can style it: its size and faintness are set in code and
 * give way to an app's CSS. Style class {@code lad-hint}.
 */
public class LadHint extends Label {

    /** How faint a hint is: still readable at 4.5:1 on the backgrounds Modena draws text on. */
    private static final double FAINT = 0.8;

    public LadHint() {
        this("");
    }

    public LadHint(String text) {
        super(text);
        getStyleClass().add("lad-hint");
        setWrapText(true);
        setOpacity(FAINT);
        setFont(Font.font(Font.getDefault().getFamily(), Math.round(Font.getDefault().getSize() * 0.92)));
        visibleProperty().bind(textProperty().isNotEmpty());
        managedProperty().bind(visibleProperty());
    }
}
