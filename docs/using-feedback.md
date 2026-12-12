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
