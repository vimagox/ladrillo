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
