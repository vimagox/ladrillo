# Windows, diagnostics and the status pill

Built: `WindowGeometry`, `LadWindowFrame` and `LadSplash` in `co.vimagox.ladrillo.window`; `PulseWatch`,
`LadPulseMonitor`, `LadHeapMonitor`, `SceneCensus` and `DiagnosticReport` in `co.vimagox.ladrillo.diagnostics`;
`LadStatusPill` in `co.vimagox.ladrillo.pane`.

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

## `LadSplash`

**The need.** An app that takes a few seconds to start shows something at once: its logo, name and version, what it is
doing and how far it has got. Each app writes it again: the work off the UI thread, progress across several steps, a
minimum time so a quick start does not flash, a fade into the main window, and, the part most get wrong, a failed start
that says why instead of a splash that stays forever or a window that never comes.

**Not in JavaFX.** Two halves. The JVM's `-splash:` (in the jar's manifest) shows a picture before JavaFX is up, the
fastest there is, but only a picture, and it must be closed. JavaFX's `Preloader` needs a launcher of its own and fits
badly with `Application.launch`.

**The design.** A region (the picture, the name, the version, the status, a bar; the steps listed with a mark each when
asked) and `addStep(name, work)`: each step's work runs on one thread of the splash's, in order, and may report how far
it has got. The bar is the steps done plus the current one's share; a single step that does not report leaves the bar
unknown. `show()` puts it in a `LadWindowFrame` of its own, centred, and starts; `start()` is for an app that places it
itself. When the steps are done and `minimumTime` (a second) has passed, it fades (through `Motion`), closes, and calls
`onDone` on the UI thread. A step that throws stops the start: the status says which step and why, in red, with Copy
details (the error and a `DiagnosticReport`) and Close, which calls `onFailed`. `closeImageSplash()` closes the
`-splash:` picture, through reflection so a runtime without the desktop module still runs; `setClosesImageSplash(true)`
does it once the splash's window is up.

**Decided.** Steps, not a `Task`: a start is a list of things with names, and the names are what the person reads. No
cancel: a start that cannot finish fails.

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

**Added: the collectors and a history.** `LadHeapMonitor`'s tooltip counts the collections the runtime has made and the
time they took, read from `java.lang.management` through reflection, so a runtime made without that module reads
nothing and still runs. `PulseWatch.getHistory()` keeps the largest gap of each of the last 60 seconds, and
`LadHeapMonitor.getHistory()` the last 60 readings, for a `LadSparkline` beside each: a slow climb shows.

## `SceneCensus` and `DiagnosticReport`

**The need.** The JavaFX signs of a leak are windows that stay and nodes that grow as the person opens and closes the
same view; a profiler shows objects, not windows and scene graphs. And a bug report needs the same facts each time:
the Java and JavaFX versions, the system, the screens and their scale, memory, the collectors, the UI thread's stalls.

**Not in JavaFX.** `Window.getWindows()`, from JavaFX 9.

**The design.** `SceneCensus.take()` counts each window's nodes, the parts of controls' skins included; on JavaFX 8,
which cannot list windows, it says it is not complete, and `SceneCensus.of(windows)` counts the windows the app gives.
`DiagnosticReport.collect()` is the report as sections of lines; `add(section, text)` adds the app's own,
`add(watch)` a pulse watch's gaps and stalls; `toString()` is the text, `copyToClipboard()` puts it there. It holds
nothing about the person: no user name, no home folder, no paths.

**Left out.** Heap dumps, allocation and profiling: Java Flight Recorder, Mission Control and VisualVM do them, and
better. Ladrillo shows what an app shows its users and support; the tools are for the developer.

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
