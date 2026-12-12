# SearchHighlight: where the query is on a screen

Built: `SearchHighlight`, in `co.vimagox.ladrillo.search`, to be reviewed in the workbench.

## The need

A search leads to a page, and the person must see where on it the match is. The page may have fifty rows in collapsible
sections inside a scroll pane. Every text that matches is marked; one is the current match, marked more strongly, its
section opened and scrolled into view; next and previous move through them. The marks follow the page and the query, and
never look like a selection.

## Is it missing from JavaFX?

There is no find-in-page for a scene. A walk over children misses what controls hold in properties until they are
skinned (a titled pane's content, a scroll pane's, a tab's), and a page may not be in a scene when the query comes.

## The design

```java
SearchHighlight marks = SearchHighlight.over(page);
marks.bindTo(field.queryProperty());          // or marks.apply(query)
marks.next(); marks.previous();               // the current match moves; it is shown
```

- **What is searched**: a `Labeled`'s text (labels, buttons, check boxes, titled panes' titles) and `Text` nodes; a
  field's own text only with `includesFieldText`. The walk follows titled panes, scroll panes, tab panes, accordions,
  split panes and tool bars through their properties, and does not go into other controls' skins.
- **What is marked**: the text's own node, or the region a `Text` is drawn in, or what `setTarget(node -> row)` picks.
  One mark per target. Style classes `search-match` and `search-match-current`.
- **The look**: a pale and a stronger warm tint, set from code as the node's background, so that any stylesheet's rule
  for the style classes takes over. Warm and pale, far from any accent's blue, so never a selection. Taken away, the
  node's own background comes back.
- **The current match** is the first after each query. Shown: collapsed titled panes around it open (at once, their
  animation set back after), its tab is selected, the scroll panes around it scroll it into view, on a page that is not
  in a scene yet when it is shown. The focus does not move.
- `next()` and `previous()` stop at the ends; `count` and `current` say "3 of 12". `setRoot(page)` moves the marks to
  another page; `reapply()` runs the query again after the page changed.

## Not in it

Marking only the letters that matched (a label draws its text as one piece), and moving the focus.

## Decided

- No wrapping at the ends, as everywhere in Ladrillo.
- Labels only by default; fields' text is an option.

## Decided while building

- A page marked before it is shown is scrolled once its window shows and its scene has a size: on newer JavaFX the scene
  is sized only after the window starts showing, and a viewport of no height scrolls to the wrong place.
