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
