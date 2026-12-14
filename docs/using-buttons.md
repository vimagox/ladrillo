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

## The look

At rest, a button looks exactly like Modena's `Button` or `ToggleButton`. A kind is a style class beside the button's
own, and each takes Modena's colours.

| Style class | What it is |
|---|---|
| `lad-button`, `lad-toggle-button` | the button |
| `primary` | `ButtonKind.PRIMARY`: the default button's colour |
| `destructive` | `ButtonKind.DESTRUCTIVE`: drawn on `-lad-danger` |
| `quiet` | `ButtonKind.QUIET`: flat until hovered or focused (or selected, for a toggle) |
| `link` | `ButtonKind.LINK`: the accent, darker, underlined on hover, no box |
| `icon-only` | made by `icon(...)`: square padding around the glyph |
| `.attention-dot` | the dot at the top end corner, shown while `attention` is on |
| `.busy-spinner` | the spinner a `LadButton` shows while busy, 1em square |

| Pseudo-class | When | Look |
|---|---|---|
| `:busy` | a `LadButton`'s work runs | the wait cursor, the busy text and the spinner; not faded |
| `:done` | the work ended, for `doneTime` (1.5 s) | the done text, if set |
| `:failed` | the work failed, until the next press | the failure in the tooltip |
| `:attention` | `attention` is on | the dot |

`:done`, `:failed` and `:attention` have no rule of their own: they are there for an app's stylesheet. The colours are
looked-up colours, set with a rule on `.lad-button` or `.lad-toggle-button`:

```css
.lad-button, .lad-toggle-button {
    -lad-danger: #C62828;        /* a destructive button's base */
    -lad-attention: -fx-accent;  /* the attention dot */
}
```
