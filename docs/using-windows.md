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
