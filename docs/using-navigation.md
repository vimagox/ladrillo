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

## The look

The view stack draws nothing of its own: it shows its views, on Modena's background. `NavHistory` has no UI.

| Style class | What it is |
|---|---|
| `lad-view-stack` | the view stack |
| `lad-breadcrumb` | the breadcrumb |
| `lad-breadcrumb-step` | a step: a `hyperlink` when it can be clicked, a `label` when not |
| `lad-breadcrumb-overflow` | the ellipsis that lists the steps that do not fit, a step too |
| `lad-breadcrumb-separator` | the chevron between steps |

| Pseudo-class | On | When | Look |
|---|---|---|---|
| `:moving` | `.lad-view-stack` | a move between views runs (it takes no input then) | none of its own |
| `:taken-over` | `.lad-view-stack` | a `Takeover` trip is open | none of its own |
| `:current` | `.lad-breadcrumb-step` | the last step | bold, in the text colour |
| `:clickable` | `.lad-breadcrumb-step` | the step can be clicked; the ellipsis always | the hand cursor, underlined on hover (through `.hyperlink`) |

At rest the parents and the chevrons are faint, the current step bold. The faint colour is a looked-up colour, set on
`.lad-breadcrumb`:

```css
.lad-breadcrumb {
    -lad-breadcrumb-faint: #8A8A8A;   /* the parents and the chevrons */
}
```
