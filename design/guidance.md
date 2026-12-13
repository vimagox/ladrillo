# What to do next: the hint and the coach mark

Built: `LadHint` (in `.display`) and `LadCoachMark` (in `.overlay`).

## `LadHint`

**The need.** A line under an action that says what it will do, or in an empty list what to do instead: written as a
`Label` with its own style class in three places of one app, with three looks, each hidden and unmanaged by hand when empty.

**The design.** A `Label`: smaller and fainter than the text around it (still 4.5:1), wrapping, and taking no room while
its text is empty. It has no stylesheet of its own, so whatever it sits in can style it; its size and faintness are set
in code and give way to an app's CSS. Style class `lad-hint`.

## `LadCoachMark`

**The need.** Pointing at one control to say "start here" or "this is new", with an arrow, attached to the control as the
window resizes, dismissed by the person, not blocking the rest.

**Not in JavaFX.** `Tooltip` shows on hover only, with no arrow and no dismiss. ControlsFX's `PopOver` is a dependency, in
a window of its own.

**The design.** `show(target, text)` draws a card in the scene's root (or `show(host, target, text)` in a pane that fills
the window), on the side asked for (`side`, below by default) or the opposite one when there is no room, with an arrow
toward the control's centre. It follows the control, hides while the control is hidden, and goes when it leaves the
scene. The close button, Escape, or using the control (`dismissOnTargetAction`) dismiss it; `onDismiss` runs once, so
the app can remember it was seen. While it shows, the control's accessible help is its text. Its edge and arrow are
`-lad-coach-mark-edge`, the accent by default. It appears through `Motion`.

**Left out.** Tours of many steps (a list and the app's settings), and a cut-out scrim around the control.

**Decided.** In the scene, not a pop-up: it moves with the window, at the cost of staying inside it.
