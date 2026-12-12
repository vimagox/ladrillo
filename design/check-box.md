# The second field: a check box for two values

Written with the first version, to be reviewed with it in the workbench.

## The need

A value with two states that is not a boolean in the app: a flag that is `1` or `0`, a setting that is `"ON"` or `"OFF"`,
a mode that is one of two constants. Each app maps a `CheckBox`'s `selected` to its values, and again back. When the value
comes from somewhere else (a device, a server), it may be neither, and the mapping silently turns that into one of the two.

## Is it missing from JavaFX?

Partly. `CheckBox` holds a boolean (and `indeterminate`), with no checks, no messages, no waiting state and no `LadField`.
On its own, the gain is modest: the two-value mapping and a value that is never forced to one side. The real gain is that a
form, a submission, a test or an agent handles it as it handles any other Ladrillo field. This is also the first field that is
not text, so it tests whether `LadField`'s two hooks (a commit handler and `pending`) fit a control where a click is a commit.
They do, unchanged.

## The design

- `LadCheckBox<T> extends CheckBox implements LadField<T>`, with an on value and an off value (they must differ), fixed
  when it is made. `forBoolean()` is the plain case.
- **A click is a commit.** `fire()` (the mouse and the space bar both come through it) works out the next value, takes it,
  and then fires `onAction`, so the action sees the new value. The cycle is the check box's own: on and off; from neither,
  on; with `allowIndeterminate`, on, off, neither (`null`), on.
- **Neither is shown, never forced.** A value that is not one of the two shows as indeterminate and stays the value: `null`
  is no value yet (only a `required` check minds it), any other value is an error with a message. This is "never clamp",
  for a check box.
- **`selected` from code is a click.** A `CheckBox` promises that `setSelected` checks it; a `LadCheckBox` keeps that, and the
  value follows (so a submission gets it too). The app's way is to set the value.
- **Pending**: the box shows what was clicked, `:pending`, the wait cursor, and takes no click, no space bar and no
  `setSelected` from code; the pressed look is held back too. When the wait is over it shows the value. A handler that does
  not take the commit leaves the value, and the box shows it again.
- **No edit.** The box always shows its value (or, while pending, the commit), so `edited` stays false and `commit()` and
  `revert()` do nothing. A form that wants check boxes to wait for its own Save button is for the form layer; if it needs
  a policy on the field, it comes then.
- **The look** is Modena's check box at rest. The states change the box's looked-up colours (`-fx-outer-border`,
  `-fx-body-color`) on `.lad-check-box > .box`, so the mark, the hover and the focus stay Modena's: `:invalid` the error
  border and tint, `:warning` the warning border, `:pending` the pending fill. `LadCheckBoxStyleTest` reads them back.

## The shared part

The checks and their messages, the state pseudo-classes, the label and the help, and keeping the app's tooltip, accessible
text and accessible help moved out of `LadTextField` into `FieldSupport` (package-private), which both fields hold. A field
keeps its value, its edit and its commits, and tells `FieldSupport` what it found. `MessageDisplay` became an enum of its own.

## Open

- **Target size.** Modena's check box is 18 px tall: Abanico's accessibility check warns that a target is at least 24 by 24
  unless it has room around it. It warns for a plain `CheckBox` too. A taller box (padding) would set a Ladrillo check box
  apart from Modena's at rest; to decide when a person looks at it.
- **A `:timed-out` cue**, as for the text field, to try in the variants.
