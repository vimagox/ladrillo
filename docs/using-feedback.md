# Using the notice bar and the operation status

The design is in [`design/feedback.md`](../design/feedback.md).

## `LadNoticeBar`: a message at the top of a pane

```java
LadNoticeBar notice = new LadNoticeBar();
VBox page = new VBox(notice, list);                    // hidden, it takes no room

Hyperlink undo = new Hyperlink("Undo");
undo.setOnAction(e -> restore());
notice.setAutoHide(Duration.seconds(5));               // stops while pointed at or focused
notice.show(Kind.INFO, "The list was cleared.", undo); // the action closes it too
```

Kinds: `INFO`, `SUCCESS`, `WARNING`, `ERROR`. Restyle a kind:

```css
.lad-notice-bar { -lad-warning: #FFF8E1; -lad-warning-edge: #8D6E00; }
```

## `LadOperationStatus`: how a job went

```java
LadOperationStatus status = new LadOperationStatus();
HBox row = new HBox(8, saveButton, status);

saveButton.setOnAction(e -> {
    Task<Void> save = ...;
    status.watch(save);                                 // spinner, then "done" that goes, or "failed" that stays
    executor.submit(save);
});
```

Or by hand: `status.working("Saving")`, `status.done("Saved")`, `status.failed("Could not save", details)`.

## The look

Each takes Modena's colours for its text and buttons, and its own for the kinds and the outcomes.

### `LadNoticeBar`

A pale fill with a coloured edge at the start, both by kind. The text is dark or light by the fill, so a dark theme that
sets the fills gets readable text.

| Style class | What it is |
|---|---|
| `lad-notice-bar` | the bar |
| `.glyph` | the kind's glyph, in the edge colour |
| `.text` | the message |
| `.actions` | the box of actions |
| `.close` | the close button: flat, the fill a little darker on hover |
| `.close-glyph` | the cross in it |

| Pseudo-class | When | Look |
|---|---|---|
| `:info` | `Kind.INFO`, the default | `-lad-info`, `-lad-info-edge` |
| `:success` | `Kind.SUCCESS` | `-lad-success`, `-lad-success-edge` |
| `:warning` | `Kind.WARNING` | `-lad-warning`, `-lad-warning-edge` |
| `:error` | `Kind.ERROR` | `-lad-error`, `-lad-error-edge` |

The colours are set with a rule on `.lad-notice-bar`:

```css
.lad-notice-bar {
    -lad-info: #E5F3FB;           /* each kind's fill */
    -lad-info-edge: #0B76A8;      /* each kind's edge and glyph */
    -lad-success: #E6F4EA;
    -lad-success-edge: #2E7D32;
    -lad-warning: #FFF4E0;
    -lad-warning-edge: #B26A00;
    -lad-error: #FCEDED;
    -lad-error-edge: #C62828;
}
```

### `LadOperationStatus`

| Style class | What it is |
|---|---|
| `lad-operation-status` | the line |
| `.mark` | the mark: a spinner (`.progress-indicator`), a `.check` or an `.alert` |
| `.text` | the words, in a label's colour |

| Pseudo-class | When | Look |
|---|---|---|
| `:working` | a job runs (shown after `showDelay`, 200 ms) | the spinner |
| `:done` | the job ended, for `doneTime` (2 s), then fades | the check, in `-lad-success` |
| `:failed` | the job failed, or ran past `timeout`; it stays | the alert and the words in `-lad-error` |

The colours are set with a rule on `.lad-operation-status`:

```css
.lad-operation-status {
    -lad-success: #2E7D32;   /* the check */
    -lad-error: #C62828;     /* the alert and the words when failed */
}
```
