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
