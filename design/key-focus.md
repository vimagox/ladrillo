# A focus ring only for the keyboard

Built: `KeyFocus` and `key-focus.css`, in `co.vimagox.ladrillo`.

## The need

A person using the keyboard must see where the focus is. A person who clicks does not need a ring around what they just
clicked: after every click, icon buttons, toggles and tabs look selected when they are not. Screens then turn the ring off
by hand, or take controls out of the tab order, and keyboard users lose it.

## Is it missing from JavaFX?

JavaFX 8 has only `:focused`, on whatever the focus came from, and Modena draws its ring on it. JavaFX 19 added
`:focus-visible`, which Modena does not use, and which is not on the older versions Ladrillo supports. JavaFX CSS has no
`:not()`, so "focused, but not from the keyboard" cannot be written in a stylesheet.

## The design

`KeyFocus.install(scene)`, once per scene; no UI.

- The focus owner has `:key-focus` when the last input was a key press. Filters on the scene note it: a key press sets
  it, a mouse press or a touch clears it, and the focus owner is marked when it changes.
- A key pressed while the focus stays (a click on a button, then an arrow key) marks the focused node too.
- Focus moved by code follows the last input.
- A text input (a text field, an editable combo box or spinner) has it whenever it is focused: it is typed in, so the
  keyboard is next. This is what browsers do too.
- `uninstall(scene)` takes it off; installing twice does nothing.

`key-focus.css`, optional, for an app's plain controls: Modena draws a focused control's ring in place of its border, so
the stylesheet sets the ring to the border's colour (`-fx-outer-border`), and to the focus colour (`-lad-focus-color`, by
default Modena's) on `:key-focus`. An app that wants Modena's ring on every focus leaves it out.

## Decided while building

- The ring is not made transparent: that left a clicked button with no border at all.
- `:focus-visible` on JavaFX 19 and later is left as JavaFX sets it; `:key-focus` is the same on every version.
- A mouse press on something that cannot take the focus clears the keyboard state, but leaves the ring on the focused node
  until the focus moves, as browsers do.
