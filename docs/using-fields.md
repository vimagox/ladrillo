# Using the fields

A Ladrillo field is a JavaFX control with a typed value: `LadTextField<T> extends TextField`, `LadCheckBox<T> extends
CheckBox`, `LadComboBox<T> extends ComboBox<T>`, `LadSegmentedControl<T>`, a row of toggle buttons (JavaFX has no
segmented control), and `LadSpinner<T>`, a text field with arrows. Used on its own each acts as its JavaFX control does; what it adds is the value of your type, checks with their messages, and a look for each state. To send
the value somewhere that answers later (a device, a server), attach a `Submission`: the field then waits for the answer.

## Which one to use

| You need | Use |
|---|---|
| Free text, no checks | `TextField` (a `LadTextField` adds nothing there) |
| Text that stands for a value: a number, a unit, text with rules | `LadTextField` |
| A password | `LadPasswordField` |
| One of two values: on or off, 1 or 0, `"ON"` or `"OFF"` | `LadCheckBox` (a plain `CheckBox` for a boolean with no checks) |
| One of a list of items, above all a list that changes | `LadComboBox` |
| One of a few words, all in sight: a mode, a unit, a range | `LadSegmentedControl` |
| A value stepped or typed: a size, a quantity, a percentage, one of an ordered list | `LadSpinner` |
| A value that is sent and answered later | either field, with a `Submission` attached |
| The Ladrillo colours, on any control | `ladrillo.css` on the scene (see [The look](#the-look)) |

## As a plain field

```java
LadTextField<Double> weight = LadTextField.forDecimal("0.0##", "kg");  // also forText(), forInteger()
weight.setValue(2.5);                                                  // shows 2.5, and kg after it
weight.valueProperty().addListener((o, was, now) -> apply(now));
```

On its own (no commit handler, the default policy) the field acts as a `TextField`:

- **The value follows the text** as the person types, whenever the text is a value that no check says error about. Typing
  `3`, then `3.5`, sets 3.0, then 3.5. Text that is not a value (`3.5x`) leaves the value as it was, and shows why.
- **What the person types is never rewritten while they type.** Enter, or leaving the field, writes it the value's way
  (`3.50` becomes `3.5`).
- **Enter goes on** for a value, so `onAction` and a dialog's default button work as usual. It is consumed only when the text
  is not a value, so a default button never acts on it.
- **Escape** drops text that is not the value and shows the value again. When there is nothing to drop it goes on (it closes
  a dialog).
- `textProperty()`, `onAction`, `promptText`, `editable` and the rest are the `TextField`'s, unchanged.

A value set from code shows at once, unless the person is in the middle of an edit, which stays.

## A unit

A field's unit is its own: `forDecimal(pattern, unit)` sets it, or `setUnit("kg")` on any field. The person may type it or
not (`2.5`, `2.5 kg` and `2.5kg` are all 2.5); another unit (`2.5 g`) is not a value. A screen reader hears it after the
label ("Weight, kg"). Where it is shown is `unitPlacement`:

| `UnitPlacement` | Shows | The text is |
|---|---|---|
| `INSIDE` (the default) | the unit after the number, inside the box, paler; never selected or copied | `2.5` |
| `IN_TEXT` | the unit written after the number | `2.5 kg` |
| `OUTSIDE` | nothing: put `unitLabel()` beside the field, so a column of boxes lines up | `2.5` |

```java
grid.addRow(0, new Label("Weight"), weight, weight.unitLabel());
weight.setUnitPlacement(UnitPlacement.OUTSIDE);
```

A spinner has the same two properties; inside, its unit sits between the number and the arrows, and its messages name it
("From 0 % to 100 %").

## Checks and messages

```java
weight.validate("required", Validators.required())
      .validate("max", Validators.atMost(5))                                        // "At most 5"
      .validate("high", Validators.rule(v -> v <= 4, Message.warning("Above 4: is that intended?")));
```

- Checks are kept by name (`getValidators()`, an observable map) and run in order. A check returns a `Message` or `null`.
- **An error** (`Message.error`) makes the field invalid (`validProperty()`, `:invalid`): it stops the value from being
  taken. **A warning** or **info** is shown, and the value is taken all the same.
- **Nothing is clamped.** A value out of range stays as typed, marked invalid with its message, until the person fixes it.
- **An empty field is `null`.** Only `required()` minds it.
- **A bound that moves** is a check like any other: give it an `ObservableValue`, and the field checks again when it changes.

  ```java
  ObservableValue<Number> quarter = Bindings.createObjectBinding(
          () -> limit.getValue() == null ? null : limit.getValue() / 4, limit.valueProperty());
  share.validate("max", Validators.atMost(quarter, b -> "At most a quarter of the limit (" + b + " A)"));
  ```

- **Your own check** is a lambda, `v -> v == null || v % 2 == 0 ? null : Message.error("Even numbers only")`. If it reads something
  that can change, implement `Validator` and return it from `dependencies()`.
- **Messages** (`getMessages()`, errors first) show in the field's tooltip by default and are its accessible help.
  `setMessageDisplay(MessageDisplay.NONE)` leaves them to your layout, under the field for example.

## Values of your type

The converter says how a value is written and read. The built-in ones read strictly: `12a` is not a number.

```java
Converters.text()                         // String as it is
Converters.integer()                      // whole numbers
Converters.decimal("0.00", "")            // decimals with a pattern
Converters.decimal("0.00", "g")           // "250.00 g": the unit in the text, for a list's items; on a field, use setUnit
```

Any `StringConverter<T>` will do. To say why text is not a value, `fromString` throws an exception with that message, and
the field shows it as an error:

```java
LadTextField<Duration> wait = new LadTextField<>(new StringConverter<Duration>() {
    public String toString(Duration d) { return d == null ? "" : (long) d.toSeconds() + " s"; }
    public Duration fromString(String s) {
        String t = s.trim().replaceFirst("\\s*s$", "");
        if (!t.matches("\\d+")) throw new IllegalArgumentException("Seconds, as a whole number");
        return Duration.seconds(Long.parseLong(t));
    }
});
```

## When the edit is taken

`setCommitPolicy(...)`:

| Policy | The edit is taken |
|---|---|
| `AUTO` (the default) | as `EVERY_CHANGE` on its own, as `ENTER_OR_FOCUS_LOSS` with a submission or another commit handler |
| `EVERY_CHANGE` | at every change of the text that is a value no check says error about |
| `ENTER_OR_FOCUS_LOSS` | on Enter, or when the field loses the focus; until then it is an edit (`editedProperty()`, `:edited`) |
| `EXPLICIT` | only when your code calls `commit()` |

`commit()` and `revert()` can be called at any time. Text that is another way to write the value (`2.50` for 2.5) is no
edit: it is only written again.

## Submitted: a value that is asked for and answered

```java
Submission<Double> target = new Submission<>(3.3, v -> device.request(v));   // the other side's value, and the sender
target.attach(weight);

device.onReply(v -> target.answer(v));       // from any thread
```

Once attached:

- **The value is the other side's.** The field shows the answered value. An edit waits for Enter or for the person to leave,
  then goes to the sender.
- **While a request is out** the field is pending (`:pending`). It shows the value asked for, takes no input, and keeps the
  focus; `editable` stays yours. A second request is refused.
- **The answer** ends the wait. The field shows what the other side said: the same value, or a corrected one. With no answer
  in time (the timeout is 5 s by default; `setTimeout(Duration.INDEFINITE)` waits for ever), or when the sender throws, the
  field shows the old value again.
- **An answer nobody asked for** (the other side changed it on its own) is taken as the value. If the person is typing, the
  typing stays.
- Every way back is reported as a `Settlement`, whose reason is `CONFIRMED`, `CORRECTED`, `UPDATED`, `TIMED_OUT`, `FAILED`
  or `CANCELLED`:

  ```java
  target.addSettlementListener(s -> log(s.getReason(), s.getRequested(), s.getValue()));
  ```

- **`target.detach(weight)`** makes the field plain again. One submission may be attached to several fields: they all show
  it.

`Submission` knows nothing of a UI. It can be tested without a screen, and drives any `LadField`.

## A wait of your own

A submission attaches through two hooks that every field has, and you can use them directly:

- **A commit handler** takes the person's commits in place of the field's value:
  `weight.setCommitHandler(v -> { save(v); return true; })`. The field's value is then yours to set, when you have one.
- **`setPending(true)`** holds the field: it takes no input and shows `:pending` until `setPending(false)`, which shows its
  value again. Use it while loading, for example.

## A check box for two values

`LadCheckBox<T>` holds two values of your type: the on value when it is checked, the off value when it is not.

```java
LadCheckBox<Boolean> remember = LadCheckBox.forBoolean("Remember me");    // true or false, starts false
LadCheckBox<Integer> output = new LadCheckBox<>(1, 0);                   // 1 or 0, starts at 0
output.setText("Output on");
output.valueProperty().addListener((o, was, now) -> device.setOutput(now));
```

- **A click is a commit**: the value changes at once, before `onAction` runs. There is no edit to wait for, so `commit()` and
  `revert()` do nothing.
- **Set the value, not `selected`.** `setSelected` from code is taken as a click would be, and so reaches a submission.
- **A value that is neither** shows as indeterminate and is never changed: `null` is no value yet (add
  `Validators.required()` to make it an error), and any other value (a 2 for a 1/0 flag) is an error with its message.
  A click from there gives the on value.
- `setAllowIndeterminate(true)` lets a person pick neither too: on, off, neither (`null`), on again.
- **Submitted**: `submission.attach(output)`. A click is sent, the box shows it with `:pending` and takes no click and no
  key, then shows the answer. A refusal, a timeout or a failure shows the old value again.

## A choice of one item

`LadComboBox<T>` is a combo box whose value is one of its items:

```java
LadComboBox<String> speed = LadComboBox.of("Normal", "Slow", "Normal", "Fast");
LadComboBox<Integer> rate = LadComboBox.of(null, 44100, 48000, 96000);
rate.setPromptText("Choose a rate");
rate.validate("required", Validators.required());
```

- **A pick is a commit**, in the list or with the arrow keys, as in a `ComboBox`. `items`, `converter`, `cellFactory` and
  `promptText` work as there.
- **The value stays when the items change.** A plain `ComboBox` picks another item when its value's item is removed, and
  clears its value when the list is replaced. A `LadComboBox` keeps the value, shows it, and marks it invalid ("Not one of
  the choices") until it is among the items again. A value set from code that is not among the items is shown the same way.
- `null` is no value yet: the prompt text shows, and only a required check minds it.
- **Submitted**: `submission.attach(speed)`. A pick is sent and shown with `:pending`; the list does not open and no key but
  Tab gets through until the answer, which is then shown.
- Not editable, and its selection model is its own: do not replace it.

## One of a few words

`LadSegmentedControl<T>` shows every item as a segment of one row, the value's chosen:

```java
LadSegmentedControl<String> range = LadSegmentedControl.of("Mid", "Low", "Mid", "High");
LadSegmentedControl<Integer> zoom = LadSegmentedControl.of(null, 50, 100, 200);
zoom.validate("required", Validators.required());
```

- **A click is a commit**, or the space bar on a segment; then `onAction` runs. One segment is always chosen: a click on
  the chosen one does nothing. `items` and `converter` work as a combo box's.
- **The keys**: Tab stops once, on the chosen segment (or the first); the arrow keys move between the segments, and Home
  and End to the ends, without choosing: Space chooses.
- **The value stays when the items change**, as in a `LadComboBox`: a value not among them has no segment and is marked
  invalid until it is among them again or a segment is clicked. `null` is no value yet: no segment is chosen.
- **Submitted**: the clicked segment is chosen and filled while the request waits, and no click and no key but Tab gets
  through until the answer, which is then shown.
- For a few short words that fit in a row; for more, or longer ones, use a `LadComboBox`.

One common choice and a family of others behind a menu:

```java
LadSegmentedControl<String> repeat = LadSegmentedControl.of("Once", "Once");
repeat.addMenu("Repeat", Arrays.asList("Twice", "Three times", "Five times"));
```

The menu segment shows "Repeat" until one of its items is the value, then that item; a click, Space or Down opens its
menu. It is as wide as its widest word.

Choices easier seen than named, as tiles with a picture over the word:

```java
layout.setSegmentGraphic(arrangement -> preview(arrangement));   // a node; regions marked tile-mark take the accent
layout.setColumns(2);                                            // 0, the default, is a row
```

## A value stepped or typed

`LadSpinner<T>` is a `LadTextField` with arrows: small moves are steps, a value far away is typed.

```java
LadSpinner<Integer> copies = LadSpinner.forInteger(1, 99);
LadSpinner<Double> share = LadSpinner.forDecimal(0, 100, 5, "0", "%");
LadSpinner<String> size = LadSpinner.of(Steps.items(Arrays.asList("Small", "Medium", "Large")));
```

- **Typing** is the text field's: the same checks and messages, Escape to drop the edit, and the text is taken on Enter or
  when the focus leaves (`commitPolicy`), on every JavaFX version.
- **A step is a commit.** Up and Down (and the arrows) take one step, Page Up and Page Down ten; holding an arrow repeats.
  The steps stop at their ends unless you `setWrapAround(true)`. A step from text not yet taken takes the text first.
- **The arrows** are stacked, as in a `Spinner`. `setArrows(LadSpinner.Arrows.SIDE_BY_SIDE)` puts them next to each
  other, each as tall as the field, so they are easier to hit.
- **Out of range is invalid**, with a message ("From 1 to 99"), and the value stays: it is never pulled in.
- **A value between steps** follows `fit`: kept (`Fit.ANY`, the default, as a `Spinner` does), rounded to the nearest step
  when typed (`Fit.NEAREST`: 0.37 in steps of 0.1 becomes 0.40), or refused (`Fit.EXACT`: "Not a step: 0.30 or 0.40").
  A value you set in code is never rounded.
- **The value stays when the steps change** (`setSteps`, or a list given to `Steps.items` that changes). To move it onto
  the new steps, commit the nearest: `spinner.commitValue(spinner.getSteps().nearest(spinner.getValue()))`.
- **Submitted**: a step is sent and the spinner waits, with its arrows off; steps go on from the answered value.
- The built-in checks are `"range"` and `"step"` in `getValidators()`. Replace one for another message:
  `spinner.validate("range", spinner.rangeCheck((first, last) -> first + "–" + last + " only"))`.

### Making it your own

A spinner is meant to be built on. Four hooks, each a property or a function, make most spinners an app needs; set them in
the constructor of a class of your own when you use it in many places.

**The steps: what comes next.** `Steps.integers`, `Steps.decimals` and `Steps.items` cover the common cases. A list of
anything becomes steps, and a measure (a number for each item) lets it round to the nearest:

```java
// zoom levels that double; 130 typed becomes 100 %
LadSpinner<Double> zoom = LadSpinner.of(Steps.items(Arrays.asList(25.0, 50.0, 100.0, 200.0, 400.0), z -> z),
        Converters.decimal("0", "%"));
zoom.setFit(LadSpinner.Fit.NEAREST);
```

The list may compute its items when asked (an `AbstractList`), so long ranges cost nothing. For anything else, implement
`Steps<T>`: `step(from, count)`, `first()`, `last()`, `contains(value)`, and, to round, `nearest(value)` and
`inRange(value)`.

**The converter: what is shown and how text is read.** Any `StringConverter<T>`; its `fromString` throws an
`IllegalArgumentException` with a message for text that is not a value:

```java
// minutes since midnight, in steps of 15, shown as 9:15
LadSpinner<Integer> time = new LadSpinner<>(Steps.integers(0, 24 * 60 - 15, 15), hoursAndMinutes(), 9 * 60);
time.setWrapAround(true);
```

When something the converter reads changes (a unit chosen elsewhere), call `refresh()`.

**The checks: what is allowed.** Add your own, as on every field. A bound that depends on another value marks the steps
beyond it invalid; it does not take them away:

```java
copies.validate("stock", Validators.atMost(stock, n -> "Only " + n + " in stock"));
```

**Where the value goes.** A commit handler, or a `Submission`, as on every field.

```java
public class CopiesSpinner extends LadSpinner<Integer> {
    public CopiesSpinner(ObservableValue<Number> stock) {
        super(Steps.integers(1, 99, 1), Converters.integer(), 1);
        validate("stock", Validators.atMost(stock, n -> "Only " + n + " in stock"));
    }
}
```

## The look

At rest, each field looks exactly like its Modena control (a segmented control like Modena's toggle buttons, a spinner
like Modena's spinner). Each state
has its own look, through pseudo-classes (only a text field and a spinner have `:edited` and `:read-only`; a check box shows its states
on its box, a segmented control on its segments):

| Pseudo-class | When | Look |
|---|---|---|
| `:edited` | an edit waits to be taken (Enter or leaving) | the accent's border, a faint tint |
| `:invalid` | a check says error | the error border and tint |
| `:warning` | a check warns | the warning border |
| `:pending` | a commit is out, or you set it pending | filled, with the wait cursor |
| `:read-only` | not `editable` | drawn on the background, not as a box to type in |

The unit drawn inside a field is a `Text` with style class `unit` (`.lad-text-field > .unit { -fx-fill: ...; }`); the
label `unitLabel()` gives has style class `lad-unit`.

The colours are looked-up colours, which you set with a rule on `.lad-text-field` (or `.lad-check-box`, `.lad-combo-box`,
`.lad-segmented-control`, `.lad-spinner`) in
a stylesheet of the scene or of any parent. A value set on a parent alone does not reach the field.

```css
.lad-text-field {
    -lad-edited: #EEF7FB;       /* the edit's tint */
    -lad-pending: #CDEAF5;      /* the waiting fill */
    -lad-invalid: #C62828;      /* the error border */
    -lad-invalid-tint: #FCEDED; /* the error tint */
    -lad-warning: #B26A00;      /* the warning border */
}
```

**The Ladrillo palette** is optional: `scene.getStylesheets().add(LadTextField.class.getResource("/co/vimagox/ladrillo/ladrillo.css").toExternalForm())`.
It sets Modena's own colours (`-fx-accent`, `-fx-base`, ...), so plain JavaFX controls take it too, and tints the fields in
Plum. Errors and warnings keep their own colours.

**What you set stays yours.** Your tooltip comes back when the messages go; so does your accessible help.

## Accessibility

- `setLabel("Weight")` is the field's accessible text, with the unit after it ("Weight, kg"), unless you set your own with
  `setAccessibleText`. Use it as the
  `Label` beside it, and give that label `setLabelFor(weight)`.
- `setHelp("...")` is the accessible help when no message is shown.
- The messages are read as the accessible help while there are any.

## A password: `LadPasswordField`

```java
LadPasswordField password = new LadPasswordField();
password.setLabel("Password");
password.validate("long", Validators.rule(s -> s.length() >= 8, Message.error("At least 8 characters")));
signIn.setOnAction(e -> {
    account.signIn(name.getValue(), password.getValue());
    password.forget();                         // clears the text and the value
});
```

- **The eye** shows the text until the focus leaves the field and its button; `setRevealable(false)` takes it away.
- **Caps Lock** on while typing gives a warning message, as any check's.
- **A submission** sends it on Enter, never when the person tabs away.
- Copy and cut never work. The field carries the node property `LadPasswordField.SENSITIVE`, for tools that record what
  a person does.

## A field's label: `LadLabel`

```java
LadLabel copies = LadLabel.forField(copiesField)     // the field's label and help, its state, its visibility
        .qualifier("each")                           // drawn lighter: "Copies (each)"
        .reference("PRINT_COPIES");                  // drawn small and monospaced, last
LabelColumn.of(copies, size, folder);                // as wide as the widest, across boxes
```

The label is disabled, hidden and taken out of the layout with its field, marks it required (an asterisk) and mirrors
`:read-only`, `:invalid` and `:edited`. A click on the words focuses the field, and toggles a check box. With help, an info
glyph follows the words and shows it in a tooltip. Style the parts with `.lad-label .qualifier`, `.reference`,
`.required-marker` and `.help-glyph`. The design is in [`design/label.md`](../design/label.md).

## Text edited in place: `LadInlineEdit`

```java
TextField name = new TextField("Weekly shopping");
LadInlineEdit edit = new LadInlineEdit(name);          // plain text, a pencil on hover, a field while editing
HBox.setHgrow(edit, Priority.ALWAYS);                  // the room it grows into while editing
name.textProperty().addListener(...);                  // the field is still yours
```

Enter keeps, Escape puts the old text back. With a `LadTextField`, Enter commits through its checks and submission. The
design is in [`design/inline-edit.md`](../design/inline-edit.md).

## Widths from texts: `Fit`

```java
Fit.toText(nameField, 4);                       // as wide as its text, at least 4 characters
Fit.toSamples(timeField, "00:00:00");           // as wide as the widest it will hold
Fit.toItems(sizeBox);                           // a combo box as wide as its widest item: choosing does not resize it
```

The design is in [`design/fit.md`](../design/fit.md).

## Through `LadField`

Every field implements `LadField<T>`: value, edited, valid, messages, checks, `commit()`, `revert()`, the commit handler,
pending, label and help. A form, a test or an agent can drive any kind of field through it, without knowing which control it
is.
