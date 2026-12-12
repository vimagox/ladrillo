package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.SingleSelectionModel;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A choice of one item: a {@link ComboBox} whose value is one of its items, with checks and their messages, and a value that
 * never changes behind the app's back.
 *
 * <p>Used on its own it acts as a {@code ComboBox} does: a pick (in the list, or with the arrow keys) is the value at once,
 * and {@code items}, the {@code converter}, the {@code cellFactory} and {@code promptText} work as they do there. What it
 * changes: <b>the value stays when the items change</b>. A {@code ComboBox} picks another item, or none, when its value's item is
 * removed or the list is replaced; a {@code LadComboBox} keeps the value, shows it, and marks it invalid ("Not one of the
 * choices") until it is among the items again or something else is picked. {@code null} is no value yet: the prompt text
 * shows, and only a {@linkplain Validators#required() required} check minds it.
 *
 * <p>With a {@linkplain #commitHandlerProperty() commit handler} (a submission attaches one: {@code Submission.attach(field)})
 * a pick is committed to the handler and the value stays the handler's: the combo box shows the pick, {@code :pending}, and
 * opens no list and takes no key but Tab until the handler has its answer, when it shows the value again.
 *
 * <p>Not editable: an editable combo box's typed text is a {@link LadTextField}'s job. The pick is shown by the combo box's
 * own button cell; an app that sets its own {@code buttonCell} shows the value, also while pending. The selection model is the
 * field's: an app does not replace it.
 *
 * <p>Style class {@code lad-combo-box} (and {@code combo-box}); pseudo-classes {@code :invalid}, {@code :warning},
 * {@code :pending}; looked-up colours {@code -lad-invalid}, {@code -lad-invalid-tint}, {@code -lad-warning},
 * {@code -lad-pending}.
 *
 * @param <T> the items' type, the app's
 */
public class LadComboBox<T> extends ComboBox<T> implements LadField<T> {

    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final FieldSupport<T> support = new FieldSupport<>(this, this::pseudoClassStateChanged, this::refresh);
    private final Selection selection = new Selection();
    private final Shown shown = new Shown();

    private boolean hasPendingValue;      // while pending: what was picked, which may be null
    private T pendingValue;
    private boolean syncing;              // the field moves the selection to the value itself
    private int itemsChanging;            // inside a change of the items, or of the list: no call on the selection is a pick

    // The selection model the ComboBox made, which this field's replaces. On some JavaFX versions (OpenJFX 17 and 21) it
    // still follows the list after it is replaced: it selects the value in each new list, and then, when that item is
    // removed or replaced, sets the value itself. Kept with nothing selected after each new list, it does nothing.
    private SingleSelectionModel<T> replaced; // set once, in the constructor

    // A change of the items reaches the popup's list, whose selection moves and is passed on to the combo box's: the same way
    // a pick comes. These bracket every such change. JavaFX tells every invalidation listener before any change listener, in
    // the order they were added: the opening ones are invalidation listeners, added before the skin's; the closing ones are
    // change listeners, put after every other again whenever the skin or the list changes. So every call between them is
    // known to come from the change.
    private final InvalidationListener openItems = o -> itemsChanging++;
    private final ListChangeListener<T> closeItems = c -> closeChange();
    private ObservableList<T> watchedItems;
    private final InvalidationListener openList = o -> {
        itemsChanging++;
        if (watchedItems != null) {
            watchedItems.removeListener(openItems);
            watchedItems.removeListener(closeItems);
        }
        watchedItems = getItems();
        if (watchedItems != null) {
            watchedItems.addListener(openItems);
            watchedItems.addListener(closeItems);
        }
    };
    private final ChangeListener<ObservableList<T>> closeList = (o, was, now) -> {
        replaced.clearSelection();
        closeChange();
    };

    /** A combo box with no items yet. */
    public LadComboBox() {
        this(FXCollections.observableArrayList());
    }

    /** A combo box choosing among {@code items}, with no value yet. */
    public LadComboBox(ObservableList<T> items) {
        super(items);
        getStyleClass().add("lad-combo-box");
        replaced = getSelectionModel();
        setSelectionModel(selection);
        replaced.clearSelection();
        setButtonCell(shown);

        itemsProperty().addListener(openList);
        watchedItems = getItems();
        if (watchedItems != null) {
            watchedItems.addListener(openItems);
        }
        placeClosingLast();
        skinProperty().addListener(o -> placeClosingLast());

        valueProperty().addListener((o, was, now) -> onValue());
        pending.addListener((o, was, now) -> onPending(now));
        commitHandler.addListener(support.recheck);
        converterProperty().addListener((o, was, now) -> {
            shown.show();
            refresh();
        });
        promptTextProperty().addListener(o -> shown.show());

        // while pending, the list does not open and no key picks; Tab still moves the focus
        addEventFilter(MouseEvent.MOUSE_PRESSED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_RELEASED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_CLICKED, this::consumeWhilePending);
        EventHandler<KeyEvent> keys = e -> {
            if (e.getCode() != KeyCode.TAB) {
                consumeWhilePending(e);
            }
        };
        addEventFilter(KeyEvent.KEY_PRESSED, keys);
        addEventFilter(KeyEvent.KEY_RELEASED, keys);
        addEventFilter(KeyEvent.KEY_TYPED, keys);
        refresh();
    }

    /** A combo box choosing among {@code items}, starting at {@code value}. */
    @SafeVarargs
    public static <T> LadComboBox<T> of(T value, T... items) {
        ObservableList<T> list = FXCollections.observableArrayList();
        for (T item : items) {
            list.add(item);
        }
        LadComboBox<T> box = new LadComboBox<>(list);
        box.setValue(value);
        return box;
    }

    /** A combo box choosing among {@code items}, shown with {@code converter}, starting at {@code value}. */
    public static <T> LadComboBox<T> of(T value, StringConverter<T> converter, List<T> items) {
        LadComboBox<T> box = new LadComboBox<>(FXCollections.observableArrayList(items));
        box.setConverter(converter);
        box.setValue(value);
        return box;
    }

    // ---- the pick

    /** Nothing to take: a pick is already a commit. Returns false. */
    @Override
    public boolean commit() {
        return false;
    }

    /** Nothing to drop: the combo box always shows its value. */
    @Override
    public void revert() {
    }

    /** Whether a call on the selection may go on: the selection following the value, or a pick taken as the value. */
    private boolean passes(T item) {
        if (Objects.equals(item, getValue())) {
            return true;
        }
        if (syncing || itemsChanging > 0 || isPending()) {
            return false;                     // the field moves the selection, the items changed, or it waits: the value stays
        }
        if (getCommitHandler() == null) {
            return true;                      // a pick is the value, as in a ComboBox
        }
        take(item);
        return false;
    }

    private void take(T v) {
        hasPendingValue = true;
        pendingValue = v;
        shown.show();
        getCommitHandler().commit(v);
        if (!isPending()) {                   // answered at once, or not taken
            endWait();
        }
        refresh();
    }

    private void closeChange() {
        itemsChanging = Math.max(0, itemsChanging - 1);
        if (itemsChanging == 0) {
            placeClosingLast();
            followValue();
            refresh();
        }
    }

    /** Puts the closing listeners after every other, the skin's included. */
    private void placeClosingLast() {
        itemsProperty().removeListener(closeList);
        itemsProperty().addListener(closeList);
        if (getItems() != null) {
            getItems().removeListener(closeItems);
            getItems().addListener(closeItems);
        }
    }

    private void onValue() {
        followValue();
        shown.show();
        refresh();
    }

    private void onPending(boolean now) {
        if (now) {
            hide();
            shown.show();
        } else {
            endWait();
        }
        refresh();
    }

    private void endWait() {
        hasPendingValue = false;
        pendingValue = null;
        followValue();
        shown.show();
    }

    /** Moves the selection to the value: its item, or none when it is not among the items. */
    private void followValue() {
        syncing = true;
        try {
            selection.follow(getValue());
        } finally {
            syncing = false;
        }
    }

    private void consumeWhilePending(Event e) {
        if (isPending()) {
            e.consume();
        }
    }

    /** Checks again what the field shows: after something a check reads changed in a way the field cannot see. */
    public void refresh() {
        boolean isPending = isPending();
        T v = hasPendingValue ? pendingValue : getValue();
        List<Message> found = new ArrayList<>();
        if (v != null && (getItems() == null || !getItems().contains(v))) {
            found.add(Message.error(Words.get("field.notAChoice", text(v))));
        }
        support.check(v, found);
        support.show(found, false, isPending, false);
    }

    private String text(T v) {
        StringConverter<T> c = getConverter();
        String s = c == null ? String.valueOf(v) : c.toString(v);
        return s == null ? "" : s;
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadComboBox.class.getResource("lad-combo-box.css").toExternalForm();
    }

    /** The field's selection: every call is checked by {@link #passes} before it can change the value. */
    private final class Selection extends SingleSelectionModel<T> {

        @Override
        protected T getModelItem(int index) {
            ObservableList<T> items = getItems();
            return items == null || index < 0 || index >= items.size() ? null : items.get(index);
        }

        @Override
        protected int getItemCount() {
            return getItems() == null ? 0 : getItems().size();
        }

        @Override
        public void select(int index) {
            if (passes(getModelItem(index))) {
                super.select(index);
            }
        }

        @Override
        public void select(T item) {
            if (passes(item)) {
                super.select(item);
            }
        }

        @Override
        public void clearSelection() {
            if (passes(null)) {
                super.clearSelection();
            }
        }

        void follow(T value) {
            int index = getItems() == null || value == null ? -1 : getItems().indexOf(value);
            setSelectedIndex(index);
            setSelectedItem(value);
        }
    }

    /** The button cell: the value, or while pending what was picked; the prompt text when there is none. */
    private final class Shown extends ListCell<T> {

        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty);
            show();
        }

        void show() {
            T v = hasPendingValue ? pendingValue : getValue();
            setGraphic(null);
            setText(v == null ? getPromptText() : text(v));
        }
    }

    // ---- properties

    /** Always false: a combo box shows its value, or what was picked while pending. */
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

    /** Adds or replaces the check named {@code name}; returns this combo box. */
    public LadComboBox<T> validate(String name, Validator<? super T> validator) {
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
