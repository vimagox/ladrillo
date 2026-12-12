# Using search

The search parts help a screen find things: `TextMatch`, one rule for what a match is; `LadSearchField`, a box that
reads as search; `SearchResults`, the matches in a list under it; `TreeFilter`, a tree filtered by text; and
`SearchHighlight`, the matches marked on a page. They are in `co.vimagox.ladrillo.search`.

## What a match is

`TextMatch` decides whether a text matches a query, and where. Use the same rule for every search on a screen, so a list,
a tree and a page agree on what a query finds.

```java
TextMatch m = TextMatch.of("rate max");
m.matches("Max rate");      // true: every word of the query, in any order, case aside
m.matches("Max speed");     // false
m.spans("Max rate");        // [0, 3) and [4, 8): where the words are, to mark them
```

- `ignoringSeparators()` sets spaces, underscores and hyphens aside: `"maxrate"` finds `"max_rate"` and `"Max Rate"`.
- `ignoringAccents()` sets accents aside: `"cafe"` finds `"Café"`.
- A blank query matches every text and marks nothing, so an empty search box shows everything.
- It has no JavaFX in it: a long search may run off the FX thread.

## A search box

```java
LadSearchField search = new LadSearchField();
FilteredList<String> shown = new FilteredList<>(names);
shown.predicateProperty().bind(Bindings.createObjectBinding(
        () -> TextMatch.of(search.getQuery())::matches, search.queryProperty()));
```

- **It reads as search**: a magnifier, the prompt "Search" (change it with `setPromptText`), and a clear button that shows
  when there is text.
- **The query** is the text trimmed (`queryProperty()`). For a search that takes time, `setDebounce(Duration.millis(300))`
  makes the query wait until the typing pauses; emptying the field empties the query at once.
- **Escape** empties the text; with no text, it goes on, so a dialog still closes.
- **A key to reach it**: `search.focusOn(KeyCombination.keyCombination("Shortcut+F"), part)` puts the focus in the field,
  its text selected, when the key is pressed anywhere in `part`. A window with two lists gives each its own field and key;
  the part that has the focus takes it. When the field may be hidden (in a closed pane), pass what shows it:
  `search.focusOn(key, part, () -> pane.setExpanded(true))`.
- **It is a `LadTextField`**: a label, help, checks and the look of each state work as on any field.

## Results under the field

```java
SearchResults<City> results = SearchResults.attach(field);
results.setSource(cities, c -> c.getName() + " " + c.getCountry());    // or setFind(query -> ...), or getItems()
results.highlightedProperty().addListener((o, was, now) -> preview(now)); // the keys move: a preview
results.setOnTake(c -> open(c));                                          // Enter or a click: a take
```

- **The focus stays in the text.** Down and Up move the highlight, Page Down and Page Up a page; typing, Left and Right
  are the text's as always. Up from the first row goes back to none; Down past the last stays on it.
- **A preview and a take are two events.** Enter takes the highlighted row; with nothing highlighted it takes nothing
  and goes on to the field's `onAction`, so "search" and "go to this one" stay apart.
- **Escape closes the list and keeps the text.** It stays closed until the text changes, or Down opens it again. With the
  list closed, Escape is the field's (it empties the text).
- **It is open** while the field has the focus, the query is not blank and there are rows. New rows clear the highlight.
- **The rows are yours.** `setSource` filters a collection by the rule (`setRule(q -> TextMatch.of(q).ignoringAccents())`)
  and draws each row as its text with the match in bold; `setFind` calls your search at each query; `getItems()` you fill
  yourself, at once or later. `setCellFactory` draws a row your way, as for a `ListView`.
- **Where and how big**: under the field and as wide as it, by default; `setAnchor(list, Side.RIGHT)` opens it beside
  another node. It shows `visibleRows` rows (10), then scrolls. `resultCount` says how many there are.

## A tree filtered by text

```java
TreeFilter<Page> filter = TreeFilter.attach(tree);
filter.setWords(item -> item.getValue().getWords());   // what an item is found by, shown in the tree or not
filter.bindTo(field.queryProperty());                  // filters at each query and selects the first match
```

- The tree shows the items that match and the branches that lead to them, opened. A branch whose own words match shows
  all its children (`setKeepsChildrenOfMatch(false)` to show only the matches).
- **Clearing gives the tree back**: the same items (with their graphics), the same branches open and closed, the
  selection as it was, or the row the person chose while it was filtered.
- The words are read at each query, so they may change at any time; call `filter.filter(field.getQuery())` to apply a
  change at once.
- While filtered, `find(value -> ...)` and `isShown(item)` see the whole tree. Change the tree with
  `filter.changeTree(() -> ...)`, which gives it back, runs your change and filters again.
- **One result per word**: `results.setFind(q -> filter.matches(q, 50))` lists every matching word with its item, for
  a `SearchResults` under the field.

## The matches marked on a page

```java
SearchHighlight marks = SearchHighlight.over(page);
marks.bindTo(field.queryProperty());
next.setOnAction(e -> marks.next());                  // and previous(); both stop at the ends
```

- Every label, button, titled pane title or `Text` under the page that matches gets the style class `search-match` and a
  pale warm tint; the current one, `search-match-current` and a stronger tint. A stylesheet of yours changes them:
  `.search-match { -fx-background-color: ...; }`.
- The current match is shown: the closed sections around it open, its tab is selected, the page scrolls to it. The focus
  stays in the search box.
- `setTarget(n -> n.getParent())` marks the row rather than the label. `setIncludesFieldText(true)` searches what is
  typed in fields too. `setRoot(otherPage)` moves the marks; `reapply()` after the page changed.

## The look

At rest, a search field is Modena's text field with room for its glyphs. Its states are the text field's, themed with a
rule on `.lad-text-field`. The magnifier (`.search-glyph`) and the clear button (`.clear-button`, with its `.clear-glyph`)
are drawn in a paler shade of the text's colour, so a dark theme takes them too.
