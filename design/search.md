# Search: finding things on a screen

A design note. `TextMatch`, `LadSearchField` and `SearchResults` are built, to be reviewed in the workbench. It opens a second category beside the
fields: **Search**, in the package `co.vimagox.ladrillo.search`. This note designs its first two parts, `TextMatch` and
`LadSearchField` (with `SearchResults`); the two that follow, a tree filter and a highlight over a page, are sketched at the
end and get notes of their own.

## The need

A box where what is typed is a query, not a value: above a list, a tree, a page or a whole window. The person must see at
once that it is for searching, empty it with one click or one key, and reach it from the keyboard. Often it also offers
the matches themselves, in a list under it, so the person can jump straight to one.

What every app writes again around a text field:

- **The look**: a magnifier, a prompt, a clear button that shows only when there is text.
- **A key that puts the focus in it** (Ctrl/Cmd+F), for its part of the window only: a window with two lists, each with its
  own search box, sends the key to the box of the part that has the focus.
- **What a match is.** "Contains, ignoring case" first, then the cases it misses: words in another order ("rate max"),
  and names written with spaces, underscores or hyphens ("max_rate", "Max Rate", "maxrate"). Each screen of an app ends up
  with its own idea, so the same query finds different things in two places.
- **Results under it**, one row per match, drawn by the app. The keys move through the rows **while the focus stays in
  the text**, so typing goes on. Moving to a row previews it (the screen shows that match); Enter or a click takes it.
  "Highlighted" and "taken" are two events.
- **The list's small rules**, each a bug when missed: it closes when the text is emptied; it stays closed after Escape until
  the text changes; Enter after Escape takes nothing; a row reused for another match never shows the old one's highlight.

## Is it missing from JavaFX?

- `TextField` has no search look, no clear button and no results.
- An editable `ComboBox` has a list under a text, but it is a value, not a query. Probed on JavaFX 8 while writing this
  note:

  | Done | What it did |
  |---|---|
  | typed "ap", list open, Down | the text became "apple", and so did the value |
  | Down again | "apricot": the query is gone |

  The person's query is replaced by each row they pass, and every row passed is a new value.
- No library is known that has a search field with results that keep the query and tell a preview from a pick, for
  JavaFX 8 and 11+ in one artifact. To be checked before building.

What it spares an app: the look and its states, one rule for a match shared by every search on a screen, a results list
whose keys never take the text away, and the list's rules, written and tested once.

## `TextMatch`: what a match is

A small value class with no UI, used by every part of the category, so a list, a tree and a page agree on what a query
finds.

```java
TextMatch m = TextMatch.of("rate max");
m.matches("Max rate");            // true: every word of the query, in any order, case aside
m.spans("Max rate");              // [0, 3) and [4, 8): where, for marking

TextMatch loose = TextMatch.of("maxrate").ignoringSeparators();
loose.matches("max_rate");        // true: spaces, underscores and hyphens aside
```

- **Words**: the query is split on spaces; a text matches when it contains every word, in any order, ignoring case
  (`Locale.ROOT`, so it does not depend on the machine's language).
- **`ignoringSeparators()`**: spaces, underscores and hyphens are ignored in the query and the text, which are then
  compared as one run of letters.
- **`spans(text)`**: where each word matched, in the text as given (with separators back in place), for whoever marks the
  matches.
- A blank query matches everything and has no spans.
- Immutable and free of JavaFX, so a long search can run off the FX thread.

## `LadSearchField`: the box

`LadSearchField extends LadTextField<String>`. It is a field like the others (label, help, checks, the look of each
state), and its value is the query as typed.

- **The look**: a magnifier (an `SVGPath`) at the start, the prompt "Search" (replaceable), and a clear button at the end
  that shows only when there is text and is at least 24 px wide. Style class `lad-search-field`; the magnifier and the
  button take their colour from the text's.
- **The query**: `query`, a read-only property: the text trimmed, set at once by default, or after a pause the app sets
  (`debounce`), for a search that is slow.
- **Escape**: closes the results if they are open; else empties the text if there is any; else goes on (a dialog closes).
- **The clear button** empties the text and leaves the focus in the field.
- **The focus key**: `LadSearchField.focusOn(KeyCombination key, Node scope)` listens on `scope`, not on the scene. When
  the key is pressed while the focus is inside `scope`, the field takes the focus and selects its text. The innermost
  scope wins, so two parts of a window each have their own. An overload takes a `Runnable` to run first, for a field
  that is not visible yet (in a closed pane). It returns a handle that removes it.
- No checks by default, and no commit handler: a query is not submitted. Both remain possible, as on every field.
- **How the glyphs are drawn**: the magnifier and the clear button are children the field adds next to its skin's (they
  are not managed by it), placed in `layoutChildren` in the room its padding leaves. No JavaFX skin is extended, so the
  field keeps whatever skin JavaFX gives a `TextField`, on every version. Its stylesheet imports the text field's, so the
  states and their colours are the same.

## `SearchResults<R>`: the list under it

Attached to a field by one call, as a `Submission` is: `SearchResults<City> results = SearchResults.attach(field)`. It is
a model and a popup, not part of the field, so a field without results pays nothing.

- **The rows are the app's**: `getItems()`, an `ObservableList<R>` the app fills when the query changes, at once or later
  (a search that runs elsewhere). `setFind(Function<String, List<R>>)` is the short form: called at each query, its
  answer becomes the items.
- **How a row looks**: `cellFactory`, a JavaFX `ListView` cell factory, so a row can be a title and a smaller line, an
  icon, anything. `TextMatch.spans` lets a cell mark the matched letters.
- **The keys, with the focus in the text**: Down and Up move the highlight (Down from none to the first), Page Down and
  Page Up by a page, Enter takes the highlighted row, Escape closes the list and keeps the text, Tab closes it and moves
  on. Typing goes to the text, and Left and Right move the caret, as without a list.
- **The mouse**: a row under the pointer is highlighted; a click takes it.
- **Two events**: `onHighlight` (the highlighted row changed, `null` for none: a preview) and `onTake` (a row was taken:
  the list closes). Enter with no row highlighted takes nothing and fires the field's `onAction`, so "search" and "go to
  this one" stay apart.
- **When it is open**: while the field has the focus, the query is not blank and there are items. It closes when the text
  is emptied, the focus leaves, Escape, or a take. After Escape it stays closed until the text changes.
- **The highlight follows the row, not its place**: it is cleared when the items change, so a reused row never shows
  another match as highlighted.
- **Where it opens**: under the field by default. `setAnchor(Node node, Side side)` opens it beside another node instead
  (`Side.RIGHT` of a narrow list, so the list stays in view while its rows are previewed).
- **Its size**: as tall as its rows up to `visibleRows` (ten), then it scrolls; as wide as the field or its widest row,
  whichever is wider, up to `maxWidth`.
- `resultCount`: read-only, for a screen that says "12 results" elsewhere.

## Later in the category

Each gets its own note; their needs shaped `TextMatch`.

- **`TreeFilter<T>`** (built; `design/tree-filter.md`), attached to a `TreeView<T>`: shows the items whose words match and the branches that lead to
  them, opened; the words of an item are a function the app gives (they need not be shown in the tree). Clearing gives
  back the tree as it was: the same items, the same branches open and closed, the same selection. It can also list one
  result per matching word, for a `SearchResults`.
- **`SearchHighlight`** (built; `design/search-highlight.md`), over any node: marks every text on it that matches (a style class), one of them as the current
  match, opens a collapsed `TitledPane` around the current one and scrolls it into view; `next()` and `previous()` move
  through them.

## Not in it

- What is searched, how the matches are ranked, and what taking one does: the app's.
- A history of queries, and words suggested as the person types. Later, if needed.

## The variants (in the workbench)

1. A search field over a list it filters, with the focus key.
2. Two lists in one window, each with its own field and key.
3. Results: a few hundred cities, each row a name and a smaller country, previewed as the keys move, taken with Enter.
4. The list opened beside a narrow list rather than under the field.
5. `TextMatch` on its own: a query and a few texts, with their spans marked, words and loose.
6. Beside an editable `ComboBox`, typing and arrowing through the same items.


## Decided while building

- Down past the last row stays on it, and Up from the first goes back to no highlight: no wrapping, in this list or any
  other of Ladrillo's.
- Enter with no row highlighted takes nothing and goes on to the field's `onAction`.
- The list is a `Popup` that never has the focus: keys reach the field, whose filter handles the list's. The popup does
  not hide itself on Escape, so Escape keeps the text.
- `setSource(collection, text)` is the short form for a list filtered by the rule, whose rows show their text with the
  match in bold.
- Accents are an option, `ignoringAccents()`, off by default; `debounce` is in the field, none by
default, and an emptied field empties the query at once.
