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

Style it with `-lad-scrim`, `-lad-danger` and `-lad-warning` on `.lad-confirm-overlay`, and the classes `card`, `title`, `message`,
`error`, `primary`, `secondary`, `destructive`.

## The look

Both take Modena's colours, so a dark theme gets a dark veil and a dark card.

### `LadBusyOverlay`

| Style class | What it is |
|---|---|
| `lad-busy-overlay` | the overlay around the content |
| `.busy-layer` | the layer over the content, with the wait cursor |
| `.veil` | its fill: `-fx-background` at 70 % opacity |
| `.busy-box` | the spinner (`.progress-indicator`, 2.6em) and the `.message` under it |
| `.message` | the message: a label's colour, wrapped, at most 26em wide |

| Pseudo-class | When | Look |
|---|---|---|
| `:showing` | the veil is up | none of its own: the layer shows |

### `LadConfirmOverlay`

| Style class | What it is |
|---|---|
| `lad-confirm-overlay` | the overlay over the host |
| `.scrim` | the dim fill behind the card, `-lad-scrim` |
| `.card` | the card: Modena's background, a border, round corners and a shadow |
| `.head` | the graphic and the title |
| `.graphic` | the box of the graphic |
| `.title` | the title, larger and bold |
| `.message` | the message |
| `.error` | the line `showError` sets, in `-lad-danger` |
| `.buttons` | the row of buttons |
| `.primary`, `.secondary`, `.destructive` | the buttons; the destructive one's text in `-lad-danger` |
| `.alert-glyph`, `.question-glyph` | the glyphs `alertGlyph()` and `questionGlyph()` give: `-lad-warning`, and the accent |

| Pseudo-class | When | Look |
|---|---|---|
| `:error` (on `.card`) | an error line is shown | none of its own: the line shows |

The colours are set with a rule on `.lad-confirm-overlay`:

```css
.lad-confirm-overlay {
    -lad-scrim: rgba(0, 0, 0, 0.35);  /* the scrim */
    -lad-danger: #C62828;             /* the error line and the destructive button's text */
    -lad-warning: #B26A00;            /* the alert glyph */
}
```

## `Motion`

`Motion.setEnabled(false)` makes every Ladrillo fade instant.
