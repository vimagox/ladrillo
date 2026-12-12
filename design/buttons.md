# Buttons tied to their work

Built: `LadButton`, `LadToggleButton` and `ButtonKind`, in `co.vimagox.ladrillo.button`.

## The need

Most buttons start work that takes time: fetch, save, send, export. Around each, an app writes the same lines: disable
the button, maybe change its text, start the work off the UI thread, come back to the UI thread, enable the button again,
and, too often, not when the work fails. A double click starts the work twice. Disabled for "busy" looks the same as
"not available". A text change moves the row. A toggle has one text for both states; an icon-only button has no name.

## Is it missing from JavaFX?

`Button` has an action and nothing about the work it starts; `Task` and `Service` carry state, progress and cancel, but
nothing ties them to a button. `disable` is the only busy state, and it fades. Modena has one kind, the default button.
A toggle button has one text. A button's width follows its text.

## The design

**`LadButton extends Button`**; everything is off until used, and a plain `onAction` still works.

- `action(callable)` or `task(supplier of tasks)`: a press runs it on an executor (the app's, or a small shared pool of
  daemon threads). `onDone` and `onFailed` run on the UI thread.
- `state`: `IDLE`, `BUSY`, `DONE`, `FAILED`, each a pseudo-class. Busy is not disabled: not faded, the wait cursor, a
  spinner in place of the graphic, `busyText` if set, and a second press does nothing, or cancels when `cancellable`.
- The button always comes back: after the work ends, fails or is cancelled. `doneText` shows for `doneTime` (1.5 s);
  a failure stays, its message in the tooltip, until the next press.
- `confirm(question)`: asks first in a `LadConfirmOverlay` over the window; a destructive button's answer is destructive.
- `kind`: `DEFAULT`, `PRIMARY` (Modena's default button colour), `QUIET` (flat until pointed at), `LINK`, `DESTRUCTIVE`
  (`-fx-base: -lad-danger`, so Modena works out the rest).
- `attention`: a dot in `-lad-attention` and `:attention`, for "something to apply".
- `LadButton.icon(glyph, name)`: the name is required; it is the tooltip and the accessible text.
- `widthFor(texts...)`: as wide as the widest text it will show; `LadButton.sameWidth(buttons...)`: one width for a row.

**`LadToggleButton extends ToggleButton`**: a text, a graphic and an accessible name for each state ("Lock" and
"Unlock"; "Show the panel" and "Hide the panel"), as wide as its wider state; the same kinds, dot and icon form.

## Consistency with the rest

- Words: "Cancel", "Yes", and the busy and failed words a screen reader hears, from `Words`.
- Colours from Modena's (`-fx-default-button`, `-fx-accent`) and `-lad-danger`, the fields' red. A link is the accent,
  darker than Modena's hyperlink, so it reads at 4.5:1.
- The spinner, the done feedback and the confirmation's fade follow `Motion` where they move.

## Left for later

The thin progress line along the bottom edge, the two-line button with a hint and a shortcut chip, and the pulse.
