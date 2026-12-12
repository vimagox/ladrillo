# TreeFilter: a tree filtered by text

Built: `TreeFilter<T>`, in `co.vimagox.ladrillo.search`, to be reviewed in the workbench.

## The need

A tree of sections and pages with a search box above it. As the person types, the tree shows only the pages that match
and the sections that lead to them, opened. A page is found by its title and often by words the tree does not show (the
settings on it), and those words may change while the screen is open. The first match is selected, so the screen beside
the tree already shows something. Clearing the text gives back the tree as it was: the same sections open and closed,
the same selection. The same search often also gives one result per matching word, for a list under the field.

## Is it missing from JavaFX?

`TreeView` has no filtering. `FilteredList` filters a flat list; a tree's `TreeItem`s keep their children in plain lists,
so an app rebuilds them by hand and gets the way back wrong: closed sections come back open, the selection is lost,
items made again lose their graphics.

## The design

```java
TreeFilter<Page> filter = TreeFilter.attach(tree);
filter.setWords(item -> item.getValue().getWords());      // what an item is found by; read at each query
filter.bindTo(searchField.queryProperty());               // filters, then selects the first match
```

- **What matches**: an item whose words, all together, match the query by the rule (`TextMatch::of` by default, as a
  search field's results), so the tree, the results and a page's highlight agree.
- **What shows**: every item that matches and every branch that leads to one, opened. A branch whose own words match
  shows all its children, opened (`keepsChildrenOfMatch`, on by default): its title said what was wanted.
- **The tree's own items move**, nothing is made: an item keeps its graphic and whatever the app holds.
- **`clear()`** (or a blank query) puts back every item's children and every branch open or closed as before the first
  filter. A row the person chose while filtered stays selected and in sight; otherwise what was selected before is
  selected again. The first match the filter selected is not the person's choice.
- **The whole tree, while filtered**: `find(test)` searches every item, shown or not; `isShown(item)`; `select(item)`;
  `getSelectionBefore()`.
- **One result per word**: `matches(query, limit)` gives every word of every item that matches, in the tree's order, with
  where it matches, for `SearchResults`.
- **A tree that changes while filtered**: `changeTree(change)` gives the tree back, runs the change, and filters again.

## Not in it

The search box (any text property drives it), where the words come from, and what a screen shows when nothing matches.

## Decided

- A branch that matches shows all its children; an option.
- Results by word come in the tree's order, not ranked.
- A change the app makes straight to a filtered tree is lost at the next clear: `changeTree` is the way.
