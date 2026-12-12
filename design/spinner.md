# The fifth field: a value stepped or typed

A design note, to be reviewed before the first version is built in the workbench.

## The need

A value that is one of an ordered set, where the person either steps through it with the arrows or types it: a font
size from 8 to 72, a percentage in steps of 5, a quantity from 1 to 99, a time of day in steps of 15 minutes, an ISO
speed (100, 200, 400 …), a zoom level. Stepping is for small moves; typing is for a value far from the current one.

Every such field has to answer one question that a text field does not: **what happens to a value that is not on a step?**
Someone types 0.37 where the steps are 0.1, or 300 where the choices are ISO speeds. Depending on the screen, the right
answer is to keep it, to round it to the nearest step, or to refuse it. An app should get to choose, and the person
should see what happened.

## Is it missing from JavaFX?

`Spinner` has had stepping since JavaFX 8u40, through its value factories. These are the factories on JavaFX 8, probed
while writing this note (they are to be probed again on 17, 21 and 25 in the workbench):

| Done to the factory | What it did |
|---|---|
| a value of 5 set, range 0 to 1 | clamped to 1.0, silently |
| 0.37 set, steps of 0.1 | kept 0.37; a step up gave 0.47, off the steps from then on |
| integers 0 to 10, step 5, a step up from 3 | 8, off the steps too |
| three steps of 0.1 from 0 | 0.3 (exact: no drift, so this is not a reason) |

So JavaFX answers the question itself and does not let an app choose:
- a value outside the range is pulled in silently;
- a value between steps is kept, and stepping goes on from it, off the steps.

The person is told nothing either way. The value belongs to the factory, which changes it as it steps. `Spinner`'s own
`valueProperty()` is final and read-only, so a value cannot be given to a `Spinner` the way it is given to every other
field.

What a spinner also lacks is what every Ladrillo field adds:
- checks with messages, with out of range shown as invalid rather than clamped;
- `edited` and revert;
- a pending state that a submission drives;
- `LadField`.

Still to be confirmed on each version in the workbench: whether text typed into a JavaFX 8 spinner is kept when the
focus leaves it, or only on Enter.

What a `LadSpinner` spares an app:
- the rounding, written once and exact in decimal;
- a range check that agrees with the parser;
- a value that never changes behind its back;
- steps that wait for the answer when the value is submitted.

## The design

`LadSpinner<T> extends Control implements LadField<T>`. It cannot extend `Spinner`: `Spinner.valueProperty()` is final and
returns a read-only property, which `LadField<T>` cannot override. It keeps the `spinner` style class and Modena's look:
an editor and two arrow buttons.

```java
LadSpinner<Integer> size  = LadSpinner.forInteger(8, 72);
LadSpinner<Double>  share = LadSpinner.forDecimal(0.0, 100.0, 5.0, "0", "%").fit(Fit.NEAREST);
LadSpinner<Integer> iso   = LadSpinner.of(Steps.items(isoSpeeds, n -> n)).fit(Fit.NEAREST);
```

### Typing: a `LadTextField` with arrows

The editor is a `LadTextField<T>`, and the spinner's converter, commit policy, messages and message display are the
editor's. Typing therefore follows the text field's rules on every JavaFX version, with nothing new to learn:
- the strict number grammar of `Converters`;
- a commit on Enter or focus loss by default;
- Escape to revert;
- `edited` while the text differs from the value.

### The steps

The steps are one hook, a property of the spinner:

```java
public interface Steps<T> {
    T step(T from, int count);   // the value count steps from `from` (negative is down); null when there is none
    T nearest(T value);          // the step closest to value; null when the steps cannot measure distance
}
```

- `count` lets one call make a big move: Page Up/Down is ten steps, Home and End are the first and last.
- It is a pure function of the value. The spinner holds the value; the steps never change it, only answer.
- The arrows and the keys go through `step`. A step outside the steps (`null`) does nothing: the list does not wrap
  unless the steps wrap (`Steps.wrapping(steps)`).
- `step` from a value that is not on a step goes to the nearest step in that direction, so stepping always gets back
  onto the steps.

The built-ins cover the expected cases:

| Built-in | Steps | Nearest |
|---|---|---|
| `Steps.integers(min, max, step)` | `min`, `min + step`, … up to `max` | by value |
| `Steps.decimals(min, max, step)` | the same, exact in decimal | by value |
| `Steps.items(list)` | along an `ObservableList<T>`, in its order | none: an item matches or it doesn't |
| `Steps.items(list, measure)` | the same | by a number for each item (`T -> double`) |

The measure is what lets a list of anything sit on a scale. ISO speeds are numbers and measure as themselves. A list of
items that are not numbers measures by a number each has (paper sizes by their width). An app with steps of its own
writes them: zoom levels that double, the days of the month chosen elsewhere, a grid computed on demand rather than held
in a list.

### `fit`: a value that is not on a step

`fit` is a property, and it applies to a value that is typed or committed:

| `fit` | 0.37, steps of 0.1 | Message |
|---|---|---|
| `ANY` (default) | kept as 0.37 | none |
| `NEAREST` | becomes 0.4; the text is rewritten when it commits, as a formatter rewrites `1.50` to `1.5` | none |
| `EXACT` | refused, invalid | "Not a step: 0.3 or 0.4" (the two around it) |

- `ANY` is the default because it is what a `Spinner` does: a plain field acts as its JavaFX control.
- `NEAREST` and `EXACT` need `nearest`. Setting either on steps that cannot measure distance is refused with an
  `IllegalArgumentException`, not left to fail later.
- **Out of range is invalid whatever the `fit`**, with a message giving the range ("Between 0 and 100 %"). It is never
  pulled in: resolution is rounded, range is not.
- A value set by code is never rounded: it is shown as it is, and marked invalid when `EXACT` or out of range. Only what
  the person types is fitted, as only what the person types is parsed.

### Steps that change

`steps` is a property, and a list given to `Steps.items` may change. **The value stays.** If it is no longer on the
steps, it is shown, and it is invalid under `EXACT` or out of range. Moving to the new steps is the app's act:
`spinner.commit(spinner.getSteps().nearest(spinner.getValue()))`, or nothing, to keep the value and show it as invalid.
`refresh()` shows the value again when something the converter reads has changed, as on the text field.

### Stepping and commits

- **A step is a commit**, as a pick is in the combo box. Without a commit handler, the value changes at once. With one,
  it goes to the handler and the field is pending.
- **While pending, steps are refused**, as all input is. A fast run of steps sends one value, waits for the answer, and
  goes on from the answered value, never from one that was not confirmed.
- Holding an arrow repeats the step without a commit handler. With one, it takes a single step: every repeat would wait
  for its answer.
- A step from typed text that has not been committed commits the text first. If the text is invalid, the step is
  refused and the message stays.

### Checks

The built-in checks are validators, each with a default message an app can replace: the range, and under `EXACT`, on a
step. The app adds its own by name, as on every field. A bound that depends on another field (a maximum that is another
value times two) is a validator on a property: it marks steps beyond it invalid, and does not take them away.

### States and the look

- `:invalid`, `:warning`, `:pending`, `:edited`, `:read-only`, `:disabled`, `:key-focus`, on the spinner and its editor,
  styled as the text field is. The arrows are disabled while pending and at the ends of the steps.
- At rest, the look is Modena's spinner. `LadSpinnerStyleTest`, in the workbench, reads each state back.

### Making it your own

The spinner is meant to be built on. An app's spinner sets the hooks, usually in a constructor of its own class:
- `steps`: what comes next, and what is nearest;
- the converter: what is shown and how text is read;
- validators: what is allowed;
- a commit handler or a `Submission`: where the value goes;
- CSS: how it looks.

The user documentation shows the common uses and one example of each hook. It does not list what one app built with them.

## Not in it

- A mapping between the value and where it is stored: the commit handler or the submission decides what is sent.
- Metadata: a form builds the steps and the converter from its schema; the spinner sees only those.

## The variants (in the workbench)

1. An integer range, a decimal range with a unit, and a list of items, each with `ANY`, `NEAREST` and `EXACT` side by side.
2. A plain `Spinner` beside a `LadSpinner`: type a value off the steps, and one out of range, then leave the field. Shown
   on each JavaFX version.
3. Steps that change while the value stays, beside a spinner that commits `nearest` when they change.
4. Steps of an app's own (zoom levels that double) and items with a measure (paper sizes by width).
5. Submitted, with a slow answer and a fast run of steps.

## Open

- Two items with the same measure: `nearest` picks the first in list order. Should `Steps.items` refuse such a list?
- Under `NEAREST`, is the rewritten text enough, or should the field say so ("Rounded to 0.40")?
- `step` from a value off the steps goes to the nearest step in that direction. For items with no measure there is no
  direction; proposed: the first item going up, the last going down.
