# Feedback: a notice at the top of a pane, the outcome beside a button

Built: `LadNoticeBar`, `Kind` and `LadOperationStatus`, in `co.vimagox.ladrillo.pane`.

## The need

Some things are worth saying without stopping the person: a list was cleared (with a way back), a file was saved
somewhere, a setting could not be read. A dialog is too much, a status bar too far. And many actions run for a moment
and then succeed or fail: save, send, export. Next to the button pressed, the person needs to see that it runs, that it
worked, or that it did not; most apps show nothing, or a "Done" that stays forever.

## Is it missing from JavaFX?

JavaFX has nothing of the kind: a `Label` in an `HBox` is the usual start. `ProgressIndicator` and `Worker` give a
spinner and a state, but nothing turns a finished job into a short "done" that goes, keeps a failure in view with its
details, or keeps a fast job from flashing a spinner.

## The design

**`LadNoticeBar`**, placed by the app, usually at the top of a pane:

- `show(kind, text, actions...)`; one notice at a time, the next replaces it; hidden, it takes no room.
- `Kind`: `INFO`, `SUCCESS`, `WARNING`, `ERROR`, each a pseudo-class and a glyph.
- One line, cut with the whole on hover (a `LadInfoLabel`), or `wrap`.
- Closed by its button, Escape while the focus is in it, an action (`closeOnAction`, on by default) or `autoHide`, a time
  that stops while the pointer is over it or the focus in it. `onClose` runs each way.
- It opens and closes by growing from no height, through `Motion`.
- Colours per kind: `-lad-info`, `-lad-success`, `-lad-warning`, `-lad-error` (the fill) and `-lad-...-edge` (the edge at
  the start and the glyph); the warning and error colours are the fields'. The text is dark or light by the fill
  (`ladder`), so a dark fill gets light text.
- A screen reader reads "Warning: ...", the kind in `Words`.

**`LadOperationStatus`**, one line beside a button:

- `working(text)`, `done(text)`, `failed(text, details)`, `clear()`; or `watch(task)`, which follows a `Task` or
  `Service`: running, succeeded, failed (with the exception's message as details), cancelled; its message and progress.
- The spinner shows only after `showDelay` (200 ms): a fast job shows only its result.
- Done goes after `doneTime` (2 s), fading through `Motion`; failed stays, with its details in a tooltip, and Ctrl/Cmd+C
  or the context menu copies them.
- `timeout`: working too long turns to failed, "This took too long" from `Words`.
- Idle keeps its room so nothing moves, unless `collapseWhenIdle`.
- Its timers stop when it leaves the scene.

## Not in it

A queue of notices, corner popups, an empty-state panel; a list of running jobs, a window's status bar.

## Decided while building

- The success and error colours are a green and the fields' red, never the brick colours of the brand.
- The bar's grow is done by scaling its preferred height under a clip, so it works in any parent.
