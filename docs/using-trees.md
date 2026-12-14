# Trees

The design is in [`design/trees.md`](../design/trees.md).

```java
TreeSource<Folder> folders = TreeSource.of(rootFolder, Folder::getChildren)
        .withLeaf(Folder::isFile)
        .withLabel(Folder::getName)
        .withDisabled(Folder::isLocked);
```

## `TreeFeel`

```java
TreeFeel<Page> feel = TreeFeel.install(navigationTree);   // after setting the cell factory
feel.setNavigation(true);
feel.pageProperty().addListener((o, was, now) -> show(now.getValue()));
backToPage.disableProperty().bind(feel.pageHiddenProperty().not());
backToPage.setOnAction(e -> feel.revealPage());
```

## `LadColumnBrowser`

```java
LadColumnBrowser<Folder> browser = new LadColumnBrowser<>(folders);
browser.setOpenOn(LadColumnBrowser.OpenOn.ACTIVATE);
browser.setPickBranches(true);
browser.setRowGraphic(f -> new Label(String.valueOf(f.count())));
browser.setOnChosen(this::useFolder);
browser.setOnCancelled(this::goBack);
breadcrumb.getPath().setAll(browser.getPath());          // or listen to it
browser.reveal(lastFolder.pathFromTop());
```

## `LadTreePicker`

```java
LadTreePicker<Item> item = new LadTreePicker<>(items);
item.setPromptText("Choose an item");
item.setDisplay(item.parentAndLeaf(" › "));
item.getValidators().put("required", Validators.required());
Submission.attach(item);                                // as any field
```

## The look

At rest, each looks like its Modena control: a tree, lists side by side, a button. Each stylesheet uses only Modena's
colours (the selection bar, the box border, the accent), so a theme that sets them reaches these too.

### `TreeFeel`

| Style class | What it is |
|---|---|
| `lad-tree` | the tree, once the feel is installed |
| `dense` | yours to add to the tree, for shorter rows |
| `section-row` | a row that opens and shuts (the hand cursor) |
| `page-row` | the page's row |
| `holds-page` | a shut section that holds the page (bold) |

The arrow is a chevron; a hovered row is tinted, and a selected row takes the selection bar's strong colour only while
the tree has the focus.

### `LadColumnBrowser`

| Style class | What it is |
|---|---|
| `lad-column-browser` | the browser, its columns in a scroll pane (`> .scroll-pane`) |
| `lad-column` | each column, a list with an edge on its right |
| `chevron` | the mark on a branch's row |
| `lad-column-preview` | the box of a leaf's preview, after the last column |

| Pseudo-class | When | Look |
|---|---|---|
| `:on-path` | on a row chosen in a column that is not the last | the unfocused selection bar |
| `:leaf` | on a leaf's row | none of its own |
| `:branch` | on a branch's row | none of its own |

### `LadTreePicker`

| Style class | What it is |
|---|---|
| `lad-tree-picker` | the field, a button, with its `arrow` |
| `lad-tree-picker-popup` | the pop-up: the search, the recent picks under a `section-title`, the tree |
| `lad-tree-picker-menu` | the cascading menu of a small tree |

| Pseudo-class | When | Look |
|---|---|---|
| `:prompt` | no value: it shows its prompt | fainter text |
| `:invalid` | a check says error | the error border and tint |
| `:warning` | a check warns | the warning border |
| `:pending` | a pick is out to the commit handler, or you set it pending | filled, with the wait cursor |

The colours are the fields' own, set with a rule on `.lad-tree-picker`:

```css
.lad-tree-picker {
    -lad-pending: #CDEAF5;      /* the waiting fill */
    -lad-invalid: #C62828;      /* the error border */
    -lad-invalid-tint: #FCEDED; /* the error tint */
    -lad-warning: #B26A00;      /* the warning border */
}
```
