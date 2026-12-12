package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;

/**
 * Text edited where it is shown: plain text at rest, a pencil after it on hover, and the field's border and fill while
 * editing. It holds a field the app made (a {@code TextField} or a {@code LadTextField}), so whatever listens to the field
 * keeps listening.
 *
 * <p>A click on the text or the pencil, Enter or Space on the pencil, or Tab into the field starts the edit, with the
 * whole text selected. Enter and focus loss keep the text; Escape puts the old text back, and is used up, so it does not
 * also close the panel around. With a {@code LadField}, Enter is its {@code commit()} (an invalid value stays in the edit)
 * and Escape its {@code revert()}. After the edit, the focus rests on this control, which is not a tab stop.
 *
 * <p>At rest the field is as wide as its text; editing, it takes the room the control was given. The text does not move
 * when the edit starts: the field's padding and border are there at rest too, transparent. Style class
 * {@code lad-inline-edit}, the pencil {@code inline-edit-pencil}; pseudo-class {@code :editing}.
 */
public class LadInlineEdit extends Region {

    private static final PseudoClass EDITING = PseudoClass.getPseudoClass("editing");
    // drawn for Ladrillo, in a 16-unit box: a pencil
    private static final String PENCIL = "M11.3 1.3a1 1 0 0 1 1.4 0l2 2a1 1 0 0 1 0 1.4L6 13.4 2 14l.6-4zM10.6 4 4.4 10.2l-.3 1.7"
            + " 1.7-.3L12 5.4z";

    private final TextInputControl field;
    private final Button pencil = new Button();
    private final StringProperty pencilText = new SimpleStringProperty(this, "pencilText", Words.get("inlineEdit.edit"));
    private final ReadOnlyBooleanWrapper editing = new ReadOnlyBooleanWrapper(this, "editing");
    private String before;
    private String ownStyle;
    private boolean styling;
    /** At rest: the field's border and fill transparent, its padding kept, so the text does not move when the edit starts. */
    private static final String AT_REST = "-fx-background-color: transparent; -fx-cursor: text;";

    public LadInlineEdit(TextInputControl field) {
        this.field = field;
        getStyleClass().add("lad-inline-edit");
        SVGPath glyph = new SVGPath();
        glyph.setContent(PENCIL);
        glyph.getStyleClass().add("pencil-glyph");
        pencil.setGraphic(glyph);
        pencil.getStyleClass().add("inline-edit-pencil");
        Tooltips.install(pencil, pencilText);
        pencil.setOnAction(e -> start());
        // the pencil shows over the text or the pencil, not over the room beside them; its room is kept when hidden
        pencil.opacityProperty().bind(Bindings.when(editing.not().and(field.hoverProperty().or(pencil.hoverProperty())
                .or(pencil.focusedProperty()))).then(1.0).otherwise(0.0));
        getChildren().addAll(field, pencil);
        setFocusTraversable(false);
        editing.bind(field.focusedProperty());
        editing.addListener((o, was, now) -> {
            pseudoClassStateChanged(EDITING, now);
            look();
            if (now) {
                before = field.getText();
                // the click that started the edit would undo a selection made now: select after it
                Platform.runLater(field::selectAll);
            }
            requestLayout();
        });
        field.addEventFilter(KeyEvent.KEY_PRESSED, this::key);
        // an inline style, so it reaches any field, even one with a stylesheet of its own; the app's style is kept
        ownStyle = field.getStyle();
        field.styleProperty().addListener((o, was, now) -> {
            if (!styling) {
                ownStyle = now;
                look();
            }
        });
        look();
        field.textProperty().addListener(o -> requestLayout());
        field.fontProperty().addListener(o -> requestLayout());
    }

    private void look() {
        String own = ownStyle == null ? "" : ownStyle;
        styling = true;
        try {
            field.setStyle(editing.get() ? own : own + (own.isEmpty() || own.trim().endsWith(";") ? "" : ";") + AT_REST);
        } finally {
            styling = false;
        }
    }

    private void start() {
        field.requestFocus();
        field.selectAll();
    }

    private void key(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE) {
            if (field instanceof LadField) {
                ((LadField<?>) field).revert();
            } else if (before != null) {
                field.setText(before);
            }
            end();
            e.consume();
        } else if (e.getCode() == KeyCode.ENTER) {
            if (field instanceof LadField) {
                LadField<?> f = (LadField<?>) field;
                f.commit();
                if (!f.validProperty().get()) {
                    e.consume();
                    return;                 // not a value: the edit goes on, with the field's message
                }
            }
            end();
            e.consume();
        }
    }

    /** Ends the edit, keeping the text: the focus rests on this control. */
    public void end() {
        if (field.isFocused()) {
            requestFocus();
        }
    }

    // ---- layout

    /** The field's width at rest: its text's, plus its insets, at least two em. */
    private double restWidth() {
        Text t = new Text(field.getText() == null || field.getText().isEmpty() ? field.getPromptText() : field.getText());
        t.setFont(field.getFont());
        double em = field.getFont().getSize();
        return Math.ceil(Math.max(em * 2, t.getLayoutBounds().getWidth() + 2)
                + field.snappedLeftInset() + field.snappedRightInset());
    }

    private double gap() {
        return Math.round(field.getFont().getSize() * 0.15);
    }

    @Override
    protected double computePrefWidth(double height) {
        return snappedLeftInset() + restWidth() + gap() + pencil.prefWidth(-1) + snappedRightInset();
    }

    @Override
    protected double computeMinWidth(double height) {
        return computePrefWidth(height);
    }

    @Override
    protected double computePrefHeight(double width) {
        return snappedTopInset() + Math.max(field.prefHeight(-1), pencil.prefHeight(-1)) + snappedBottomInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    public double getBaselineOffset() {
        return field.getLayoutY() + field.getBaselineOffset();
    }

    @Override
    protected void layoutChildren() {
        double x = snappedLeftInset();
        double h = getHeight() - snappedTopInset() - snappedBottomInset();
        double pw = pencil.prefWidth(-1);
        double room = getWidth() - snappedLeftInset() - snappedRightInset() - gap() - pw;
        double fw = editing.get() ? Math.max(restWidth(), room) : Math.min(restWidth(), room);
        double fh = field.prefHeight(-1);
        field.resizeRelocate(x, snappedTopInset() + (h - fh) / 2, fw, fh);
        double ph = pencil.prefHeight(-1);
        pencil.resizeRelocate(x + fw + gap(), snappedTopInset() + (h - ph) / 2, pw, ph);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadInlineEdit.class.getResource("lad-inline-edit.css").toExternalForm();
    }

    // ---- properties

    /** The field it holds. */
    public TextInputControl getField() {
        return field;
    }

    /** Whether the text is being edited: while the field has the focus. */
    public ReadOnlyBooleanProperty editingProperty() {
        return editing.getReadOnlyProperty();
    }

    public boolean isEditing() {
        return editing.get();
    }

    /** What the pencil's tooltip and accessible text say: "Edit" by default, from {@code Words}. */
    public StringProperty pencilTextProperty() {
        return pencilText;
    }

    public void setPencilText(String value) {
        pencilText.set(value);
    }

    /** The pencil, for tests. */
    Button pencil() {
        return pencil;
    }
}
