package co.vimagox.ladrillo.field;

/** Where a field shows its unit. */
public enum UnitPlacement {
    /** In the text, after the number and a space: "2.5 kg" is the text. */
    IN_TEXT,
    /** Inside the box, after the text, drawn apart from it: the text is the number alone (the default). */
    INSIDE,
    /** Not drawn by the field: the layout puts {@code unitLabel()} beside it. The text is the number alone. */
    OUTSIDE
}
