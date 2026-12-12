package co.vimagox.ladrillo.button;

/** What a button is for; each a style class, drawn from Modena's colours. */
public enum ButtonKind {
    /** Modena's button. */
    DEFAULT(null),
    /** The main action: the default button's colour. */
    PRIMARY("primary"),
    /** Flat until pointed at: for actions that should not draw the eye. */
    QUIET("quiet"),
    /** An action that destroys something: in {@code -lad-danger}. */
    DESTRUCTIVE("destructive"),
    /** Looks like a link in the text. */
    LINK("link");

    final String styleClass;

    ButtonKind(String styleClass) {
        this.styleClass = styleClass;
    }
}
