package co.vimagox.ladrillo.pane;

import javafx.css.PseudoClass;

/** What a notice is about; each is a pseudo-class ({@code :info}, {@code :success}, {@code :warning}, {@code :error}). */
public enum Kind {
    INFO, SUCCESS, WARNING, ERROR;

    final PseudoClass pseudoClass = PseudoClass.getPseudoClass(name().toLowerCase(java.util.Locale.ROOT));

    // drawn for Ladrillo, in a 16-unit box
    String glyph() {
        switch (this) {
            case SUCCESS:
                return "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zm3.3 4.3 1.4 1.4L7 12.4 3.3 8.7l1.4-1.4L7 9.6z";
            case WARNING:
                return "M8 1 .5 14.5h15zm-.9 5h1.8v4H7.1zm0 5h1.8v1.8H7.1z";
            case ERROR:
                return "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zM7.1 4h1.8v5H7.1zm0 6.2h1.8V12H7.1z";
            default:
                return "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zm-.9 6h1.8v5H7.1zM8 3.6a1 1 0 1 1 0 2 1 1 0 0 1 0-2z";
        }
    }

    String wordKey() {
        return "notice." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
