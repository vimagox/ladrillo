# Windows, diagnostics and the status pill

Built: `WindowGeometry` and `LadWindowFrame` in `co.vimagox.ladrillo.window`; `PulseWatch`, `LadPulseMonitor` and
`LadHeapMonitor` in `co.vimagox.ladrillo.diagnostics`; `LadStatusPill` in `co.vimagox.ladrillo.pane`.

## `WindowGeometry`

**The need.** Every window that should open where it was writes the same code, and the same mistakes: a place saved on
a screen that is no longer plugged in; a window larger than the screen it now opens on; a title bar above the top of
the screen, so the window cannot be moved; the size lost after a maximized run; a write on every pixel of a drag.

**Not in JavaFX.** Nothing: a stage has a place and a size, and nothing keeps them.

**The design.** `fit(saved, screens)` is the rule, a pure function tested without a screen: the saved place is used
only if at least 100 pixels of its 40-pixel title band are on one screen and its top is on that screen; it is then made
no larger than that screen's usable area (never smaller than 200 each way) and moved in if it hangs out; otherwise
`null`, and the window opens at its default. `remember(stage, store, name)` puts a stage back before it shows and keeps
it there: writes come 300 ms after the last change, and on hiding; while maximized it keeps the size from before, so
un-maximizing gives back the size the person chose. It writes to a `StateStore`, so the app picks where it is kept.
`fitToScreen(stage, margin)` places a new window, with no saved place, inside its owner's screen.

**Decided.** Text, `x,y,width,height,maximized`, so a saved place can be read and fixed by hand.

## `LadWindowFrame`

**The need.** An undecorated window (a splash screen, a small tool window) that looks like a card: rounded corners, a
thin border that a coloured header does not paint over, a shadow; moved by a header, resized by its edges; and the same
code where transparent windows are not supported.

**Not in JavaFX.** `StageStyle.TRANSPARENT` gives a window with nothing: no shape, no shadow, no move, no resize, and on
some platforms no transparency.

**The design.** `LadWindowFrame.install(stage, content)` before the stage shows: the style, a scene with a transparent
fill, and the frame as the root. The frame is a surface (fill and shadow), the content clipped to the rounded card, and
an edge (the border) above both, so the border is always seen. The shadow's margin is the frame's padding, in CSS, more
below than above, as a shadow falls. `getMoveHandles()` are dragged to move; a double click on one maximizes or restores
a resizable stage; the card's edges resize it. Maximized, or where transparency is missing (`:unsupported`), no margin,
no radius and no shadow. `-lad-window-radius` and `-lad-window-border` for a theme. The window fades in through `Motion`.

**Left out.** Close, minimize and maximize buttons: each app draws its own header; a frame that drew them would be
undone by every app.

## `PulseWatch`, `LadPulseMonitor` and `LadHeapMonitor`

**The need.** A small, always-visible sign that the UI thread keeps up, and of memory: the gap between frames, the
largest seen, a count of stalls; and, while the UI thread is blocked, a report of where it is, taken from outside.

**Not in JavaFX.** `AnimationTimer` gives the frames; all the rest is written by each app.

**The design.** `PulseWatch` is the model, with no UI: `gap`, `maxGap`, `stallCount` and `level` (OK; SLOW above 50 ms;
STALLED above 200 ms), `start`, `stop`, `reset`. `onStall(handler)` adds a daemon watchdog that reports each stall once
with the UI thread's stack, on its own thread; Ladrillo logs nothing itself. `LadPulseMonitor` is a status pill over a
watch: green, amber, red, the last gap, the largest and the count in its tooltip. It freezes while the UI thread is
blocked: that is the signal. `LadHeapMonitor` is a pill with the memory in use of the most, refreshed every five
seconds while in a scene, a warning above 85 %, and a click that asks the runtime to collect, off the UI thread.

**Decided.** A running watch makes JavaFX draw every frame, so a monitor made without a watch counts only while it is in
a scene.

## `LadStatusPill`

**The need.** One entry of a status bar, written the same way in each app: a coloured dot for a state, a word or two, a
count, and a click for more when there is more; a dot that pulses while busy and is still for those who asked for less
motion.

**Not in JavaFX.** A `Label` with a graphic: the states, the colours, the count and the focus behaviour are the app's.

**The design.** A flat `Button`, so a click and the keys come free, that is not a tab stop and reads as text until it
has an `onAction`. `status` (NEUTRAL, BUSY, GOOD, WARNING, ERROR) is a pseudo-class and the dot's colour; `pulse` follows
BUSY through `Motion.pulse`; `count` is a badge when above zero; `details` are the tooltip and the accessible help. A
screen reader hears the words, the status's word and the count. The colours are the notice bar's: `-lad-success`,
`-lad-warning`, `-lad-error`. The monitors are pills.

**Left out.** A pill that is also a menu: an `onAction` that opens one is enough.
