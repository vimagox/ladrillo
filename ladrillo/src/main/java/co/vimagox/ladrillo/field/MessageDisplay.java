package co.vimagox.ladrillo.field;

/** Where a field shows what its checks say. */
public enum MessageDisplay {
    /** In the field's tooltip, in place of the app's own while there are messages (the default). */
    TOOLTIP,
    /** Nowhere but the accessible help: whoever lays the field out shows {@link LadField#getMessages()}. */
    NONE
}
