package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.scene.control.CheckBox;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A check box for any two values: a {@link CheckBox} whose value is one of two values of the app's type, the
 * {@linkplain #getOnValue() on value} when it is checked and the {@linkplain #getOffValue() off value} when it is not
 * ({@code true}/{@code false}, {@code 1}/{@code 0}, {@code "ON"}/{@code "OFF"}, two constants of an enum), with checks and
 * their messages.
 *
 * <p>A click (or the space bar) is a commit: the value becomes the other one at once, before {@code onAction} runs. A value
 * that is neither of the two is shown as indeterminate, and is not changed: {@code null} is no value yet (a
 * {@linkplain Validators#required() required} check makes it an error), any other value is an error, with its message. With
 * {@link #setAllowIndeterminate allowIndeterminate}, a person may also pick neither, which is {@code null}.
 *
 * <p>Set the value, not {@code selected}: {@code setSelected} and {@code setIndeterminate} from code are taken as a click
 * would be, so they reach a commit handler too.
 *
 * <p>With a {@linkplain #commitHandlerProperty() commit handler} (a submission attaches one: {@code Submission.attach(field)})
 * a click is committed to the handler; the check box then shows what was clicked, {@code :pending}, and takes no click and no
 * key until the handler has its answer, when it shows the value again. A handler that does not take the commit leaves the
 * value as it was.
 *
 * <p>The app's own tooltip, accessible text and accessible help are kept, as in every Ladrillo field: messages show in the
 * tooltip and the accessible help while there are any.
 *
 * <p>Style class {@code lad-check-box} (and {@code check-box}); pseudo-classes {@code :invalid}, {@code :warning},
 * {@code :pending} (and Modena's {@code :selected}, {@code :indeterminate}); looked-up colours {@code -lad-invalid},
 * {@code -lad-invalid-tint}, {@code -lad-warning}, {@code -lad-pending}.
 *
 * @param <T> the value's type, the app's
 */
public class LadCheckBox<T> extends CheckBox implements LadField<T> {

    private final T onValue;
    private final T offValue;
    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final FieldSupport<T> support = new FieldSupport<>(this, this::pseudoClassStateChanged, this::refresh);

    private boolean hasPendingValue;      // while pending: what was committed, which may be null
    private T pendingValue;
    private boolean showing;              // the field sets selected and indeterminate itself

    /** A check box whose value is {@code on} when checked and {@code off} when not; it starts at {@code off}. */
    public LadCheckBox(T on, T off) {
        this(on, off, off);
    }

    /** A check box whose value is {@code on} when checked and {@code off} when not, starting at {@code value}. */
    public LadCheckBox(T on, T off, T value) {
        if (Objects.equals(on, off)) {
            throw new IllegalArgumentException("The two values are the same: " + on);
        }
        this.onValue = on;
        this.offValue = off;
        getStyleClass().add("lad-check-box");
        this.value.set(value);
        showValue(value);

        this.value.addListener((o, was, now) -> onValue());
        pending.addListener((o, was, now) -> onPending(now));
        commitHandler.addListener(support.recheck);
        InvalidationListener byCode = o -> {
            ((ObservableValue<?>) o).getValue();
            if (!showing) {
                onShownByCode();
            }
        };
        selectedProperty().addListener(byCode);
        indeterminateProperty().addListener(byCode);

        // while pending, nothing arms the box: no pressed look, no click, no space bar
        addEventFilter(MouseEvent.MOUSE_PRESSED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_RELEASED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_CLICKED, this::consumeWhilePending);
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.SPACE) {
                consumeWhilePending(e);
            }
        });
        addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            if (e.getCode() == KeyCode.SPACE) {
                consumeWhilePending(e);
            }
        });
        refresh();
    }

    /** A check box for {@code true} (checked) and {@code false}, starting at {@code false}. */
    public static LadCheckBox<Boolean> forBoolean() {
        return new LadCheckBox<>(true, false);
    }

    /** A check box for {@code true} (checked) and {@code false}, starting at {@code false}, with {@code text} beside it. */
    public static LadCheckBox<Boolean> forBoolean(String text) {
        LadCheckBox<Boolean> box = forBoolean();
        box.setText(text);
        return box;
    }

    // ---- the click

    /**
     * What a click does: the value becomes the other one (from neither, the on value), or, with {@code allowIndeterminate},
     * goes on, off, neither ({@code null}) and on again. Then {@code onAction} runs. Nothing while pending or disabled.
     */
    @Override
    public void fire() {
        if (isPending() || isDisabled()) {
            return;
        }
        T now = shown();
        T next;
        if (Objects.equals(now, onValue)) {
            next = offValue;
        } else if (Objects.equals(now, offValue) && isAllowIndeterminate()) {
            next = null;
        } else {
            next = onValue;
        }
        take(next);
        fireEvent(new ActionEvent());
    }

    /** Nothing to take: a click is already a commit. Returns false. */
    @Override
    public boolean commit() {
        return false;
    }

    /** Nothing to drop: the check box always shows its value. */
    @Override
    public void revert() {
    }

    private boolean take(T v) {
        CommitHandler<T> handler = getCommitHandler();
        if (handler == null) {
            value.set(v);
            showValue(v);                     // also when the value was already v: a click on neither shows it again
            refresh();
            return true;
        }
        hasPendingValue = true;
        pendingValue = v;
        showValue(v);
        boolean taken = handler.commit(v);
        if (!isPending()) {                   // answered at once, or not taken
            hasPendingValue = false;
            pendingValue = null;
            showValue(getValue());
        }
        refresh();
        return taken;
    }

    private void onShownByCode() {
        if (isPending()) {                    // code is ignored while pending, as a click is
            showValue(hasPendingValue ? pendingValue : getValue());
            return;
        }
        T v = shown();
        if (!Objects.equals(v, getValue())) {
            take(v);
        } else {
            refresh();
        }
    }

    private void onValue() {
        if (!isPending()) {
            showValue(getValue());
        }
        refresh();
    }

    private void onPending(boolean now) {
        if (!now) {                           // the wait is over: show the value as it is now
            hasPendingValue = false;
            pendingValue = null;
            showValue(getValue());
        }
        refresh();
    }

    private void consumeWhilePending(Event e) {
        if (isPending()) {
            e.consume();
        }
    }

    // ---- what it shows

    /** The value the box shows: on when checked, off when not, {@code null} when indeterminate. */
    private T shown() {
        if (isIndeterminate()) {
            return null;
        }
        return isSelected() ? onValue : offValue;
    }

    private void showValue(T v) {
        showing = true;
        try {
            if (Objects.equals(v, onValue)) {
                setIndeterminate(false);
                setSelected(true);
            } else if (Objects.equals(v, offValue)) {
                setIndeterminate(false);
                setSelected(false);
            } else {
                setSelected(false);
                setIndeterminate(true);
            }
        } finally {
            showing = false;
        }
    }

    /** Checks again what the field shows: after something a check reads changed in a way the field cannot see. */
    public void refresh() {
        boolean isPending = isPending();
        T v = isPending && hasPendingValue ? pendingValue : getValue();
        List<Message> found = new ArrayList<>();
        if (v != null && !Objects.equals(v, onValue) && !Objects.equals(v, offValue)) {
            found.add(Message.error(Words.get("field.neitherValue", v)));
        }
        support.check(v, found);
        support.show(found, false, isPending, false);
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadCheckBox.class.getResource("lad-check-box.css").toExternalForm();
    }

    // ---- properties

    /** The value when checked. */
    public T getOnValue() {
        return onValue;
    }

    /** The value when not checked. */
    public T getOffValue() {
        return offValue;
    }

    @Override
    public ObjectProperty<T> valueProperty() {
        return value;
    }

    /** Always false: a check box shows its value, or what was committed while pending. */
    @Override
    public ReadOnlyBooleanProperty editedProperty() {
        return support.edited.getReadOnlyProperty();
    }

    public boolean isEdited() {
        return support.edited.get();
    }

    @Override
    public ReadOnlyBooleanProperty validProperty() {
        return support.valid.getReadOnlyProperty();
    }

    public boolean isValid() {
        return support.valid.get();
    }

    @Override
    public ObservableList<Message> getMessages() {
        return support.messagesView;
    }

    @Override
    public ObservableMap<String, Validator<? super T>> getValidators() {
        return support.validators;
    }

    /** Adds or replaces the check named {@code name}; returns this check box. */
    public LadCheckBox<T> validate(String name, Validator<? super T> validator) {
        support.validators.put(name, validator);
        return this;
    }

    @Override
    public ObjectProperty<CommitHandler<T>> commitHandlerProperty() {
        return commitHandler;
    }

    @Override
    public BooleanProperty pendingProperty() {
        return pending;
    }

    public ObjectProperty<MessageDisplay> messageDisplayProperty() {
        return support.messageDisplay;
    }

    public MessageDisplay getMessageDisplay() {
        return support.messageDisplay.get();
    }

    public void setMessageDisplay(MessageDisplay value) {
        support.messageDisplay.set(value);
    }

    @Override
    public StringProperty labelProperty() {
        return support.label;
    }

    public String getLabel() {
        return support.label.get();
    }

    public void setLabel(String value) {
        support.label.set(value);
    }

    @Override
    public StringProperty helpProperty() {
        return support.help;
    }

    public String getHelp() {
        return support.help.get();
    }

    public void setHelp(String value) {
        support.help.set(value);
    }
}
