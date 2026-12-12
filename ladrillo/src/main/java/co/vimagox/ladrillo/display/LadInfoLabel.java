package co.vimagox.ladrillo.display;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;

/**
 * One line of description that never wraps: text that does not fit is cut with an ellipsis, the whole text is one hover
 * away in a tooltip, and a small info glyph at the right edge says there is more. It is one line tall even when empty, and
 * never widens its container (its minimum width is zero).
 *
 * <p>{@link #detailsProperty() details} is the tooltip's text when it differs from the line's (a summary on the line, the
 * long version on hover). The tooltip and the glyph show when the text is {@linkplain #cutProperty() cut} or there are
 * details, or whenever there is text with {@link TooltipWhen#ALWAYS}. A screen reader reads the whole text, and the
 * details as help.
 *
 * <p>Style class {@code lad-info-label} (and {@code label}); the glyph is {@code info-glyph}, in the text's colour, paler;
 * pseudo-classes {@code :cut} and {@code :empty}. It has no stylesheet of its own, so a pane it sits in can style it.
 */
public class LadInfoLabel extends Label {

    /** When the tooltip, and the glyph, show. */
    public enum TooltipWhen {
        /** When the text is cut, or there are details (the default). */
        CUT,
        /** Whenever there is text. */
        ALWAYS
    }

    // drawn for Ladrillo, in a 16-unit box: a ring with an i
    private static final String INFO = "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zm0 1.5a5.5 5.5 0 1 1 0 11 5.5 5.5 0 0 1 0-11z"
            + "M7.25 7h1.5v4.5h-1.5zM8 4.25a.9.9 0 1 1 0 1.8.9.9 0 0 1 0-1.8z";
    private static final PseudoClass CUT = PseudoClass.getPseudoClass("cut");
    private static final PseudoClass EMPTY = PseudoClass.getPseudoClass("empty");

    private final StringProperty details = new SimpleStringProperty(this, "details");
    private final ObjectProperty<TooltipWhen> tooltipWhen = new SimpleObjectProperty<>(this, "tooltipWhen", TooltipWhen.CUT);
    private final ReadOnlyBooleanWrapper cut = new ReadOnlyBooleanWrapper(this, "cut");
    private final SVGPath glyph = new SVGPath();
    private final Tooltip tip = new Tooltip();
    private boolean tipInstalled;
    private Border room;

    public LadInfoLabel() {
        this("");
    }

    public LadInfoLabel(String text) {
        super(text);
        getStyleClass().add("lad-info-label");
        setWrapText(false);
        setTextOverrun(OverrunStyle.ELLIPSIS);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        glyph.setContent(INFO);
        glyph.getStyleClass().add("info-glyph");
        glyph.setManaged(false);
        glyph.setVisible(false);
        // no stylesheet of its own, so the pane it sits in can colour its text: the glyph follows the text's colour,
        // paler, full on hover; set from code, so an app's CSS on .info-glyph still wins
        javafx.beans.InvalidationListener tint = o -> tintGlyph();
        textFillProperty().addListener(tint);
        hoverProperty().addListener(tint);
        tintGlyph();
        tip.setWrapText(true);
        tip.setMaxWidth(420);
        textProperty().addListener(o -> update());
        details.addListener(o -> update());
        tooltipWhen.addListener(o -> update());
        skinProperty().addListener(o -> adopt());
        accessibleTextProperty().bind(textProperty());
        accessibleHelpProperty().bind(details);
        update();
    }

    private void adopt() {
        getChildren().remove(glyph);
        if (getSkin() != null) {
            getChildren().add(glyph);
        }
    }

    private void tintGlyph() {
        javafx.scene.paint.Paint p = getTextFill();
        glyph.setFill(p instanceof javafx.scene.paint.Color && !isHover()
                ? ((javafx.scene.paint.Color) p).deriveColor(0, 1, 1, 0.55) : p);
    }

    /** Whether the tooltip and the glyph have something to say. */
    private boolean telling() {
        String t = getText();
        boolean text = t != null && !t.isEmpty();
        boolean extra = getDetails() != null && !getDetails().isEmpty() && !getDetails().equals(t);
        return extra || (text && (getTooltipWhen() == TooltipWhen.ALWAYS || isCut()));
    }

    private void update() {
        String t = getText();
        pseudoClassStateChanged(EMPTY, t == null || t.isEmpty());
        boolean tell = telling();
        String d = getDetails();
        tip.setText(d != null && !d.isEmpty() ? d : t);
        if (tell && !tipInstalled) {
            Tooltip.install(this, tip);
            tipInstalled = true;
        } else if (!tell && tipInstalled) {
            Tooltip.uninstall(this, tip);
            tipInstalled = false;
        }
        if (glyph.isVisible() != tell) {
            glyph.setVisible(tell);
            makeRoom(tell);
        }
    }

    /** Room at the right for the glyph: a transparent border, so the text is cut before it and the padding stays CSS's. */
    private void makeRoom(boolean on) {
        if (on) {
            double w = Math.ceil(glyph.getLayoutBounds().getWidth() + gap());
            room = new Border(new BorderStroke(Color.TRANSPARENT, BorderStrokeStyle.SOLID, CornerRadii.EMPTY,
                    new BorderWidths(0, w, 0, 0)));
            setBorder(room);
        } else if (getBorder() == room) {
            setBorder(null);
            room = null;
        }
        requestLayout();
    }

    private double gap() {
        return Math.round(getFont().getSize() * 0.4);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (getSkin() != null && !getChildren().contains(glyph)) {
            adopt();
        }
        String t = getText();
        double room = getWidth() - snappedLeftInset() - snappedRightInset();
        Text probe = new Text(t == null ? "" : t);
        probe.setFont(getFont());
        boolean isCut = t != null && !t.isEmpty() && probe.getLayoutBounds().getWidth() > room + 0.5;
        if (isCut != cut.get()) {
            cut.set(isCut);
            pseudoClassStateChanged(CUT, isCut);
            update();
        }
        if (glyph.isVisible()) {
            double gw = glyph.getLayoutBounds().getWidth();
            double gh = glyph.getLayoutBounds().getHeight();
            // the room is outside the padding: the glyph ends where the padding starts, a gap after the text
            double right = getWidth() - (getPadding() == null ? 0 : getPadding().getRight());
            glyph.relocate(Math.round(right - gw), Math.round((getHeight() - gh) / 2));
        }
    }

    /** One line of the font, with or without text: the rows below do not move when the text comes or goes. */
    @Override
    protected double computePrefHeight(double width) {
        Text line = new Text("Xg");
        line.setFont(getFont());
        double one = snappedTopInset() + Math.ceil(line.getLayoutBounds().getHeight()) + snappedBottomInset();
        return Math.max(super.computePrefHeight(width), one);
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected double computeMaxHeight(double width) {
        return computePrefHeight(width);
    }

    // ---- properties

    /** The tooltip's text when it differs from the line's; {@code null}: the line's own text. */
    public StringProperty detailsProperty() {
        return details;
    }

    public String getDetails() {
        return details.get();
    }

    public void setDetails(String value) {
        details.set(value);
    }

    /** When the tooltip and the glyph show: {@link TooltipWhen#CUT} by default. */
    public ObjectProperty<TooltipWhen> tooltipWhenProperty() {
        return tooltipWhen;
    }

    public TooltipWhen getTooltipWhen() {
        return tooltipWhen.get();
    }

    public void setTooltipWhen(TooltipWhen value) {
        tooltipWhen.set(value == null ? TooltipWhen.CUT : value);
    }

    /** Whether the text does not fit the width the label was given, worked out at each layout. */
    public ReadOnlyBooleanProperty cutProperty() {
        return cut.getReadOnlyProperty();
    }

    public boolean isCut() {
        return cut.get();
    }

    /** The glyph, for tests. */
    SVGPath glyph() {
        return glyph;
    }

    /** The tooltip, for tests. */
    Tooltip tip() {
        return tip;
    }

    /** Whether the tooltip is installed, for tests. */
    boolean hasTip() {
        return tipInstalled;
    }
}
