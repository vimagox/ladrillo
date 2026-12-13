package co.vimagox.ladrillo.pane;

import co.vimagox.ladrillo.Motion;
import co.vimagox.ladrillo.Tooltips;
import co.vimagox.ladrillo.Words;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;

/**
 * One entry of a status bar: a coloured dot for a state, a word or two, an optional count, and an optional click for
 * more. Drawn flat, it goes in any bar, row or header.
 *
 * <p>The {@link #statusProperty() status} is a pseudo-class and the dot's colour; the dot pulses while
 * {@link Status#BUSY busy} ({@link #pulseProperty()}), through {@link Motion}, so it is still when motion is off. A
 * {@link #countProperty() count} above zero shows as a badge. The {@link #detailsProperty() details} are the tooltip and the
 * accessible help. With no {@code onAction} the pill is not a tab stop and reads as text; with one it is a flat button
 * with the hand cursor, pressed by Enter or Space. A screen reader hears the text, the status's word and the count.
 *
 * <p>Style class {@code lad-status-pill}, with {@code dot}, {@code text} and {@code badge}; pseudo-classes
 * {@code :neutral}, {@code :busy}, {@code :good}, {@code :warning}, {@code :error} and {@code :clickable}. The colours are
 * {@code -lad-success}, {@code -lad-warning} and {@code -lad-error}, the notice bar's.
 */
public class LadStatusPill extends Button {

    /** What the pill says about its subject. */
    public enum Status {
        /** Nothing known yet, or nothing to say. */
        NEUTRAL,
        BUSY, GOOD, WARNING, ERROR;

        PseudoClass pseudoClass() {
            return PseudoClass.getPseudoClass(name().toLowerCase());
        }

        String wordKey() {
            return "statusPill." + name().toLowerCase();
        }
    }

    private static final PseudoClass CLICKABLE = PseudoClass.getPseudoClass("clickable");

    private final StringProperty label = new SimpleStringProperty(this, "label", "");
    private final ObjectProperty<Status> status = new SimpleObjectProperty<>(this, "status", Status.NEUTRAL);
    private final BooleanProperty pulse = new SimpleBooleanProperty(this, "pulse");
    private final IntegerProperty count = new SimpleIntegerProperty(this, "count");
    private final StringProperty details = new SimpleStringProperty(this, "details");
    private final Circle dot = new Circle(4);
    private final Label text = new Label();
    private final Label badge = new Label();
    private Runnable stopPulse;

    public LadStatusPill() {
        getStyleClass().add("lad-status-pill");
        dot.getStyleClass().add("dot");
        text.getStyleClass().add("text");
        badge.getStyleClass().add("badge");
        text.textProperty().bind(label);
        badge.textProperty().bind(count.asString());
        badge.visibleProperty().bind(count.greaterThan(0));
        badge.managedProperty().bind(badge.visibleProperty());
        HBox box = new HBox(6, dot, text, badge);
        box.setAlignment(Pos.CENTER_LEFT);
        setGraphic(box);
        setText(null);
        setMnemonicParsing(false);
        pulse.bind(status.isEqualTo(Status.BUSY));
        status.addListener((o, was, now) -> statusChanged(was));
        statusChanged(null);
        pulse.addListener(o -> pulsing());
        sceneProperty().addListener(o -> pulsing());
        onActionProperty().addListener(o -> clickable());
        clickable();
        accessibleTextProperty().bind(Bindings.createStringBinding(() -> {
            String word = Words.get(getStatus().wordKey());
            String s = label.get() == null ? "" : label.get();
            if (!word.isEmpty()) {
                s = s.isEmpty() ? word : s + ", " + word;
            }
            return count.get() > 0 ? s + ", " + count.get() : s;
        }, label, status, count));
        accessibleHelpProperty().bind(details);
        details.addListener((o, was, now) -> {
            if (now == null || now.isEmpty()) {
                Tooltips.uninstall(this);
            } else {
                Tooltips.install(this, details);
            }
        });
    }

    public LadStatusPill(String text, Status status) {
        this();
        setLabel(text);
        setStatus(status);
    }

    private void statusChanged(Status was) {
        if (was != null) {
            pseudoClassStateChanged(was.pseudoClass(), false);
        }
        pseudoClassStateChanged(getStatus().pseudoClass(), true);
    }

    private void pulsing() {
        if (stopPulse != null) {
            stopPulse.run();
            stopPulse = null;
        }
        if (pulse.get() && getScene() != null) {
            stopPulse = Motion.pulse(dot);
        }
    }

    private void clickable() {
        boolean on = getOnAction() != null;
        setFocusTraversable(on);
        setAccessibleRole(on ? AccessibleRole.BUTTON : AccessibleRole.TEXT);
        pseudoClassStateChanged(CLICKABLE, on);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadStatusPill.class.getResource("lad-status-pill.css").toExternalForm();
    }

    /** The words beside the dot. */
    public StringProperty labelProperty() {
        return label;
    }

    public String getLabel() {
        return label.get();
    }

    public void setLabel(String value) {
        label.set(value);
    }

    /** What the pill says: neutral by default. */
    public ObjectProperty<Status> statusProperty() {
        return status;
    }

    public Status getStatus() {
        return status.get();
    }

    public void setStatus(Status value) {
        status.set(value);
    }

    /** Whether the dot pulses: while busy, by default; unbind to set it. */
    public BooleanProperty pulseProperty() {
        return pulse;
    }

    /** A count shown as a badge after the words; zero hides it. */
    public IntegerProperty countProperty() {
        return count;
    }

    public int getCount() {
        return count.get();
    }

    public void setCount(int value) {
        count.set(value);
    }

    /** More about it: the tooltip and the accessible help. */
    public StringProperty detailsProperty() {
        return details;
    }

    public String getDetails() {
        return details.get();
    }

    public void setDetails(String value) {
        details.set(value);
    }

    /** The dot, for tests and for an app that styles it. */
    public Circle dot() {
        return dot;
    }
}
