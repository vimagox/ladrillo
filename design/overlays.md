# Overlays: a veil while work runs, a question inside the window

Built: `LadBusyOverlay` and `LadConfirmOverlay`, in `co.vimagox.ladrillo.overlay`; and `Motion`, the one switch for
motion, in `co.vimagox.ladrillo`.

## The need

**While work runs**, a part of a screen is out of date or about to change. The person must see that something runs and
must not click on what is about to change, but the screen should not flash empty, fast work should paint nothing, and a
spinner that just appeared should not vanish the next frame. Work that never answers must not block the screen for good.

**Before some actions**, a yes or no: closing with unsaved work, deleting, replacing. A new window for that can open on
another screen or behind the app, with a look of its own.

## Is it missing from JavaFX?

JavaFX has `ProgressIndicator` and `StackPane`, and nothing that puts a veil, a grace, a linger, input blocking and a
timeout together. `Dialog` and `Alert` always open a new window; there is no in-window modal, so an app builds the scrim,
the focus trap and the keys itself.

## The design

**`LadBusyOverlay`**, a `StackPane` with the content first:

- `busy` is the app's signal, bound by the app and never set by the overlay; `showing` is the veil's, after the grace
  (`showDelay`, 200 ms) and for at least `minimumShowTime` once up. Other parts of the app watch `showing` to hold back.
- The veil is Modena's background at 70 % opacity, so a dark theme gets a dark veil; it takes the clicks, keys stop at
  it, and the focus leaves the content while it is up and comes back after.
- `message` under the spinner, cleared when the work ends; `progress` for known work.
- `timeout`: the veil goes and `onTimeout` runs; `busy` stays the app's.
- It listens to `busy` only while in a scene, so a long-lived signal does not keep a discarded screen.

**`LadConfirmOverlay`**, shown over a host pane (a scene's root):

- Title, message, graphic (a warning or question glyph is included), optional content, and up to three buttons:
  `primary`, `secondary` (cancel) and `destructive` (alone at the left). The primary and destructive handlers decide when
  it closes (`close()`) or keep it up with `showError(...)`; cancel always closes.
- Keys: the focus starts on the primary; Enter presses the focused button or the primary; Escape and the scrim cancel;
  Tab goes round the card; no key reaches the app. The focus goes back on close.
- One card per host; the card stays above nodes added to the host while it is up.
- `ask(host, needed, card, action)` runs the action at once when there is nothing to ask, or after the card closes
  unless it was cancelled.

**`Motion`**: `Motion.setEnabled(false)` makes every fade and grow instant. The grace and the linger are timing, not
motion, and stay.

## Consistency with the rest

- Colours from the theme (`-fx-background`, `-fx-box-border`) and looked-up colours of their own (`-lad-scrim`,
  `-lad-danger`); the danger red is the fields' error red.
- Words: the busy overlay's accessible text is the message, or "Working" from `Words`. The card's words are the app's.
- Right to left mirrors the card's buttons.

## Decided while building

- JavaFX CSS cannot make a looked-up colour translucent, so the veil is a region of the background colour with its own
  opacity, under the spinner.
- The card moves back on top on the next turn: a list cannot be changed inside its own change event.
- Steps inside the card (a form after the question) are left to its `content`; the card does not animate its height.
- The destructive button keeps one place, at the left, on every system.
