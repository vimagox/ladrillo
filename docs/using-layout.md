# Layout

The design is in [`design/layout.md`](../design/layout.md) and [`design/guidance.md`](../design/guidance.md).

## `ScrollFades`

```java
ScrollPane page = ScrollFades.fit(new ScrollPane(content));   // fit to width, no horizontal bar
root.setCenter(new ScrollFades(page));                        // fades where there is more
ScrollFades.quiet(list);                                      // slim, quiet bars on one control
scene.getStylesheets().add(ScrollFades.QUIET_STYLESHEET);     // ... or on a scene, with the style class
```

## `LadCardGrid` and `LadCard`

```java
LadCardGrid grid = new LadCardGrid();
grid.setMinColumnWidth(220);
grid.setSelectionMode(LadCardGrid.SelectionMode.SINGLE);
grid.getChildren().add(new LadCard("Country loaf", "Ready tomorrow", new Label("Flour, water, salt.")));
grid.selectedCardProperty().addListener((o, was, card) -> open(card));
```

## `LadSidebar`

```java
LadSidebar side = new LadSidebar(list);
side.setResizable(true);
side.remember(StateStore.preferences(Preferences.userRoot().node("my-app")), "recipes");
frame.setLeft(side);
topBar.getChildren().add(0, new LadSidebarToggle(side));
side.installShortcut(scene, new KeyCodeCombination(KeyCode.B, KeyCombination.SHORTCUT_DOWN));
```

## `LadHint` and `LadCoachMark`

```java
VBox box = new VBox(send, new LadHint("Sends a copy to everyone on the list."));
new LadCoachMark().show(newListButton, "Start here: make your first list.");
```

## The look

At rest, each takes Modena's colours (the background, the box border, the accent, the text colours), so a theme that
sets them reaches these too.

### `ScrollFades`

| Style class | What it is |
|---|---|
| `lad-scroll-fades` | the pane around the scroll pane |
| `lad-scroll-fade` | a fade, with `top` or `bottom` |
| `lad-quiet-scroll` | a control with quiet scroll bars: no track, no arrows, a thin rounded thumb |

| Pseudo-class | When | Look |
|---|---|---|
| `:more-above` | on the scroll pane, while it is scrolled down from its top | the top fade shows |
| `:more-below` | on the scroll pane, until it is scrolled to its end | the bottom fade shows |

```css
.lad-scroll-fades {
    -lad-fade-color: #FAF7F2;         /* what the fades start from: the background behind the content */
}
.lad-quiet-scroll {
    -lad-quiet-thumb: #00000047;      /* the thumb */
    -lad-quiet-thumb-hover: #00000073;
    -lad-quiet-thumb-pressed: #00000099;
}
```

### `LadCardGrid` and `LadCard`

| Style class | What it is |
|---|---|
| `lad-card-grid` | the grid |
| `lad-card` | a card: a surface with an edge |
| `lad-card-title`, `lad-card-subtitle` | the title (bold) and the line under it (fainter) |
| `lad-card-content`, `lad-card-footer` | the body and the footer |

| Pseudo-class | When | Look |
|---|---|---|
| `:selectable` | on every card, while the grid has a selection mode | the hand cursor, a darker edge on hover |
| `:selected` | on a chosen card | a thicker edge in the accent |
| `:key-focus` | on the focused card, after a key press, once `KeyFocus.install(scene)` runs | the focus ring |

The grid gives any card these pseudo-classes; only a `LadCard` has a look for them.

```css
.lad-card {
    -lad-card-background: #FFFFFF;    /* the surface */
    -lad-card-edge: #C8C8C8;          /* the edge at rest */
}
```

### `LadSidebar`

| Style class | What it is |
|---|---|
| `lad-sidebar` | the panel, with an edge on its inner side |
| `lad-sidebar-handle` | the handle on the inner edge, when it is resizable; the accent on hover and while dragged |
| `lad-sidebar-toggle` | the toggle button, with its `glyph` in the button's text colour |

| Pseudo-class | When | Look |
|---|---|---|
| `:left` | the panel is on the left | the edge on its right |
| `:right` | the panel is on the right | the edge on its left |
| `:open` | open, or opening | none of its own |
| `:moving` | while it slides | none of its own |

### `LadHint` and `LadCoachMark`

| Style class | What it is |
|---|---|
| `lad-hint` | the hint: `0.92em` of the text around it, at opacity 0.8 |
| `lad-coach-mark` | the coach mark |
| `card` | its card, with an edge and a shadow |
| `text` | the message |
| `close` | the close button, with its `close-glyph` |
| `arrow` | the arrow toward the control |

```css
.lad-coach-mark {
    -lad-coach-mark-edge: #6A4C93;    /* the card's edge and the arrow; the accent by default */
}
```
