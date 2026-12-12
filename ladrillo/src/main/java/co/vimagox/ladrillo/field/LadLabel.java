package co.vimagox.ladrillo.field;

import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The words that name a field: a {@code Label} that follows its field and can say more than a name.
 *
 * <p><b>Parts</b>: the name ({@code text}), a {@linkplain #qualifierProperty() qualifier} drawn after it in a lighter style
 * and in brackets ("(each)"), and a {@linkplain #referenceProperty() reference}, a short code drawn last, smaller, in a
 * monospaced face. They wrap together, and a long technical name breaks after its underscores, dots and slashes. With
 * {@linkplain #helpProperty() help}, an info glyph follows, and the sentence shows in a tooltip.
 *
 * <p><b>Following its field</b> ({@link #forField(Node)}): {@code labelFor} the field; its name and help are a
 * {@code LadField}'s label and help; it is disabled, hidden and taken out of the layout with the field; it mirrors the
 * field's {@code :read-only}, {@code :invalid}, {@code :edited} and {@code :required} (a field with a {@code "required"}
 * check, marked with an asterisk). A click on the words puts the focus in the field, and toggles a check box.
 *
 * <p>Style class {@code lad-label}; the parts are {@code name}, {@code qualifier}, {@code reference},
 * {@code required-marker} and {@code help-glyph}. A screen reader reads the name, the qualifier and the reference.
 */
public class LadLabel extends Label {

    private static final PseudoClass READ_ONLY = PseudoClass.getPseudoClass("read-only");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private static final PseudoClass EDITED = PseudoClass.getPseudoClass("edited");
    private static final PseudoClass REQUIRED = PseudoClass.getPseudoClass("required");
    // drawn for Ladrillo, in a 16-unit box: a ring with an i
    private static final String INFO = "M8 1a7 7 0 1 0 0 14A7 7 0 0 0 8 1zm0 1.5a5.5 5.5 0 1 1 0 11 5.5 5.5 0 0 1 0-11z"
            + "M7.25 7h1.5v4.5h-1.5zM8 4.25a.9.9 0 1 1 0 1.8.9.9 0 0 1 0-1.8z";

    private final StringProperty qualifier = new SimpleStringProperty(this, "qualifier", "");
    private final StringProperty reference = new SimpleStringProperty(this, "reference", "");
    private final StringProperty help = new SimpleStringProperty(this, "help", "");
    private final BooleanProperty qualifierBrackets = new SimpleBooleanProperty(this, "qualifierBrackets", true);
    private final BooleanProperty clickFocusesField = new SimpleBooleanProperty(this, "clickFocusesField", true);
    private final ObjectProperty<EventHandler<ActionEvent>> onHelp = new SimpleObjectProperty<>(this, "onHelp");

    private final TextFlow flow = new TextFlow();
    private final SVGPath glyph = new SVGPath();
    private final Tooltip tip = new Tooltip();
    private boolean required;
    private Node field;
    private final InvalidationListener mirror = o -> mirror();

    public LadLabel() {
        this("");
    }

    public LadLabel(String text) {
        super(text);
        getStyleClass().add("lad-label");
        setWrapText(true);
        flow.getStyleClass().add("parts");
        flow.setManaged(false);
        glyph.setContent(INFO);
        glyph.getStyleClass().add("help-glyph");
        glyph.setOnMouseClicked(e -> {
            if (getOnHelp() != null && e.getButton() == MouseButton.PRIMARY) {
                getOnHelp().handle(new ActionEvent(this, this));
                e.consume();
            }
        });
        glyph.cursorProperty().bind(javafx.beans.binding.Bindings.when(onHelp.isNotNull())
                .then(Cursor.HAND).otherwise(Cursor.DEFAULT));
        tip.setWrapText(true);
        tip.setMaxWidth(360);
        InvalidationListener redraw = o -> parts();
        textProperty().addListener(redraw);
        qualifier.addListener(redraw);
        reference.addListener(redraw);
        help.addListener(redraw);
        qualifierBrackets.addListener(redraw);
        skinProperty().addListener(o -> adopt());
        addEventHandler(MouseEvent.MOUSE_CLICKED, this::onClick);
        parts();
    }

    /** A label for {@code field}, following it. */
    public static LadLabel forField(Node field) {
        return new LadLabel().follow(field);
    }

    /**
     * Follows {@code field}: {@code labelFor}, its state, its visibility. A {@code LadField}'s label and help become this
     * label's name and help (when the field has none, it takes this label's name). Returns this label.
     */
    public LadLabel follow(Node field) {
        this.field = field;
        setLabelFor(field);
        disableProperty().bind(field.disabledProperty());
        visibleProperty().bind(field.visibleProperty());
        managedProperty().bind(field.managedProperty());
        if (field instanceof LadField) {
            LadField<?> f = (LadField<?>) field;
            if ((f.labelProperty().get() == null || f.labelProperty().get().isEmpty()) && getText() != null
                    && !getText().isEmpty()) {
                f.labelProperty().set(getText());
            }
            textProperty().bind(f.labelProperty());
            help.bind(javafx.beans.binding.Bindings.createStringBinding(
                    () -> f.helpProperty().get() == null ? "" : f.helpProperty().get(), f.helpProperty()));
            f.validProperty().addListener(mirror);
            f.editedProperty().addListener(mirror);
            f.pendingProperty().addListener(mirror);
            f.getValidators().addListener((javafx.collections.MapChangeListener<String, Object>) c -> mirror());
            f.getMessages().addListener((ListChangeListener<Message>) c -> mirror());
        }
        if (!(field instanceof LadField) && field.getAccessibleText() == null) {
            // a plain control is named by these words, unless the app names it: kept while it still says what they said
            field.setAccessibleText(getText());
            textProperty().addListener((o, was, now) -> {
                if (java.util.Objects.equals(field.getAccessibleText(), was)) {
                    field.setAccessibleText(now);
                }
            });
        }
        ObservableValue<Boolean> editable = field instanceof TextInputControl ? ((TextInputControl) field).editableProperty()
                : field instanceof LadSpinner ? ((LadSpinner<?>) field).editableProperty() : null;
        if (editable != null) {
            editable.addListener(mirror);
        }
        mirror();
        return this;
    }

    /** Sets the qualifier; returns this label. */
    public LadLabel qualifier(String words) {
        setQualifier(words);
        return this;
    }

    /** Sets the reference; returns this label. */
    public LadLabel reference(String code) {
        setReference(code);
        return this;
    }

    private void mirror() {
        if (field == null) {
            return;
        }
        boolean readOnly = field instanceof TextInputControl ? !((TextInputControl) field).isEditable()
                : field instanceof LadSpinner && !((LadSpinner<?>) field).isEditable();
        pseudoClassStateChanged(READ_ONLY, readOnly);
        if (field instanceof LadField) {
            LadField<?> f = (LadField<?>) field;
            pseudoClassStateChanged(INVALID, !f.validProperty().get());
            pseudoClassStateChanged(EDITED, f.editedProperty().get());
            boolean r = f.getValidators().containsKey("required");
            pseudoClassStateChanged(REQUIRED, r);
            if (r != required) {
                required = r;
                parts();
            }
        }
    }

    private void onClick(MouseEvent e) {
        if (!isClickFocusesField() || field == null || e.getButton() != MouseButton.PRIMARY || field.isDisabled()
                || e.getTarget() == glyph) {
            return;
        }
        field.requestFocus();
        if (field instanceof CheckBox || field instanceof LadCheckBox) {
            ((ButtonBase) field).fire();                // as on the web: the words toggle the box
        }
    }

    // ---- the parts

    /** Whether the label draws parts of its own, or is a plain label. */
    private boolean hasParts() {
        return !isEmpty(getQualifier()) || !isEmpty(getReference()) || !isEmpty(getHelp()) || required;
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private void parts() {
        List<Node> nodes = new ArrayList<>();
        StringBuilder said = new StringBuilder(getText() == null ? "" : getText());
        if (hasParts()) {
            nodes.add(part(breakable(getText()), "name"));
            if (required) {
                nodes.add(part(" *", "required-marker"));
            }
            if (!isEmpty(getQualifier())) {
                String q = getQualifier().trim();
                nodes.add(part(" " + (isQualifierBrackets() ? "(" + q + ")" : q), "qualifier"));
                said.append(", ").append(q);
            }
            if (!isEmpty(getReference())) {
                nodes.add(part(" " + breakable(getReference().trim()), "reference"));
                said.append(", ").append(getReference().trim());
            }
            if (!isEmpty(getHelp())) {
                nodes.add(part(" ", "name"));
                nodes.add(glyph);
            }
        }
        flow.getChildren().setAll(nodes);
        boolean on = !nodes.isEmpty();
        setContentDisplay(on ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);   // the parts are drawn by the flow
        tip.setText(getHelp());
        if (!isEmpty(getHelp())) {
            Tooltip.install(this, tip);
        } else {
            Tooltip.uninstall(this, tip);
        }
        setAccessibleRole(AccessibleRole.TEXT);
        setAccessibleText(said.toString());
        setAccessibleHelp(isEmpty(getHelp()) ? null : getHelp());
        requestLayout();
    }

    private static Text part(String s, String styleClass) {
        Text t = new Text(s == null ? "" : s);
        t.getStyleClass().add(styleClass);
        return t;
    }

    /** A long technical name may break after its underscores, dots and slashes, not in the middle of a word. */
    static String breakable(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (char c : s.toCharArray()) {
            b.append(c);
            if (c == '_' || c == '.' || c == '/') {
                b.append('​');
            }
        }
        return b.toString();
    }

    private void adopt() {
        getChildren().remove(flow);
        if (getSkin() != null) {
            getChildren().add(flow);
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (getSkin() != null && !getChildren().contains(flow)) {
            adopt();
        }
        flow.setVisible(!flow.getChildren().isEmpty());
        if (flow.isVisible()) {
            double w = getWidth() - snappedLeftInset() - snappedRightInset();
            double h = flow.prefHeight(w);
            double y = snappedTopInset() + Math.max(0, (getHeight() - snappedTopInset() - snappedBottomInset() - h) / 2);
            flow.resizeRelocate(snappedLeftInset(), y, w, h);
        }
    }

    @Override
    protected double computePrefWidth(double height) {
        if (flow.getChildren().isEmpty()) {
            return super.computePrefWidth(height);
        }
        return snappedLeftInset() + Math.ceil(flow.prefWidth(-1)) + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        if (flow.getChildren().isEmpty()) {
            return super.computeMinWidth(height);
        }
        return snappedLeftInset() + Math.min(Math.ceil(flow.prefWidth(-1)), 40) + snappedRightInset();
    }

    @Override
    protected double computePrefHeight(double width) {
        if (flow.getChildren().isEmpty()) {
            return super.computePrefHeight(width);
        }
        double w = width < 0 ? -1 : width - snappedLeftInset() - snappedRightInset();
        return snappedTopInset() + Math.ceil(flow.prefHeight(w)) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    public javafx.geometry.Orientation getContentBias() {
        return javafx.geometry.Orientation.HORIZONTAL;       // the height follows the width: the parts wrap
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadLabel.class.getResource("lad-label.css").toExternalForm();
    }

    /** A stable id made from words: lower case letters and digits, hyphens between ("Max rate (each)" is "max-rate-each"). */
    public static String idFrom(String words) {
        if (words == null) {
            return "";
        }
        String plain = Normalizer.normalize(words, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
    }

    // ---- properties

    /** A few words drawn after the name, lighter, in brackets by default: a side note, not part of the name. */
    public StringProperty qualifierProperty() {
        return qualifier;
    }

    public String getQualifier() {
        return qualifier.get();
    }

    public void setQualifier(String value) {
        qualifier.set(value == null ? "" : value);
    }

    /** A short code drawn last, smaller and monospaced: the name of the same thing elsewhere (a manual, a file). */
    public StringProperty referenceProperty() {
        return reference;
    }

    public String getReference() {
        return reference.get();
    }

    public void setReference(String value) {
        reference.set(value == null ? "" : value);
    }

    /** A sentence of explanation: an info glyph follows the words, and the sentence shows in a tooltip. */
    public StringProperty helpProperty() {
        return help;
    }

    public String getHelp() {
        return help.get();
    }

    public void setHelp(String value) {
        help.set(value == null ? "" : value);
    }

    /** Whether the qualifier is drawn in brackets: on by default. */
    public BooleanProperty qualifierBracketsProperty() {
        return qualifierBrackets;
    }

    public boolean isQualifierBrackets() {
        return qualifierBrackets.get();
    }

    public void setQualifierBrackets(boolean value) {
        qualifierBrackets.set(value);
    }

    /** Whether a click on the words puts the focus in the field (and toggles a check box): on by default. */
    public BooleanProperty clickFocusesFieldProperty() {
        return clickFocusesField;
    }

    public boolean isClickFocusesField() {
        return clickFocusesField.get();
    }

    public void setClickFocusesField(boolean value) {
        clickFocusesField.set(value);
    }

    /** Called when the help glyph is clicked, to open a longer page: the glyph is then a button. */
    public ObjectProperty<EventHandler<ActionEvent>> onHelpProperty() {
        return onHelp;
    }

    public EventHandler<ActionEvent> getOnHelp() {
        return onHelp.get();
    }

    public void setOnHelp(EventHandler<ActionEvent> value) {
        onHelp.set(value);
    }

    /** The parts, for tests. */
    TextFlow flow() {
        return flow;
    }
}
