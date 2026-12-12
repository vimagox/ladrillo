# Using the buttons

The design is in [`design/buttons.md`](../design/buttons.md).

## Work that takes time

```java
LadButton fetch = LadButton.of("Fetch")
        .busyText("Fetching")
        .doneText("Fetched")
        .widthFor("Fetching", "Fetched")            // the row does not move
        .action(() -> service.fetch())              // off the UI thread
        .onDone(rows -> table.getItems().setAll(rows))
        .onFailed(error -> notice.show(Kind.ERROR, error.getMessage()));
```

While the work runs the button is busy, not disabled: a second press does nothing (or cancels, with
`setCancellable(true)`), and it always comes back. Ask first with `.confirm("Delete the list?")`.

## Kinds, attention, icons

```java
LadButton.of("Save").kind(ButtonKind.PRIMARY);
LadButton.of("Delete").kind(ButtonKind.DESTRUCTIVE);      // also QUIET and LINK
update.attentionProperty().bind(settings.changedProperty());
LadButton.icon(zoomGlyph, "Zoom in");                     // the name is its tooltip and accessible text
LadButton.sameWidth(ok, cancel);
```

Restyle with `-lad-danger` and `-lad-attention` on `.lad-button`.

## Toggles with two texts

```java
LadToggleButton lock = new LadToggleButton("Lock", "Unlock");
LadToggleButton panel = LadToggleButton.icon(panelGlyph, "Show the panel", "Hide the panel");
```
