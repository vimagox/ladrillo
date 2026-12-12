package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.geometry.NodeOrientation;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * One of a few words, side by side: a row of segments, one per item, of which the value's is chosen. For a choice short
 * enough to show whole (a mode, a unit, a range), where a {@link LadComboBox} would hide it behind a click.
 *
 * <p>A click on a segment (or the space bar on it) is a commit: the value becomes its item at once, then {@code onAction}
 * runs. One segment is always chosen: a click on the chosen one does nothing. The arrow keys move between the segments
 * (Home and End to the first and the last) without choosing; the row is one stop for Tab, on the chosen segment.
 *
 * <p>The value stays when the items change. A value that is not among the items has no segment: it is kept and marked
 * invalid ("Not one of the choices") until it is among the items again or a segment is chosen. {@code null} is no value
 * yet: no segment is chosen, and only a {@linkplain Validators#required() required} check minds it.
 *
 * <p>With a {@linkplain #commitHandlerProperty() commit handler} (a submission attaches one: {@code Submission.attach(field)})
 * a click is committed to the handler and the value stays the handler's: the row shows the clicked segment chosen,
 * {@code :pending}, and takes no click and no key but Tab until the handler has its answer, when it shows the value again.
 *
 * <p>The app's own tooltip, accessible text and accessible help are kept, as in every Ladrillo field: messages show in the
 * tooltip and the accessible help while there are any. Each segment is a {@link ToggleButton} (style class {@code segment},
 * with Modena's {@code left-pill}, {@code center-pill} and {@code right-pill}), so a screen reader reads its text and whether it
 * is chosen.
 *
 * <p>Style class {@code lad-segmented-control}; pseudo-classes {@code :invalid}, {@code :warning}, {@code :pending}; looked-up
 * colours {@code -lad-invalid}, {@code -lad-invalid-tint}, {@code -lad-warning}, {@code -lad-pending}.
 *
 * @param <T> the items' type, the app's
 */
public class LadSegmentedControl<T> extends Control implements LadField<T> {

    private final ObjectProperty<T> value = new SimpleObjectProperty<>(this, "value");
    private final ObjectProperty<ObservableList<T>> items = new SimpleObjectProperty<>(this, "items");
    private final ObjectProperty<StringConverter<T>> converter = new SimpleObjectProperty<>(this, "converter", byToString());
    private final ObjectProperty<EventHandler<ActionEvent>> onAction = new SimpleObjectProperty<EventHandler<ActionEvent>>(this, "onAction") {
        @Override
        protected void invalidated() {
            setEventHandler(ActionEvent.ACTION, get());
        }
    };
    private final ObjectProperty<CommitHandler<T>> commitHandler = new SimpleObjectProperty<>(this, "commitHandler");
    private final BooleanProperty pending = new SimpleBooleanProperty(this, "pending");
    private final FieldSupport<T> support = new FieldSupport<>(this, this::pseudoClassStateChanged, this::refresh);

    private final HBox row = new HBox();
    private final List<Segment> segments = new ArrayList<>();
    private final ListChangeListener<T> itemsChanged = c -> rebuild();
    private ObservableList<T> watchedItems;

    private boolean hasPendingValue;      // while pending: what was clicked
    private T pendingValue;

    /** A row with no items yet. */
    public LadSegmentedControl() {
        this(FXCollections.<T>observableArrayList());
    }

    /** A row of [items], with no value yet. */
    public LadSegmentedControl(ObservableList<T> items) {
        getStyleClass().add("lad-segmented-control");
        setFocusTraversable(false);       // its segments are: the chosen one is the row's stop for Tab
        row.getStyleClass().add("segments");
        row.setFillHeight(true);

        this.items.addListener((o, was, now) -> {
            if (watchedItems != null) {
                watchedItems.removeListener(itemsChanged);
            }
            watchedItems = now;
            if (now != null) {
                now.addListener(itemsChanged);
            }
            rebuild();
        });
        this.items.set(items);
        converter.addListener(o -> {
            for (Segment s : segments) {
                s.setText(text(s.item));
            }
            refresh();
        });
        value.addListener((o, was, now) -> {
            showChosen();
            refresh();
        });
        pending.addListener((o, was, now) -> onPending(now));
        commitHandler.addListener(support.recheck);

        // while pending, nothing arms a segment: no pressed look, no click, no key but Tab
        addEventFilter(MouseEvent.MOUSE_PRESSED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_RELEASED, this::consumeWhilePending);
        addEventFilter(MouseEvent.MOUSE_CLICKED, this::consumeWhilePending);
        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (!keepKey(e)) {
                onKey(e);
            }
        });
        addEventFilter(KeyEvent.KEY_RELEASED, e -> keepKey(e));
        addEventFilter(KeyEvent.KEY_TYPED, e -> keepKey(e));
        refresh();
    }

    /** A row of [items] whose value is [value]; each segment shows its item's {@code toString()}. */
    @SafeVarargs
    public static <T> LadSegmentedControl<T> of(T value, T... items) {
        ObservableList<T> list = FXCollections.observableArrayList();
        for (T item : items) {
            list.add(item);
        }
        LadSegmentedControl<T> control = new LadSegmentedControl<>(list);
        control.setValue(value);
        return control;
    }

    /** A row of [items] whose value is [value]; each segment shows its item as [converter] writes it. */
    public static <T> LadSegmentedControl<T> of(T value, StringConverter<T> converter, List<T> items) {
        LadSegmentedControl<T> control = new LadSegmentedControl<>(FXCollections.observableArrayList(items));
        control.setConverter(converter);
        control.setValue(value);
        return control;
    }

    // ---- the click

    /** What a click on the segment of [item] does: commits it, unless it is already the value, or the row waits or is disabled. */
    private void choose(T item) {
        if (isPending() || isDisabled()) {
            return;
        }
        if (Objects.equals(item, getValue())) {
            showChosen();                     // one is always chosen: a click on it changes nothing
            return;
        }
        CommitHandler<T> handler = getCommitHandler();
        if (handler == null) {
            value.set(item);
        } else {
            hasPendingValue = true;
            pendingValue = item;
            showChosen();
            handler.commit(item);
            if (!isPending()) {               // answered at once, or not taken
                hasPendingValue = false;
                pendingValue = null;
                showChosen();
            }
            refresh();
        }
        fireEvent(new ActionEvent());
    }

    /** Nothing to take: a click is already a commit. Returns false. */
    @Override
    public boolean commit() {
        return false;
    }

    /** Nothing to drop: the row always shows its value. */
    @Override
    public void revert() {
    }

    private void onPending(boolean now) {
        if (!now) {                           // the wait is over: show the value as it is now
            hasPendingValue = false;
            pendingValue = null;
        }
        showChosen();
        refresh();
    }

    /** True, and consumed, when [e] is a key the row takes no notice of while pending (all but Tab). */
    private boolean keepKey(KeyEvent e) {
        if (isPending() && e.getCode() != KeyCode.TAB && !"\t".equals(e.getCharacter())) {
            e.consume();
            return true;
        }
        return false;
    }

    private void consumeWhilePending(Event e) {
        if (isPending()) {
            e.consume();
        }
    }

    /** The arrow keys move between the segments, Home and End to the first and the last; none of them chooses. */
    private void onKey(KeyEvent e) {
        int at = focusedSegment();
        if (at < 0 || segments.isEmpty()) {
            return;
        }
        boolean rtl = getEffectiveNodeOrientation() == NodeOrientation.RIGHT_TO_LEFT;
        int to;
        switch (e.getCode()) {
            case LEFT:
                to = rtl ? at + 1 : at - 1;
                break;
            case RIGHT:
                to = rtl ? at - 1 : at + 1;
                break;
            case UP:
                to = at - 1;
                break;
            case DOWN:
                to = at + 1;
                break;
            case HOME:
                to = 0;
                break;
            case END:
                to = segments.size() - 1;
                break;
            default:
                return;
        }
        e.consume();
        if (to >= 0 && to < segments.size()) {
            segments.get(to).requestFocus();
        }
    }

    private int focusedSegment() {
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i).isFocused()) {
                return i;
            }
        }
        return -1;
    }

    /** Focus goes to the row's stop: the chosen segment, or the first. */
    @Override
    public void requestFocus() {
        Segment stop = stop();
        if (stop != null) {
            stop.requestFocus();
        } else {
            super.requestFocus();
        }
    }

    // ---- what it shows

    private void rebuild() {
        boolean hadFocus = focusedSegment() >= 0;
        segments.clear();
        List<T> list = getItems() == null ? Collections.<T>emptyList() : getItems();
        for (int i = 0; i < list.size(); i++) {
            Segment s = new Segment(list.get(i));
            if (list.size() > 1) {
                s.getStyleClass().add(i == 0 ? "left-pill" : i == list.size() - 1 ? "right-pill" : "center-pill");
            }
            segments.add(s);
        }
        row.getChildren().setAll(segments);
        showChosen();
        if (hadFocus) {
            requestFocus();
        }
        refresh();
    }

    /** Chooses the segment of what the row shows (the value, or what was clicked while pending), and makes it the stop for Tab. */
    private void showChosen() {
        T shown = hasPendingValue ? pendingValue : getValue();
        boolean found = false;
        for (Segment s : segments) {
            boolean chosen = !found && shown != null && Objects.equals(s.item, shown);
            found |= chosen;
            s.setSelected(chosen);
        }
        Segment stop = stop();
        for (Segment s : segments) {
            s.setFocusTraversable(s == stop);
        }
    }

    private Segment stop() {
        for (Segment s : segments) {
            if (s.isSelected()) {
                return s;
            }
        }
        return segments.isEmpty() ? null : segments.get(0);
    }

    private String text(T item) {
        StringConverter<T> c = getConverter();
        return c == null ? String.valueOf(item) : c.toString(item);
    }

    /** Checks again what the row shows: after something a check reads changed in a way the row cannot see. */
    public void refresh() {
        boolean isPending = isPending();
        T v = isPending && hasPendingValue ? pendingValue : getValue();
        List<Message> found = new ArrayList<>();
        if (v != null && (getItems() == null || !getItems().contains(v))) {
            found.add(Message.error(Words.get("field.notAChoice", text(v))));
        }
        support.check(v, found);
        support.show(found, false, isPending, false);
    }

    /** The segments, in the order of the items: for tests and for an app's look-up, not to change. */
    List<ToggleButton> segments() {
        return Collections.<ToggleButton>unmodifiableList(segments);
    }

    /** One item's segment: a toggle button whose click is the row's to take. */
    private final class Segment extends ToggleButton {
        final T item;

        Segment(T item) {
            super(text(item));
            this.item = item;
            getStyleClass().add("segment");
            setMnemonicParsing(false);
            setMaxHeight(Double.MAX_VALUE);
        }

        /** A click, or the space bar: the row decides, and shows what it decided. */
        @Override
        public void fire() {
            choose(item);
            showChosen();
        }
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new RowSkin(this);
    }

    /** The row of segments, as wide as they are. */
    private static final class RowSkin extends SkinBase<LadSegmentedControl<?>> {
        private final HBox row;

        RowSkin(LadSegmentedControl<?> control) {
            super(control);
            this.row = control.row;
            getChildren().add(row);
        }

        @Override
        protected double computeMinWidth(double height, double top, double right, double bottom, double left) {
            return left + row.minWidth(height) + right;
        }

        @Override
        protected double computePrefWidth(double height, double top, double right, double bottom, double left) {
            return left + row.prefWidth(height) + right;
        }

        @Override
        protected double computeMaxWidth(double height, double top, double right, double bottom, double left) {
            return getSkinnable().prefWidth(height);
        }

        @Override
        protected double computeMinHeight(double width, double top, double right, double bottom, double left) {
            return top + row.minHeight(width) + bottom;
        }

        @Override
        protected double computePrefHeight(double width, double top, double right, double bottom, double left) {
            return top + row.prefHeight(width) + bottom;
        }

        @Override
        protected double computeMaxHeight(double width, double top, double right, double bottom, double left) {
            return getSkinnable().prefHeight(width);
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSegmentedControl.class.getResource("lad-segmented-control.css").toExternalForm();
    }

    private static <T> StringConverter<T> byToString() {
        return new StringConverter<T>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : item.toString();
            }

            @Override
            public T fromString(String text) {
                throw new UnsupportedOperationException("A segment's text is only shown");
            }
        };
    }

    // ---- properties

    @Override
    public ObjectProperty<T> valueProperty() {
        return value;
    }

    /** The items, one segment each, in order. */
    public ObjectProperty<ObservableList<T>> itemsProperty() {
        return items;
    }

    public ObservableList<T> getItems() {
        return items.get();
    }

    public void setItems(ObservableList<T> value) {
        items.set(value);
    }

    /** How each item is written on its segment, and in a message. By default its {@code toString()}. */
    public ObjectProperty<StringConverter<T>> converterProperty() {
        return converter;
    }

    public StringConverter<T> getConverter() {
        return converter.get();
    }

    public void setConverter(StringConverter<T> value) {
        converter.set(value);
    }

    /** Runs after each click that commits, as a {@code ComboBox}'s does after a pick. */
    public ObjectProperty<EventHandler<ActionEvent>> onActionProperty() {
        return onAction;
    }

    public EventHandler<ActionEvent> getOnAction() {
        return onAction.get();
    }

    public void setOnAction(EventHandler<ActionEvent> value) {
        onAction.set(value);
    }

    /** Always false: the row shows its value, or what was clicked while pending. */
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

    /** Adds or replaces the check named {@code name}; returns this row. */
    public LadSegmentedControl<T> validate(String name, Validator<? super T> validator) {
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
