package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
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
import javafx.css.PseudoClass;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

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
 * <p>A {@linkplain #addMenu(String, List) menu segment} stands for several items behind a menu, after the plain segments:
 * it is chosen when the value is one of its items, and then shows that item's word, otherwise its own word; a click, the
 * space bar or Down opens its menu, whose rows are at least as wide as it. It is as wide as its widest word, so a choice
 * never resizes it. A {@linkplain #segmentGraphicProperty() segment graphic} puts a picture on each plain segment; with
 * {@linkplain #columnsProperty() columns} above zero the segments are tiles, the picture above the word, in that many
 * columns that share the width (the arrow keys follow the grid). A region with style class {@code tile-mark} in a graphic
 * is drawn in the accent when its segment is chosen.
 *
 * <p>Style class {@code lad-segmented-control}; menu segments {@code menu-segment}, their menu {@code lad-segment-menu};
 * pseudo-classes {@code :invalid}, {@code :warning}, {@code :pending}, {@code :tiles}; looked-up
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

    private final ObservableList<SegmentMenu<T>> menus = FXCollections.observableArrayList();
    private final ObjectProperty<Function<T, Node>> segmentGraphic = new SimpleObjectProperty<>(this, "segmentGraphic");
    private final IntegerProperty columns = new SimpleIntegerProperty(this, "columns");

    private static final PseudoClass TILES = PseudoClass.getPseudoClass("tiles");
    private final HBox row = new HBox();
    private final GridPane grid = new GridPane();
    private final ObjectProperty<Pane> container = new SimpleObjectProperty<>(row);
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
        grid.getStyleClass().add("segments");
        menus.addListener((ListChangeListener<SegmentMenu<T>>) c -> {
            while (c.next()) {
                c.getRemoved().forEach(m -> m.getItems().removeListener(itemsChanged));
                c.getAddedSubList().forEach(m -> m.getItems().addListener(itemsChanged));
            }
            rebuild();
        });
        segmentGraphic.addListener(o -> rebuild());
        columns.addListener((o, was, now) -> {
            pseudoClassStateChanged(TILES, now.intValue() > 0);
            container.set(now.intValue() > 0 ? grid : row);
            rebuild();
        });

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
            showChosen();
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
        int across = Math.max(1, getColumns());
        if (e.getCode() == KeyCode.DOWN && segments.get(at).menu != null && getColumns() <= 0) {
            e.consume();
            segments.get(at).openMenu();
            return;
        }
        int to;
        switch (e.getCode()) {
            case LEFT:
                to = rtl ? at + 1 : at - 1;
                break;
            case RIGHT:
                to = rtl ? at - 1 : at + 1;
                break;
            case UP:
                to = at - across;
                break;
            case DOWN:
                to = at + across;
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
        for (T item : list) {
            segments.add(new Segment(item, null));
        }
        for (SegmentMenu<T> m : menus) {
            segments.add(new Segment(null, m));
        }
        int n = segments.size();
        int across = getColumns();
        for (int i = 0; i < n; i++) {
            if (n > 1 && across <= 0) {
                segments.get(i).getStyleClass().add(i == 0 ? "left-pill" : i == n - 1 ? "right-pill" : "center-pill");
            }
        }
        row.getChildren().clear();
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        if (across > 0) {
            for (int c = 0; c < across; c++) {
                ColumnConstraints cc = new ColumnConstraints();
                cc.setPercentWidth(100.0 / across);
                cc.setFillWidth(true);
                grid.getColumnConstraints().add(cc);
            }
            for (int i = 0; i < n; i++) {
                grid.add(segments.get(i), i % across, i / across);
            }
        } else {
            row.getChildren().setAll(segments);
        }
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
            boolean chosen = !found && s.shows(shown);
            found |= chosen;
            s.setSelected(chosen);
            s.label(shown);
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
        if (v != null && !isChoice(v)) {
            found.add(Message.error(Words.get("field.notAChoice", text(v))));
        }
        support.check(v, found);
        support.show(found, false, isPending, false);
    }

    /** Whether [v] is one of the items, of the row or of a menu. */
    private boolean isChoice(T v) {
        if (getItems() != null && getItems().contains(v)) {
            return true;
        }
        for (SegmentMenu<T> m : menus) {
            if (m.getItems().contains(v)) {
                return true;
            }
        }
        return false;
    }

    /** The menu of a menu segment showing now, or null: for tests. */
    ContextMenu shownMenu() {
        for (Segment seg : segments) {
            if (seg.openMenuNow() != null) {
                return seg.openMenuNow();
            }
        }
        return null;
    }

    /** The segments, in the order of the items, then the menus: for tests and for an app's look-up, not to change. */
    List<ToggleButton> segments() {
        return Collections.<ToggleButton>unmodifiableList(segments);
    }

    /** One item's segment, or a menu's: a toggle button whose click is the row's to take. */
    private final class Segment extends ToggleButton {
        final T item;
        final SegmentMenu<T> menu;
        private ContextMenu open;

        Segment(T item, SegmentMenu<T> menu) {
            this.item = item;
            this.menu = menu;
            getStyleClass().add("segment");
            setMnemonicParsing(false);
            setMaxHeight(Double.MAX_VALUE);
            setMaxWidth(Double.MAX_VALUE);
            if (menu != null) {
                getStyleClass().add("menu-segment");
                Region arrow = new Region();
                arrow.getStyleClass().add("menu-arrow");
                setGraphic(arrow);
                setContentDisplay(ContentDisplay.RIGHT);
                accessibleTextProperty().bind(Bindings.createStringBinding(
                        () -> Words.get("segmented.menu", getText()), textProperty()));
            } else if (getSegmentGraphic() != null) {
                setGraphic(getSegmentGraphic().apply(item));
            }
        }

        boolean shows(T v) {
            if (v == null) {
                return false;
            }
            return menu == null ? Objects.equals(item, v) : menu.getItems().contains(v);
        }

        void label(T shown) {
            setText(menu == null ? text(item) : shows(shown) ? text(shown) : menu.getWord());
        }

        /** A click, or the space bar: the row decides, and shows what it decided; a menu segment opens its menu. */
        @Override
        public void fire() {
            if (menu == null) {
                choose(item);
            } else {
                openMenu();
            }
            showChosen();
        }

        void openMenu() {
            if (isPending() || isDisabled() || open != null && open.isShowing()) {
                return;
            }
            T shown = hasPendingValue ? pendingValue : getValue();
            ContextMenu popup = new ContextMenu();
            popup.getStyleClass().add("lad-segment-menu");
            ToggleGroup group = new ToggleGroup();
            for (T it : menu.getItems()) {
                RadioMenuItem row = new RadioMenuItem(text(it));
                row.setMnemonicParsing(false);
                row.setToggleGroup(group);
                row.setSelected(Objects.equals(it, shown));
                row.setOnAction(e -> {
                    choose(it);
                    showChosen();
                });
                popup.getItems().add(row);
            }
            popup.setMinWidth(getWidth());
            popup.setOnShown(e -> {
                if (popup.getSkin() != null && popup.getSkin().getNode() instanceof Region) {
                    ((Region) popup.getSkin().getNode()).setMinWidth(getWidth());
                }
            });
            open = popup;
            popup.show(this, Side.BOTTOM, 0, 0);
        }

        /** The menu showing now, or null: for tests. */
        ContextMenu openMenuNow() {
            return open != null && open.isShowing() ? open : null;
        }

        /** A menu segment is as wide as its widest word, so a choice does not resize it. */
        @Override
        protected double computePrefWidth(double height) {
            double pref = super.computePrefWidth(height);
            if (menu == null) {
                return pref;
            }
            double now = measure(getText());
            double widest = measure(menu.getWord());
            for (T it : menu.getItems()) {
                widest = Math.max(widest, measure(text(it)));
            }
            return Math.ceil(pref - now + widest);
        }

        private double measure(String s) {
            Text t = new Text(s == null ? "" : s);
            t.setFont(getFont());
            return t.getLayoutBounds().getWidth();
        }
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new RowSkin(this);
    }

    /** The row of segments, as wide as they are. */
    private static final class RowSkin extends SkinBase<LadSegmentedControl<?>> {
        private Pane row;

        RowSkin(LadSegmentedControl<?> control) {
            super(control);
            this.row = control.container.get();
            getChildren().add(row);
            control.container.addListener((o, was, now) -> {
                row = now;
                getChildren().setAll(now);
            });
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
            return getSkinnable().getColumns() > 0 ? Double.MAX_VALUE : getSkinnable().prefWidth(height);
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

    /** The menu segments, after the plain ones: each stands for several items behind a menu. */
    public ObservableList<SegmentMenu<T>> getMenus() {
        return menus;
    }

    /** Adds a menu segment showing [word] until one of [items] is chosen; returns it. */
    public SegmentMenu<T> addMenu(String word, List<T> items) {
        SegmentMenu<T> m = new SegmentMenu<>(word, items);
        menus.add(m);
        return m;
    }

    /** A picture for each plain segment, from its item; none by default. */
    public ObjectProperty<Function<T, Node>> segmentGraphicProperty() {
        return segmentGraphic;
    }

    public Function<T, Node> getSegmentGraphic() {
        return segmentGraphic.get();
    }

    public void setSegmentGraphic(Function<T, Node> value) {
        segmentGraphic.set(value);
    }

    /** Zero for a row (the default); above zero, tiles in that many columns that share the width. */
    public IntegerProperty columnsProperty() {
        return columns;
    }

    public int getColumns() {
        return columns.get();
    }

    public void setColumns(int value) {
        columns.set(value);
    }

    /** A segment that stands for several items: its word, shown until one of them is chosen, and the items. */
    public static final class SegmentMenu<T> {
        private final String word;
        private final ObservableList<T> items;

        public SegmentMenu(String word, List<T> items) {
            this.word = word;
            this.items = FXCollections.observableArrayList(items);
        }

        public String getWord() {
            return word;
        }

        /** The items behind the menu; a change shows at once. */
        public ObservableList<T> getItems() {
            return items;
        }
    }
}
