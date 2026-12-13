# Moving between views

The design is in [`design/navigation.md`](../design/navigation.md).

## `LadViewStack`

```java
LadViewStack steps = new LadViewStack(first);
next.setOnAction(e -> steps.show(second, LadViewStack.Direction.FORWARD));
back.setOnAction(e -> steps.show(first, LadViewStack.Direction.BACKWARD));
steps.show(picker, LadViewStack.Direction.FORWARD, LadViewStack.Transition.SLIDE);   // a side trip
```

A view that shares a header with the others names the parts that move:

```java
class StepView extends VBox implements LadViewStack.View {
    @Override public List<Node> movingParts() { return Arrays.asList(body, footer); }
}
```

Views chosen by key: `ObjectProperty<Page> page = stack.keyed(builders, Arrays.asList(Page.values()));`.

## `Takeover`

```java
Takeover trips = new Takeover(stack);                 // the stack shows the form
choose.setOnAction(e -> {
    Takeover.Trip<Path> trip = trips.open(picker, folderField::setValue);
    use.setOnAction(a -> trip.use(picker.chosen()));  // back, with the value
    back.setOnAction(a -> trip.close());              // back, changing nothing; Escape does the same
});
```

## `LadBreadcrumb`

```java
LadBreadcrumb<Folder> path = new LadBreadcrumb<>();
path.setLabel(Folder::getName);
path.getPath().setAll(current.pathFromTop());
path.setOnStep(this::open);
path.setLeading(colourMark);                          // optional
```

The parents' colour is `-lad-breadcrumb-faint` on `.lad-breadcrumb`.

## `NavHistory`

```java
NavHistory<Page> history = new NavHistory<>(Page::getId);
history.placeProperty().addListener((o, was, now) -> show(now));
back.disableProperty().bind(history.canGoBackProperty().not());
back.setOnAction(e -> history.back());
history.go(page);
prefs.put("pinned", String.join("\n", history.snapshot(Page::getId).getPinned()));
```
