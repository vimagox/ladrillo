# The third field: a choice of one item

Written with the first version, to be reviewed with it in the workbench.

## The need

A value that is one of a list: a speed, a channel, a sample rate, a profile. The list often comes from somewhere else and
changes while the screen is open (a device reports what it supports, a server sends a new list).

## Is it missing from JavaFX?

`ComboBox` has the choosing. What it lacks is what every Ladrillo field adds (checks, messages, a pending state,
`LadField`), and one fix that is the reason to use it even on its own: **a `ComboBox` changes its value behind the app's
back.** Remove the chosen item from its list and it picks another item; replace the list and its value becomes `null`
(seen on JavaFX 8 and 25 while building this; the "Items that change" variant shows it beside a `LadComboBox`). An app that
listens to the value takes that for a choice the person made, and a submitted value would be sent. A `LadComboBox` keeps
its value, shows it, and marks it invalid ("Not one of the choices") until it is among the items again or another item is
picked: "never change silently", for a list.

Built on `ComboBox`, not `ChoiceBox`: `ChoiceBox` has no cell factory, no prompt text, no way to show a value that is not
among its items, and weaker accessibility. One choice field is enough.

## The design

- `LadComboBox<T> extends ComboBox<T> implements LadField<T>`. Its value is the `ComboBox`'s own (`valueProperty()` is
  final there, and is the `LadField` value). `of(value, items...)` and `of(value, converter, items)` make one.
- **A pick is a commit**, as for the check box: no edit, `edited` stays false, `commit()` and `revert()` do nothing.
- **The selection model is the field's.** Every call on it (the list's pick, the arrow keys, code) is checked before it can
  change the value. A call that moves the selection to the value goes on; a pick goes on as a `ComboBox`'s would, or, with a
  commit handler, goes to the handler and the value stays; a call made while the items change is refused, and the selection
  is then moved back to the value (or to none, when the value is not among the items).
- **Telling an items change from a pick.** Both come the same way: the popup's `ListView` moves its selection and the skin
  passes it on. So the field brackets every change of the items, and every change of the list: an opening listener that is
  an invalidation listener added before the skin's (JavaFX tells every invalidation listener before any change listener, in
  the order they were added), and a closing listener that is a change listener, moved after every other whenever the skin
  or the list changes. Every call between them comes from the change. Found by probing the platform on JavaFX 8 and 25; the
  tests change the items with a skin in place, since the skin is what moves the selection.
- **The model it replaces.** On OpenJFX 17 and 21 the `ComboBox`'s own selection model goes on following the list after
  the field's replaces it: it selects the value in each new list, and when that item is then removed or replaced, it sets
  the value itself (to `null`), past the field's model. Found by CI on those versions, not on 8 or 25. The field keeps that
  model with nothing selected after each new list, and it then does nothing. A test runs on another OpenJFX than the
  JDK's with `-Pladrillo.openjfx=21.0.13`.
- **Pending**: the combo box's own button cell shows the pick (or the prompt text for none) while the handler waits; the
  list closes and does not open, no key but Tab gets through, and no call on the selection picks. When the wait is over it
  shows the value. An app that sets its own `buttonCell` keeps it, and shows the value while pending.
- **Not editable.** Typed text that stands for a value is `LadTextField`'s job; an editable combo box would need both, and
  waits for a need.
- **The look** is Modena's combo box at rest. Modena draws it from looked-up colours on the control itself
  (`-fx-outer-border`, `-fx-body-color`), which the states change: `:invalid` the error border and tint, `:warning` the
  warning border, `:pending` the pending fill and the wait cursor. `LadComboBoxStyleTest` reads them back.

## Open

- While pending, the popup's list may still show the pick selected until it is opened again; it is closed and cannot open
  while pending, and is moved back to the value when the wait is over.
- A list that changes while the field is pending: the pick stays the request; the answer decides the value.
