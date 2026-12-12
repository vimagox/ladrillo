# Using the overlays

The design is in [`design/overlays.md`](../design/overlays.md).

## `LadBusyOverlay`: a veil while work runs

```java
LadBusyOverlay overlay = new LadBusyOverlay(listView);     // or around a ScrollPane, so the spinner stays in view
overlay.busyProperty().bind(loadTask.runningProperty());   // your signal; the overlay never sets it
overlay.setMessage("Opening the file");                    // cleared when the work ends
overlay.setTimeout(Duration.seconds(30));
overlay.setOnTimeout(e -> notice.show("The file took too long to open."));
overlay.showingProperty().addListener(...);                // the veil's own signal: hold back other refreshes
```

Work shorter than 200 ms paints nothing (`showDelay`); `minimumShowTime` keeps the veil up a little once shown.

## `LadConfirmOverlay`: a question inside the window

```java
new LadConfirmOverlay()
        .title("Save the changes?")
        .message("Closing without saving loses them.")
        .primary("Save", card -> {
            if (save()) card.close(); else card.showError("The file could not be saved.");
        })
        .secondary("Cancel", null)
        .destructive("Don't save", LadConfirmOverlay::close)
        .show(root);
```

Ask only when there is something to lose:

```java
LadConfirmOverlay.ask(root, document::hasChanges, card, stage::close);
```

Style it with `-lad-scrim` and `-lad-danger` on `.lad-confirm-overlay`, and the classes `card`, `title`, `message`,
`error`, `primary`, `secondary`, `destructive`.

## `Motion`

`Motion.setEnabled(false)` makes every Ladrillo fade instant.
