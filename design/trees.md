# Trees: how one is clicked and walked, a column browser, a tree picker

Built: `TreeSource`, `TreeFeel` and `LadColumnBrowser` in `co.vimagox.ladrillo.tree`; `LadTreePicker` in
`co.vimagox.ladrillo.field`, as it is a field.

## `TreeSource`: a tree described by functions

The browser and the picker read a tree the same way: `TreeSource.of(root, children)`, with `withLeaf`, `withLabel`,
`withDisabled` and `withDescription`. Children are asked for when a level is shown, never for the whole tree, on the UI
thread. A branch with no children is still a branch: after a filter emptied one, treating it as a leaf broke the first
code that tried to show its value.

## `TreeFeel`

**The need.** A navigation tree written twice in one app, with a page of style rules undoing the default look: a click
anywhere on a section's row should open it; the arrow keys should move a focus, not load every page on the way; closing
the section that holds the page should not make the section the page.

**Not in JavaFX.** `TreeView` opens only from its arrow, moves the selection with the arrows, and selects the parent of a
closed selection.

**The design.** `TreeFeel.install(tree)`, keeping the app's cell factory. `rowClickToggles` (on): a plain click on a
section's row opens or shuts it; with Shift, Ctrl or Cmd it only selects; a drag does nothing; a double click does not
undo the first click. Whether a click is on the arrow is judged by where it is, as the tree judges. `navigation` (off):
the `page` is the leaf last chosen; Up, Down, Home, End and letters move the focus only; Right opens or goes in, Left
shuts or goes up; Enter and Space open, shut or choose. Shutting the section that holds the page keeps the page and
marks the section `holds-page`; `pageHidden` and `revealPage()` find the way back. A chevron replaces the triangle and
turns through `Motion`. `expandAll`, `collapseAll`, `expandTo`. Style classes on rows: `section-row`, `page-row`,
`holds-page`; `dense` on the tree.

**Left out.** Rows that slide in as a section opens: the cells of a virtual tree are reused while they would move.

## `LadColumnBrowser`

**The need.** A folder picker that fills a page: a list of folders, each opening its own, with a preview, a path above;
one click selects, a double click or Enter opens; Escape leaves; it never applies anything itself.

**Not in JavaFX.** No column browser; built from `ListView`s by hand, keeping them in step, with the keys and the scroll.

**The design.** `LadColumnBrowser<T>` over a `TreeSource`: one column per level, the next opening when a branch is
selected (`OpenOn.SELECT`) or activated (`OpenOn.ACTIVATE`); a `preview` after a selected leaf; a `rowGraphic` for a count
or a mark. Choosing (Enter or a double click on a leaf, or on a branch with `pickBranches`) sets `value` and runs
`onChosen`; Escape runs `onCancelled`. Keys: Up and Down, Right into the next column, Left back, letters to the next row
starting with one. `reveal(path)` opens the way to an item; `refresh(item)` asks again for one level. `path` is read-only,
for a `LadBreadcrumb` to show. Rows have `:on-path`, `:leaf` and `:branch`.

**Decided.** A horizontal scroll that follows the last column, not a fixed count of visible columns. A branch with no
children opens an empty column.

## `LadTreePicker`

**The need.** A field whose value is one leaf of a tree, seen as a cascading menu: only a leaf is a value; disabled
items and branches greyed; the tree replaced while the screen is open; a width that holds still across picks; long
descriptions as tooltips that wrap. A deep tree needs search and the last few picks.

**Not in JavaFX.** No tree in a combo box. `MenuButton` with nested menus gives the cascade but no value, prompt, search or
width.

**The design.** A `LadField<T>`, so the checks, the messages and a submission work as on any field. A button that reads
as a field: the text of the value's path (`display`: `leaf()`, `parentAndLeaf(sep)`, `leafAndParent(before, after)`),
or the prompt, faint. It opens a pop-up with a `LadSearchField` that filters the tree (its ancestors kept and opened, given back as it was when cleared), the
`recent` picks (each once, `recentLimit` five, those no longer in the tree left out), and the tree; Up and Down move
through it while the focus stays in the text; Enter picks; Escape closes and keeps the value. A tree with fewer leaves
than `cascadeBelow` opens a cascading menu instead. `select(value)` picks as the person would and says whether it could.
`fitWidthToChoices` (on): as wide as the widest text it can show.

**Decided.** A value no longer in a replaced tree stays and is invalid, as in `LadComboBox`, so every field says the same
thing. Recent picks belong to the field; the app saves and restores the list.

**Left out.** Choosing several leaves.
