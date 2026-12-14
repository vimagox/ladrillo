package co.vimagox.ladrillo.display;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleConverter;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.AccessibleRole;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One line of text whose digits hold still as it changes: every digit takes the width of the widest digit of the font,
 * and a sign ({@code -}, {@code +}, or none) always takes the same room, so a live value never makes the text jump. Other
 * characters (a decimal point, a unit) keep their own width.
 *
 * <p>Its preferred width is that of {@link #widestTextProperty() widestText} (a sample such as {@code "-000.000"}), so it
 * does not resize as the value changes; a wider text makes it grow. {@link #emptyTextProperty() emptyText} shows when
 * there is no text. The font and colour come from CSS ({@code -fx-font}, {@code -fx-text-fill}: a label's colour by
 * default); style class {@code steady-digits}. A screen reader reads the text as it is.
 */
public class LadSteadyDigits extends Region {

    private static final String SIGNS = "-+−";

    private final StringProperty text = new SimpleStringProperty(this, "text");
    private final StringProperty widestText = new SimpleStringProperty(this, "widestText", "");
    private final StringProperty emptyText = new SimpleStringProperty(this, "emptyText", "—");
    private final ObjectProperty<HPos> alignment = new SimpleObjectProperty<>(this, "alignment", HPos.RIGHT);

    private final StyleableObjectProperty<Font> font = new StyleableObjectProperty<Font>(Font.getDefault()) {
        @Override
        public Object getBean() {
            return LadSteadyDigits.this;
        }

        @Override
        public String getName() {
            return "font";
        }

        @Override
        public CssMetaData<LadSteadyDigits, Font> getCssMetaData() {
            return FONT;
        }

        @Override
        protected void invalidated() {
            digitWidth = -1;
            rebuild();
        }
    };

    private final StyleableObjectProperty<Paint> textFill = new StyleableObjectProperty<Paint>(Color.BLACK) {
        @Override
        public Object getBean() {
            return LadSteadyDigits.this;
        }

        @Override
        public String getName() {
            return "textFill";
        }

        @Override
        public CssMetaData<LadSteadyDigits, Paint> getCssMetaData() {
            return TEXT_FILL;
        }

        @Override
        protected void invalidated() {
            for (javafx.scene.Node n : getChildren()) {
                ((Text) n).setFill(get());
            }
        }
    };

    private double digitWidth = -1;

    public LadSteadyDigits() {
        this(null);
    }

    public LadSteadyDigits(String text) {
        getStyleClass().add("steady-digits");
        setAccessibleRole(AccessibleRole.TEXT);
        this.text.set(text);
        this.text.addListener(o -> rebuild());
        emptyText.addListener(o -> rebuild());
        widestText.addListener(o -> requestLayout());
        alignment.addListener(o -> requestLayout());
        accessibleTextProperty().bind(this.text);
        rebuild();
    }

    /** What is shown, already formatted; {@code null} shows {@link #emptyTextProperty() emptyText}. */
    public StringProperty textProperty() {
        return text;
    }

    public String getText() {
        return text.get();
    }

    public void setText(String value) {
        text.set(value);
    }

    /** A sample of the widest text expected ({@code "-000.000"}): the preferred width. Empty: the text's own width. */
    public StringProperty widestTextProperty() {
        return widestText;
    }

    public String getWidestText() {
        return widestText.get();
    }

    public void setWidestText(String value) {
        widestText.set(value);
    }

    /** What shows when there is no text: a dash by default. */
    public StringProperty emptyTextProperty() {
        return emptyText;
    }

    public void setEmptyText(String value) {
        emptyText.set(value);
    }

    /** Where the text sits in a wider box: right by default, so decimal points and units line up in a column. */
    public ObjectProperty<HPos> alignmentProperty() {
        return alignment;
    }

    public void setAlignment(HPos value) {
        alignment.set(value);
    }

    /** The font, from CSS ({@code -fx-font}) by default. */
    public ObjectProperty<Font> fontProperty() {
        return font;
    }

    public Font getFont() {
        return font.get();
    }

    public void setFont(Font value) {
        font.set(value);
    }

    public Paint getTextFill() {
        return textFill.get();
    }

    public void setTextFill(Paint value) {
        textFill.set(value);
    }

    /** The text as drawn: the text, or the empty text. */
    String shown() {
        String t = getText();
        return t == null || t.isEmpty() ? (emptyText.get() == null ? "" : emptyText.get()) : t;
    }

    private void rebuild() {
        String s = shown();
        List<Text> parts = new ArrayList<>(s.length());
        for (int i = 0; i < s.length(); i++) {
            Text t = new Text(String.valueOf(s.charAt(i)));
            t.setFont(getFont());
            t.setFill(getTextFill());
            t.setTextOrigin(VPos.BASELINE);
            t.setManaged(false);
            parts.add(t);
        }
        getChildren().setAll(parts);
        requestLayout();
    }

    // ---- measuring

    private double digitWidth() {
        if (digitWidth < 0) {
            double w = 0;
            for (char c = '0'; c <= '9'; c++) {
                w = Math.max(w, advance(String.valueOf(c)));
            }
            digitWidth = w;
        }
        return digitWidth;
    }

    private double signWidth() {
        double w = 0;
        for (char c : SIGNS.toCharArray()) {
            w = Math.max(w, advance(String.valueOf(c)));
        }
        return w;
    }

    private double advance(String s) {
        Text t = new Text(s);
        t.setFont(getFont());
        return t.getLayoutBounds().getWidth();
    }

    /** The width of one character's slot: a digit's, a sign's, or its own. */
    private double slot(char c, boolean first) {
        if (Character.isDigit(c)) {
            return digitWidth();
        }
        if (first && SIGNS.indexOf(c) >= 0) {
            return signWidth();
        }
        return advance(String.valueOf(c));
    }

    private double widthOf(String s) {
        double w = 0;
        boolean signed = !s.isEmpty() && SIGNS.indexOf(s.charAt(0)) >= 0;
        for (int i = 0; i < s.length(); i++) {
            w += slot(s.charAt(i), i == 0);
        }
        return w + (signed || !startsWithDigit(s) ? 0 : signRoom(s));
    }

    private boolean startsWithDigit(String s) {
        return !s.isEmpty() && Character.isDigit(s.charAt(0));
    }

    /** A number with no sign keeps the sign's room, when the widest text has a sign: crossing zero moves nothing. */
    private double signRoom(String s) {
        String w = getWidestText();
        return w != null && !w.isEmpty() && SIGNS.indexOf(w.charAt(0)) >= 0 ? signWidth() : 0;
    }

    private double lineHeight() {
        Text t = new Text("0");
        t.setFont(getFont());
        return t.getLayoutBounds().getHeight();
    }

    private double ascent() {
        Text t = new Text("0");
        t.setFont(getFont());
        return t.getBaselineOffset();
    }

    @Override
    protected double computePrefWidth(double height) {
        String w = getWidestText();
        double own = widthOf(shown());
        double sample = w == null || w.isEmpty() ? 0 : widthOf(w);
        return snappedLeftInset() + Math.ceil(Math.max(own, sample)) + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return computePrefWidth(height);
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + Math.ceil(lineHeight()) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    public double getBaselineOffset() {
        return snappedTopInset() + ascent();
    }

    @Override
    protected void layoutChildren() {
        String s = shown();
        double content = getWidth() - snappedLeftInset() - snappedRightInset();
        double w = widthOf(s);
        double x = snappedLeftInset();
        if (getAlignmentValue() == HPos.RIGHT) {
            x += content - w;
        } else if (getAlignmentValue() == HPos.CENTER) {
            x += (content - w) / 2;
        }
        if (startsWithDigit(s)) {
            x += signRoom(s);
        }
        double y = getBaselineOffset();
        for (int i = 0; i < getChildren().size() && i < s.length(); i++) {
            Text t = (Text) getChildren().get(i);
            double slot = slot(s.charAt(i), i == 0);
            double own = t.getLayoutBounds().getWidth();
            t.relocate(0, 0);
            t.setLayoutX(Math.round(x + (slot - own) / 2));      // a narrow digit sits in the middle of its slot
            t.setLayoutY(Math.round(y));
            x += slot;
        }
    }

    private HPos getAlignmentValue() {
        return alignment.get() == null ? HPos.RIGHT : alignment.get();
    }

    // ---- CSS

    private static final CssMetaData<LadSteadyDigits, Font> FONT =
            new javafx.css.FontCssMetaData<LadSteadyDigits>("-fx-font", Font.getDefault()) {
                @Override
                public boolean isSettable(LadSteadyDigits n) {
                    return !n.font.isBound();
                }

                @Override
                public javafx.css.StyleableProperty<Font> getStyleableProperty(LadSteadyDigits n) {
                    return n.font;
                }
            };

    private static final CssMetaData<LadSteadyDigits, Paint> TEXT_FILL =
            new CssMetaData<LadSteadyDigits, Paint>("-fx-text-fill", StyleConverter.getPaintConverter(), Color.BLACK) {
                @Override
                public boolean isSettable(LadSteadyDigits n) {
                    return !n.textFill.isBound();
                }

                @Override
                public javafx.css.StyleableProperty<Paint> getStyleableProperty(LadSteadyDigits n) {
                    return n.textFill;
                }
            };

    private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

    static {
        List<CssMetaData<? extends Styleable, ?>> l = new ArrayList<>(Region.getClassCssMetaData());
        l.add(FONT);
        l.add(TEXT_FILL);
        STYLEABLES = Collections.unmodifiableList(l);
    }

    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return STYLEABLES;
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return STYLEABLES;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSteadyDigits.class.getResource("steady-digits.css").toExternalForm();
    }
}
