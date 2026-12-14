package co.vimagox.ladrillo.field;

import co.vimagox.ladrillo.Words;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * A value stepped or typed: a {@link LadTextField} with arrows, whose arrows and keys move the value along its
 * {@linkplain Steps steps}. For a value from an ordered set, where small moves are steps and a value far away is typed: a
 * size, a percentage, a quantity, one of a list.
 *
 * <p><b>Typing</b> is the text field's: the same converter, commit policy (Enter or leaving the field, by default, on every
 * JavaFX version), checks, messages, Escape to revert. <b>A step is a commit</b>: Up and Down (and the arrows) take one step,
 * Page Up and Page Down ten; a step from typed text that is not yet taken takes the text first. A step a check says error
 * about is not taken: it is shown as the person's edit, with its message. The steps stop at their ends unless
 * {@linkplain #wrapAroundProperty() they wrap}.
 *
 * <p><b>A value between steps</b> follows {@link #fitProperty() fit}: kept ({@link LadSpinner.Fit#ANY}, the default, as a
 * {@code Spinner} does), rounded to the nearest step when typed ({@link LadSpinner.Fit#NEAREST}), or refused ({@link LadSpinner.Fit#EXACT}). A value
 * outside the steps' range is invalid whatever the fit, never pulled in, and a value set by code is never rounded. When the
 * steps change, the value stays; {@code spinner.commitValue(spinner.getSteps().nearest(spinner.getValue()))} moves it to
 * the new steps, when the app wants that.
 *
 * <p>The built-in checks are in {@link #getValidators()} as {@code "range"} and {@code "step"}; replace one (for another
 * message: {@link #rangeCheck}, {@link #stepCheck}) or remove it as any other check.
 *
 * <p>With a {@linkplain #commitHandlerProperty() commit handler} (a submission attaches one: {@code Submission.attach(field)})
 * a step goes to the handler and the spinner is pending: it takes no step and no input until the answer, so a fast run of
 * steps sends one value at a time, each from the answered one. Holding an arrow repeats steps only without a handler.
 *
 * <p>Style classes {@code lad-spinner} and Modena's {@code spinner}: an editor ({@code text-field}) and two arrow buttons
 * ({@code increment-arrow-button}, {@code decrement-arrow-button}) on the right, {@linkplain #arrowsProperty() stacked or
 * side by side} as Modena draws them (side by side adds Modena's {@code arrows-on-right-horizontal} style class). Pseudo-classes {@code :edited},
 * {@code :invalid}, {@code :warning}, {@code :pending}, {@code :read-only}; looked-up colours {@code -lad-edited},
 * {@code -lad-invalid}, {@code -lad-invalid-tint}, {@code -lad-warning}, {@code -lad-pending}. The editor takes the
 * focus, the label as its accessible text and the messages as its accessible help; the app's tooltip, accessible text and
 * accessible help set on the spinner go to the editor.
 *
 * @param <T> the value's type, the app's
 */
public class LadSpinner<T> extends Control implements LadField<T> {

    /** How the two arrows sit on the right of the editor. */
    public enum Arrows {
        /** One above the other, each half the field's height: Modena's spinner (the default). */
        STACKED,
        /** Next to each other, down then up, each as tall as the field: easier to hit. */
        SIDE_BY_SIDE
    }

    /** What happens to a value that is not one of the steps. */
    public enum Fit {
        /** It is kept as it is, as a {@code Spinner} keeps it (the default). */
        ANY,
        /** Typed, it becomes the nearest step, and the text is written as that step; for steps that can measure distance. */
        NEAREST,
        /** It is invalid ("Not a step"). */
        EXACT
    }

    private static final int PAGE = 10;

    private final ObjectProperty<Steps<T>> steps;
    private final ObjectProperty<StringConverter<T>> converter;
    private final ObjectProperty<Fit> fit = new SimpleObjectProperty<>(this, "fit", Fit.ANY);
    private final BooleanProperty wrapAround = new SimpleBooleanProperty(this, "wrapAround");
    private final ObjectProperty<Arrows> arrows = new SimpleObjectProperty<>(this, "arrows", Arrows.STACKED);
    private final LadTextField<T> editor;

    private final StackPane up = arrowButton("increment-arrow-button", "increment-arrow");
    private final StackPane down = arrowButton("decrement-arrow-button", "decrement-arrow");
    private final Timeline repeat = new Timeline();

    private final InvalidationListener stepsChanged = this::onStepsChanged;
    private List<Observable> watched = new ArrayList<>();

    /** A spinner over {@code steps}, whose values are written and read by {@code converter}, with no value yet. */
    public LadSpinner(Steps<T> steps, StringConverter<T> converter) {
        this(steps, converter, null);
    }

    public LadSpinner(Steps<T> steps, StringConverter<T> converter, T value) {
        this.steps = new SimpleObjectProperty<>(this, "steps", Objects.requireNonNull(steps));
        this.converter = new SimpleObjectProperty<>(this, "converter", Objects.requireNonNull(converter));
        editor = new LadTextField<T>(fitting(), value) {
            // the spinner's stylesheet, for the rules that reach into the editor (its cursor while pending)
            @Override
            public String getUserAgentStylesheet() {
                return LadSpinner.this.getUserAgentStylesheet();
            }
        };
        editor.getStyleClass().remove("lad-text-field");     // the spinner's states style it, from the spinner
        editor.setCommitPolicy(LadTextField.CommitPolicy.ENTER_OR_FOCUS_LOSS);
        getStyleClass().addAll("spinner", "lad-spinner");
        arrows.addListener((o, was, now) -> {
            getStyleClass().remove("arrows-on-right-horizontal");
            if (now == Arrows.SIDE_BY_SIDE) {
                getStyleClass().add("arrows-on-right-horizontal");
            }
            requestLayout();
        });
        setFocusTraversable(false);                          // the editor is: it is the spinner's stop for Tab

        editor.getValidators().put("range", rangeCheck((first, last) -> Words.get("spinner.range", first, last)));
        editor.getValidators().put("step", stepCheck((below, above) -> Words.get("spinner.step", below, above),
                null));

        this.steps.addListener((o, was, now) -> {
            Objects.requireNonNull(now, "steps");
            onStepsChanged(o);
        });
        this.converter.addListener((o, was, now) -> editor.setConverter(fitting()));
        fit.addListener(o -> editor.refresh());
        wrapAround.addListener(o -> showArrows());
        editor.valueProperty().addListener(o -> showArrows());
        editor.pendingProperty().addListener(o -> showArrows());
        editor.editableProperty().addListener(o -> showArrows());
        rewatch();

        // the editor's states are the spinner's, and its focus (so Modena draws the spinner focused, as its own)
        // from its properties, not its pseudo-class set: on some JavaFX 8 builds that set is a new view at every call,
        // held weakly, so a listener on it is lost to the garbage collector
        InvalidationListener mirror = o -> mirror();
        editor.editedProperty().addListener(mirror);
        editor.validProperty().addListener(mirror);
        editor.getMessages().addListener(mirror);
        editor.pendingProperty().addListener(mirror);
        editor.editableProperty().addListener(mirror);
        editor.focusedProperty().addListener((o, was, now) -> setFocused(now));
        tooltipProperty().addListener((o, was, now) -> editor.setTooltip(now));
        accessibleTextProperty().addListener((o, was, now) -> editor.setAccessibleText(now));
        accessibleHelpProperty().addListener((o, was, now) -> editor.setAccessibleHelp(now));

        addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        arrowPresses(up, 1);
        arrowPresses(down, -1);
        mirror();
        showArrows();
    }

    /** Whole numbers from {@code min} to {@code max}, one by one, starting at {@code min}. */
    public static LadSpinner<Integer> forInteger(int min, int max) {
        return new LadSpinner<>(Steps.integers(min, max, 1), Converters.integer(), min);
    }

    /**
     * Decimals from {@code min} to {@code max} in steps of {@code step}, shown with {@code pattern} and {@code unit}
     * ({@link Converters#decimal}), starting at {@code min}.
     */
    public static LadSpinner<Double> forDecimal(double min, double max, double step, String pattern, String unit) {
        LadSpinner<Double> s = new LadSpinner<>(Steps.decimals(min, max, step), Converters.decimal(pattern, ""), min);
        s.setUnit(unit);
        return s;
    }

    /**
     * The values of {@code steps}, each written as its {@code toString()}; typed text is the step written that way (case
     * and spaces aside). Starts at the first step.
     */
    public static <T> LadSpinner<T> of(Steps<T> steps) {
        LadSpinner<T> s = new LadSpinner<>(steps, byText(steps));
        s.setValue(steps.first());
        return s;
    }

    /** The values of {@code steps}, written and read by {@code converter}, starting at the first step. */
    public static <T> LadSpinner<T> of(Steps<T> steps, StringConverter<T> converter) {
        return new LadSpinner<>(steps, converter, steps.first());
    }

    // ---- steps

    /**
     * Takes {@code count} steps from the value (down when negative): what the arrows and the keys do. Text typed and not yet
     * taken is taken first. Returns whether the value moved (or, with a commit handler, whether the step was taken).
     */
    public boolean step(int count) {
        if (count == 0 || isPending() || isDisabled() || !editor.isEditable()) {
            return false;
        }
        if (editor.isEdited()) {
            editor.commit();
            if (editor.isEdited() || isPending()) {      // the text is not a value, or it went to a handler: no step yet
                return false;
            }
        }
        T next = next(getValue(), count);
        return next != null && editor.commitValue(next);
    }

    /** One step up. */
    public boolean increment() {
        return step(1);
    }

    /** One step down. */
    public boolean decrement() {
        return step(-1);
    }

    /** The value {@code count} steps from {@code from}, wrapping when the spinner wraps; null when there is none. */
    private T next(T from, int count) {
        Steps<T> s = getSteps();
        T next = s.step(from, count);
        if (next == null && isWrapAround() && from != null) {
            next = count > 0 ? s.first() : s.last();
            if (Objects.equals(next, from)) {
                next = null;
            }
        }
        return next;
    }

    /**
     * Commits {@code value} as if the person had typed it: to the value, or to the commit handler. Refused while pending
     * and when a check says error about it (it is then shown as the person's edit). Returns whether it was taken.
     */
    public boolean commitValue(T value) {
        return editor.commitValue(value);
    }

    private void onKey(KeyEvent e) {
        int count;
        switch (e.getCode()) {
            case UP:
                count = 1;
                break;
            case DOWN:
                count = -1;
                break;
            case PAGE_UP:
                count = PAGE;
                break;
            case PAGE_DOWN:
                count = -PAGE;
                break;
            default:
                return;
        }
        e.consume();
        step(count);
    }

    /** A press steps once; held, it steps again and again, only without a commit handler (each would wait its answer). */
    private void arrowPresses(StackPane button, int count) {
        button.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() != MouseButton.PRIMARY || button.isDisabled()) {
                return;
            }
            e.consume();
            editor.requestFocus();
            step(count);
            if (getCommitHandler() == null) {
                repeat.stop();
                repeat.getKeyFrames().setAll(
                        new KeyFrame(Duration.millis(400), ev -> step(count)),
                        new KeyFrame(Duration.millis(460)));
                repeat.setDelay(Duration.ZERO);
                repeat.setCycleCount(1);
                repeat.setOnFinished(ev -> repeatEvery(count));
                repeat.playFromStart();
            }
        });
        button.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> stopRepeat());
        button.addEventHandler(MouseEvent.MOUSE_EXITED, e -> stopRepeat());
    }

    private void repeatEvery(int count) {
        repeat.setOnFinished(null);
        repeat.getKeyFrames().setAll(new KeyFrame(Duration.millis(60), ev -> {
            if (!step(count)) {
                stopRepeat();
            }
        }));
        repeat.setCycleCount(Timeline.INDEFINITE);
        repeat.playFromStart();
    }

    private void stopRepeat() {
        repeat.setOnFinished(null);
        repeat.stop();
    }

    // ---- what it shows

    /** The arrows are off while pending, read-only or disabled, and at the ends of the steps unless they wrap. */
    private void showArrows() {
        boolean still = isPending() || !editor.isEditable();
        up.setDisable(still || next(getValue(), 1) == null);
        down.setDisable(still || next(getValue(), -1) == null);
        if (up.isDisable() && down.isDisable()) {
            stopRepeat();
        }
    }

    private void mirror() {
        boolean invalid = !editor.isValid();
        boolean warning = !invalid && editor.getMessages().stream().anyMatch(m -> m.getSeverity() == Message.Severity.WARNING);
        pseudoClassStateChanged(FieldSupport.EDITED, editor.isEdited());
        pseudoClassStateChanged(FieldSupport.INVALID, invalid);
        pseudoClassStateChanged(FieldSupport.WARNING, warning);
        pseudoClassStateChanged(FieldSupport.PENDING, editor.isPending());
        pseudoClassStateChanged(FieldSupport.READ_ONLY, !editor.isEditable());
    }

    private void onStepsChanged(Observable o) {
        rewatch();
        editor.refresh();
        showArrows();
    }

    private void rewatch() {
        for (Observable o : watched) {
            o.removeListener(stepsChanged);
        }
        watched = new ArrayList<>(getSteps().dependencies());
        for (Observable o : watched) {
            o.addListener(stepsChanged);
        }
    }

    /** Checks again what the spinner shows: after something a check or the converter reads changed. */
    public void refresh() {
        editor.refresh();
        showArrows();
    }

    /** The spinner's converter, with typed values fitted to the steps under {@link LadSpinner.Fit#NEAREST}. */
    private StringConverter<T> fitting() {
        StringConverter<T> c = getConverter();
        return new StringConverter<T>() {
            @Override
            public String toString(T value) {
                return c.toString(value);
            }

            @Override
            public T fromString(String text) {
                T v = c.fromString(text);
                if (getFit() == Fit.NEAREST && v != null) {
                    Steps<T> s = getSteps();
                    if (s.inRange(v)) {
                        T nearest = s.nearest(v);
                        if (nearest != null) {
                            return nearest;
                        }
                    }
                }
                return v;
            }
        };
    }

    /** {@code v} as the built-in messages write it: with the unit, wherever the unit is shown. */
    private String text(T v) {
        String s = getConverter().toString(v);
        if (s == null) {
            return "";
        }
        String u = getUnit() == null ? "" : getUnit().trim();
        return u.isEmpty() ? s : s + " " + u;
    }

    /** The value's unit ("kg", "%"), empty for none: the editor's ({@link LadTextField#unitProperty()}). */
    public StringProperty unitProperty() {
        return editor.unitProperty();
    }

    public String getUnit() {
        return editor.getUnit();
    }

    public void setUnit(String value) {
        editor.setUnit(value);
    }

    /** Where the unit is shown: inside the box, between the number and the arrows, by default. */
    public ObjectProperty<UnitPlacement> unitPlacementProperty() {
        return editor.unitPlacementProperty();
    }

    public UnitPlacement getUnitPlacement() {
        return editor.getUnitPlacement();
    }

    public void setUnitPlacement(UnitPlacement value) {
        editor.setUnitPlacement(value);
    }

    /** A label showing the unit, for a layout to place beside the spinner when it is shown {@link UnitPlacement#OUTSIDE}. */
    public Label unitLabel() {
        Label l = editor.unitLabel();
        l.setLabelFor(this);
        return l;
    }

    // ---- the built-in checks

    /**
     * The range check, as {@code "range"} holds it, saying {@code message} (of the first and the last step, as shown) about
     * a value outside the steps' range.
     */
    public Validator<T> rangeCheck(BiFunction<String, String, String> message) {
        return v -> {
            Steps<T> s = getSteps();
            return v == null || s.inRange(v) ? null : Message.error(message.apply(text(s.first()), text(s.last())));
        };
    }

    /**
     * The step check, as {@code "step"} holds it: under {@link LadSpinner.Fit#EXACT}, a value in range that is not a step says
     * {@code between} (of the steps below and above it, as shown), or {@code notAChoice} for steps that cannot measure
     * distance ({@code null}: Ladrillo's words for it).
     */
    public Validator<T> stepCheck(BiFunction<String, String, String> between, String notAChoice) {
        return v -> {
            Steps<T> s = getSteps();
            if (v == null || getFit() != Fit.EXACT || s.contains(v) || !s.inRange(v)) {
                return null;
            }
            if (s.nearest(v) == null) {
                return Message.error(notAChoice != null ? notAChoice : Words.get("field.notAChoiceShort"));
            }
            T below = s.step(v, -1);
            T above = s.step(v, 1);
            if (below == null || above == null) {
                return Message.error(notAChoice != null ? notAChoice : Words.get("field.notAChoiceShort"));
            }
            return Message.error(between.apply(text(below), text(above)));
        };
    }

    private static <T> StringConverter<T> byText(Steps<T> steps) {
        Function<T, String> show = v -> v == null ? "" : v.toString();
        return new StringConverter<T>() {
            @Override
            public String toString(T value) {
                return show.apply(value);
            }

            @Override
            public T fromString(String text) {
                String wanted = squeeze(text);
                T at = steps.first();
                while (at != null) {
                    if (squeeze(show.apply(at)).equals(wanted)) {
                        return at;
                    }
                    at = steps.step(at, 1);
                }
                throw new IllegalArgumentException(Words.get("field.notAChoiceShort"));
            }
        };
    }

    private static String squeeze(String s) {
        return s.replaceAll("\\s+", "").toLowerCase(java.util.Locale.ROOT);
    }

    // ---- the look

    private static StackPane arrowButton(String buttonClass, String arrowClass) {
        Region arrow = new Region();
        arrow.getStyleClass().add(arrowClass);
        arrow.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane button = new StackPane(arrow);
        button.getStyleClass().add(buttonClass);
        return button;
    }

    /** The editor, as Modena's spinner draws it: for an app's look-up and focus, not to give a converter or a value. */
    public TextField getEditor() {
        return editor;
    }

    /** The arrow buttons, up then down: for tests and an app's look-up. */
    List<Node> arrows() {
        return Arrays.<Node>asList(up, down);
    }

    @Override
    public void requestFocus() {
        editor.requestFocus();
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new ArrowsSkin(this);
    }

    /** The editor, and the two arrows on its right: stacked, each half its height, or side by side (down, then up). */
    private static final class ArrowsSkin extends SkinBase<LadSpinner<?>> {
        private final TextField editor;
        private final StackPane up;
        private final StackPane down;

        ArrowsSkin(LadSpinner<?> control) {
            super(control);
            editor = control.editor;
            up = control.up;
            down = control.down;
            getChildren().addAll(editor, up, down);
        }

        private boolean sideBySide() {
            return getSkinnable().getArrows() == Arrows.SIDE_BY_SIDE;
        }

        /** One arrow's width, as Modena's padding makes it. */
        private double arrowWidth() {
            return Math.ceil(Math.max(up.prefWidth(-1), down.prefWidth(-1)));
        }

        /** The width of both arrows together. */
        private double arrowsWidth() {
            return sideBySide() ? 2 * arrowWidth() : arrowWidth();
        }

        @Override
        protected void layoutChildren(double x, double y, double w, double h) {
            double aw = arrowWidth();
            editor.resizeRelocate(x, y, Math.max(0, w - arrowsWidth()), h);
            if (sideBySide()) {
                down.resizeRelocate(x + w - 2 * aw, y, aw, h);
                up.resizeRelocate(x + w - aw, y, aw, h);
            } else {
                double half = Math.floor(h / 2);      // as Modena's: on an odd height, the middle pixel is neither's
                up.resizeRelocate(x + w - aw, y, aw, half);
                down.resizeRelocate(x + w - aw, y + h - half, aw, half);
            }
        }

        @Override
        protected double computeMinWidth(double height, double top, double right, double bottom, double left) {
            return left + editor.minWidth(height) + arrowsWidth() + right;
        }

        @Override
        protected double computePrefWidth(double height, double top, double right, double bottom, double left) {
            return left + Math.max(editor.prefWidth(height), editor.minWidth(height) + arrowsWidth()) + right;     // as a Spinner: the arrows take their room from the editor
        }

        /** As wide as it needs, as a {@code Spinner} is: a layout does not stretch it. */
        @Override
        protected double computeMaxWidth(double height, double top, double right, double bottom, double left) {
            return getSkinnable().prefWidth(height);
        }

        @Override
        protected double computeMinHeight(double width, double top, double right, double bottom, double left) {
            return top + editor.minHeight(-1) + bottom;
        }

        @Override
        protected double computePrefHeight(double width, double top, double right, double bottom, double left) {
            return top + editor.prefHeight(-1) + bottom;     // the arrows share the editor's height
        }

        @Override
        protected double computeMaxHeight(double width, double top, double right, double bottom, double left) {
            return getSkinnable().prefHeight(width);
        }

        @Override
        protected double computeBaselineOffset(double top, double right, double bottom, double left) {
            return editor.getLayoutY() + editor.getBaselineOffset();
        }
    }

    @Override
    public String getUserAgentStylesheet() {
        return LadSpinner.class.getResource("lad-spinner.css").toExternalForm();
    }

    // ---- properties

    @Override
    public ObjectProperty<T> valueProperty() {
        return editor.valueProperty();
    }

    /** The steps the arrows and the keys move along. Never null; changing them never changes the value. */
    public ObjectProperty<Steps<T>> stepsProperty() {
        return steps;
    }

    public Steps<T> getSteps() {
        return steps.get();
    }

    public void setSteps(Steps<T> value) {
        steps.set(Objects.requireNonNull(value));
    }

    /** How a value is written, and typed text read. */
    public ObjectProperty<StringConverter<T>> converterProperty() {
        return converter;
    }

    public StringConverter<T> getConverter() {
        return converter.get();
    }

    public void setConverter(StringConverter<T> value) {
        converter.set(Objects.requireNonNull(value));
    }

    /** What happens to a value that is not a step: kept ({@link LadSpinner.Fit#ANY}, the default), rounded, or refused. */
    public ObjectProperty<Fit> fitProperty() {
        return fit;
    }

    public Fit getFit() {
        return fit.get();
    }

    public void setFit(Fit value) {
        fit.set(Objects.requireNonNull(value));
    }

    /** How the arrows sit: {@link Arrows#STACKED} (the default, as Modena's spinner) or {@link Arrows#SIDE_BY_SIDE}. */
    public ObjectProperty<Arrows> arrowsProperty() {
        return arrows;
    }

    public Arrows getArrows() {
        return arrows.get();
    }

    public void setArrows(Arrows value) {
        arrows.set(Objects.requireNonNull(value));
    }

    /** Whether a step past the last goes to the first, and back. False by default. */
    public BooleanProperty wrapAroundProperty() {
        return wrapAround;
    }

    public boolean isWrapAround() {
        return wrapAround.get();
    }

    public void setWrapAround(boolean value) {
        wrapAround.set(value);
    }

    /** Whether the person may type and step; true by default. Read-only, the spinner shows its value and its arrows are off. */
    public BooleanProperty editableProperty() {
        return editor.editableProperty();
    }

    public boolean isEditable() {
        return editor.isEditable();
    }

    public void setEditable(boolean value) {
        editor.setEditable(value);
    }

    /** When typed text is taken; Enter or leaving the field by default. Steps are always taken at once. */
    public ObjectProperty<LadTextField.CommitPolicy> commitPolicyProperty() {
        return editor.commitPolicyProperty();
    }

    public LadTextField.CommitPolicy getCommitPolicy() {
        return editor.getCommitPolicy();
    }

    public void setCommitPolicy(LadTextField.CommitPolicy value) {
        editor.setCommitPolicy(value);
    }

    /** Takes the typed text, as the editor does on Enter. */
    @Override
    public boolean commit() {
        return editor.commit();
    }

    /** Drops typed text that is not the value, as Escape does. */
    @Override
    public void revert() {
        editor.revert();
    }

    @Override
    public ReadOnlyBooleanProperty editedProperty() {
        return editor.editedProperty();
    }

    public boolean isEdited() {
        return editor.isEdited();
    }

    @Override
    public ReadOnlyBooleanProperty validProperty() {
        return editor.validProperty();
    }

    public boolean isValid() {
        return editor.isValid();
    }

    @Override
    public ObservableList<Message> getMessages() {
        return editor.getMessages();
    }

    @Override
    public ObservableMap<String, Validator<? super T>> getValidators() {
        return editor.getValidators();
    }

    /** Adds or replaces the check named {@code name}; returns this spinner. */
    public LadSpinner<T> validate(String name, Validator<? super T> validator) {
        editor.getValidators().put(name, validator);
        return this;
    }

    @Override
    public ObjectProperty<CommitHandler<T>> commitHandlerProperty() {
        return editor.commitHandlerProperty();
    }

    @Override
    public BooleanProperty pendingProperty() {
        return editor.pendingProperty();
    }

    public ObjectProperty<MessageDisplay> messageDisplayProperty() {
        return editor.messageDisplayProperty();
    }

    public MessageDisplay getMessageDisplay() {
        return editor.getMessageDisplay();
    }

    public void setMessageDisplay(MessageDisplay value) {
        editor.setMessageDisplay(value);
    }

    @Override
    public StringProperty labelProperty() {
        return editor.labelProperty();
    }

    public String getLabel() {
        return editor.getLabel();
    }

    public void setLabel(String value) {
        editor.setLabel(value);
    }

    @Override
    public StringProperty helpProperty() {
        return editor.helpProperty();
    }

    public String getHelp() {
        return editor.getHelp();
    }

    public void setHelp(String value) {
        editor.setHelp(value);
    }
}
