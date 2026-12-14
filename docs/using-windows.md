# Windows, diagnostics and the status pill

The design is in [`design/windows.md`](../design/windows.md).

## A window that opens where it was

```java
WindowGeometry.remember(stage, StateStore.preferences(MyApp.class), "main");
stage.show();
```

A new dialog with no saved place, inside its owner's screen:

```java
WindowGeometry.fitToScreen(dialog, 24);
```

## A splash while the app starts

```java
public void start(Stage primary) {
    LadSplash splash = new LadSplash("Kitchen", new ImageView(logo));
    splash.setVersion("2.1");
    splash.addStep("Reading recipes", progress -> recipes.load(progress));   // off the UI thread
    splash.addStep("Warming the oven", progress -> oven.connect());
    splash.setOnDone(() -> {                                                 // on the UI thread
        primary.setScene(mainScene);
        primary.show();
    });
    splash.setOnFailed(error -> Platform.exit());
    splash.show();
}
```

`setShowSteps(true)` lists every step with a mark. A step that throws stops the start; the splash says which and why,
and offers to copy the details. With `SplashScreen-Image` in the jar's manifest, `setClosesImageSplash(true)` closes the
JVM's picture once this window is up.

## A frameless window

```java
LadWindowFrame frame = LadWindowFrame.install(stage, content);
frame.getMoveHandles().add(header);
stage.show();
```

A theme changes the corners and the border:

```css
.lad-window-frame { -lad-window-radius: 6; -lad-window-border: #455A64; }
```

## A status bar

```java
LadStatusPill sync = new LadStatusPill("Sync", LadStatusPill.Status.BUSY);
sync.setDetails("Sending 3 changes.");
LadStatusPill messages = new LadStatusPill("Messages", LadStatusPill.Status.NEUTRAL);
messages.countProperty().bind(inbox.unreadProperty());
messages.setOnAction(e -> showInbox());

LadPulseMonitor pulse = new LadPulseMonitor();          // counts while it is in a scene
LadHeapMonitor heap = new LadHeapMonitor();
heap.setCollectOnClick(true);
statusBar.getChildren().addAll(sync, messages, spacer, pulse, heap);
```

A watch of the app's own, with a report of each stall:

```java
PulseWatch watch = new PulseWatch();
watch.onStall(stall -> log.warning(stall.toString()));  // on the watchdog's thread
watch.start();
statusBar.getChildren().add(new LadPulseMonitor(watch));
```

A line of the last minute beside each monitor:

```java
statusBar.getChildren().addAll(pulse, new LadSparkline(watch.getHistory()),
        heap, new LadSparkline(heap.getHistory()));
```

## A diagnostic report

```java
DiagnosticReport.collect()                      // on the UI thread, to have the screens and the windows
        .add(watch)                             // a pulse watch's gaps and stalls
        .add("Kitchen", "Recipes: " + recipes.size())
        .copyToClipboard();
```

Java and JavaFX, the system, the screens and their scale, memory and the collectors, the windows and their nodes; no
user name, home folder or paths. `SceneCensus.take().getNodeCount()` alone, to watch for nodes that are never let go
(JavaFX 9 and later; on 8, `SceneCensus.of(windows)`).

## The look

At rest, each takes Modena's colours (the background, the box border, the accent, the text colours). `WindowGeometry`
and `DiagnosticReport` draw nothing.

### `LadWindowFrame`

| Style class | What it is |
|---|---|
| `lad-window-frame` | the frame: a margin for the shadow around the window |
| `surface` | the window's fill and its shadow |
| `edge` | the border, drawn above the content |

| Pseudo-class | When | Look |
|---|---|---|
| `:window-focused` | the window has the focus | a deeper shadow |
| `:maximized` | the window is maximized | no margin, square corners, no shadow |
| `:unsupported` | the system cannot draw transparent windows | as maximized |

`-lad-window-radius` (the corners, 10 by default) and `-lad-window-border` (the border's colour) go on
`.lad-window-frame`, as above.

### `LadSplash`

| Style class | What it is |
|---|---|
| `lad-splash` | the splash; its parts in a `content` box |
| `picture`, `title`, `version` | the app's picture, name and version |
| `status` | the line saying what runs now, or what failed |
| `steps` | the list of steps, with `setShowSteps(true)` |
| `step` | one step's row: a `mark` and its name |
| `failure` | the buttons shown after a failure: `copy` and `close` |

| Pseudo-class | When | Look |
|---|---|---|
| `:running` | on the splash while the steps run; on the step that runs | the step's mark in the accent |
| `:done` | on the splash when every step is done; on each step done | the step's mark a check |
| `:failed` | on the splash when a step failed; on that step | the status and the step in the error colour, its mark a cross |

A step with none of these is waiting: a ring and a faint name.

```css
.lad-splash {
    -lad-success: #2E7D32;      /* a done step's check */
    -lad-error: #C62828;        /* a failure's text and cross */
}
```

### `LadStatusPill`, `LadPulseMonitor` and `LadHeapMonitor`

| Style class | What it is |
|---|---|
| `lad-status-pill` | the pill, flat; the monitors are pills too |
| `lad-pulse-monitor` | the pulse monitor |
| `lad-heap-monitor` | the memory monitor |
| `dot` | the dot, coloured by the status |
| `text` | the words |
| `badge` | the count, shown above zero |

| Pseudo-class | When | Look |
|---|---|---|
| `:neutral` | nothing to say; a pulse monitor not watching; memory below the mark | a grey dot |
| `:busy` | at work; a memory monitor collecting | the accent's dot, pulsing |
| `:good` | all is well; a pulse monitor watching, pulses on time | the success dot |
| `:warning` | something to watch; slow pulses; memory at the mark | the warning dot |
| `:error` | something failed; a stall | the error dot |
| `:clickable` | it has an `onAction` | the hand cursor, a fill on hover and when pressed |
| `:high` | on a memory monitor, while the memory in use is at `highAt` or above | none of its own: the warning dot |

```css
.lad-status-pill {
    -lad-success: #2E7D32;      /* the good dot */
    -lad-warning: #B26A00;      /* the warning dot */
    -lad-error: #C62828;        /* the error dot and the badge */
    -lad-pill-neutral: #8A8A8A; /* the neutral dot */
}
```
