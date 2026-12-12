package co.vimagox.ladrillo.button;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;

import java.util.List;

/**
 * A toggle button with a text, a graphic and a name for each state: "Lock" and "Unlock" are one button, and a screen
 * reader hears "Show the panel" or "Hide the panel" as it changes. The width is the wider state's, so the row does not
 * move. The same kinds, attention dot and icon form as {@link LadButton}.
 *
 * <p>Style class {@code lad-toggle-button}, plus the kind's; pseudo-class {@code :attention}.
 */
public class LadToggleButton extends ToggleButton implements Children.Owner {

    private final ButtonSupport support = new ButtonSupport(this);
    private final StringProperty unselectedText = new SimpleStringProperty(this, "unselectedText");
    private final StringProperty selectedText = new SimpleStringProperty(this, "selectedText");
    private final ObjectProperty<Node> unselectedGraphic = new SimpleObjectProperty<>(this, "unselectedGraphic");
    private final ObjectProperty<Node> selectedGraphic = new SimpleObjectProperty<>(this, "selectedGraphic");
    private final StringProperty unselectedName = new SimpleStringProperty(this, "unselectedName");
    private final StringProperty selectedName = new SimpleStringProperty(this, "selectedName");

    public LadToggleButton() {
        this(null, null);
    }

    /** A toggle that says {@code text} when off and {@code selectedText} when on. */
    public LadToggleButton(String text, String selectedText) {
        getStyleClass().add("lad-toggle-button");
        support.adopt();
        unselectedText.set(text);
        this.selectedText.set(selectedText);
        javafx.beans.InvalidationListener show = o -> show();
        selectedProperty().addListener(show);
        unselectedText.addListener(show);
        this.selectedText.addListener(show);
        unselectedGraphic.addListener(show);
        selectedGraphic.addListener(show);
        unselectedName.addListener(show);
        selectedName.addListener(show);
        show();
    }

    /** An icon-only toggle: {@code name} when off and {@code selectedName} when on are its tooltip and accessible text. */
    public static LadToggleButton icon(Node glyph, String name, String selectedName) {
        LadToggleButton b = new LadToggleButton();
        ButtonSupport.icon(b, glyph, name);
        b.unselectedGraphic.set(glyph);
        b.unselectedName.set(name);
        b.selectedName.set(selectedName);
        co.vimagox.ladrillo.Tooltips.install(b, javafx.beans.binding.Bindings.when(b.selectedProperty())
                .then(b.selectedName).otherwise(b.unselectedName));
        return b;
    }

    private void show() {
        boolean on = isSelected();
        String t = on && selectedText.get() != null ? selectedText.get() : unselectedText.get();
        if (t != null) {
            setText(t);
        }
        Node g = on && selectedGraphic.get() != null ? selectedGraphic.get() : unselectedGraphic.get();
        if (g != null) {
            setGraphic(g);
        }
        String n = on && selectedName.get() != null ? selectedName.get() : unselectedName.get();
        if (n != null) {
            setAccessibleText(n);
        }
        if (selectedText.get() != null && unselectedText.get() != null) {
            support.widthFor(unselectedText.get(), selectedText.get());
        }
    }

    /** The widest of these texts and its own: the button's width. */
    public LadToggleButton widthFor(String... texts) {
        support.widthFor(texts);
        return this;
    }

    @Override
    protected double computePrefWidth(double height) {
        return support.prefWidth(super.computePrefWidth(height));
    }

    @Override
    protected double computeMinWidth(double height) {
        return support.widthTexts.isEmpty() ? super.computeMinWidth(height) : computePrefWidth(height);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        support.place();
    }

    @Override
    public List<Node> ownChildren() {
        return getChildren();
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadButton.class.getResource("lad-button.css").toExternalForm();
    }

    // ---- properties

    /** What it says when off; {@code null}: its text is the app's to set. */
    public StringProperty unselectedTextProperty() {
        return unselectedText;
    }

    /** What it says when on; {@code null}: the same as off. */
    public StringProperty selectedTextProperty() {
        return selectedText;
    }

    public void setSelectedText(String value) {
        selectedText.set(value);
    }

    /** Its graphic when on; {@code null}: the same as off. */
    public ObjectProperty<Node> selectedGraphicProperty() {
        return selectedGraphic;
    }

    /** Its accessible text when off. */
    public StringProperty unselectedNameProperty() {
        return unselectedName;
    }

    /** Its accessible text when on: "Hide the panel" where off is "Show the panel". */
    public StringProperty selectedNameProperty() {
        return selectedName;
    }

    public void setSelectedName(String value) {
        selectedName.set(value);
    }

    public ObjectProperty<ButtonKind> kindProperty() {
        return support.kind;
    }

    public void setKind(ButtonKind value) {
        support.kind.set(value == null ? ButtonKind.DEFAULT : value);
    }

    public BooleanProperty attentionProperty() {
        return support.attention;
    }

    public void setAttention(boolean value) {
        support.attention.set(value);
    }
}
