# Tooltips that show in time

Built: `Tooltips`, in `co.vimagox.ladrillo`.

## The need

Icon-only buttons, cut lines of text and settings with a long explanation rely on a tooltip. With JavaFX's timing, a
tooltip comes after a second, when the person has moved on, and goes after five, before a paragraph is read. A long text
makes one line across the screen. An icon-only button's tooltip and its accessible text are set apart, and drift.

## Is it missing from JavaFX?

JavaFX 9 and later have `showDelay`, `showDuration` and `hideDelay` on `Tooltip`; JavaFX 8 has one fixed timing for every
tooltip, which only its internals can change. Wrapping and a maximum width are each the app's to set. Nothing links a
tooltip to the node's accessible text.

## The design

`Tooltips.install(node, text)` or `install(node, observableText)` or `install(node, tooltip)`; `uninstall(node)`.

- **The timing is done here, the same on every version**: mouse handlers on the node start a timer, show the tooltip near
  the pointer, hide it after the time on screen or a moment after the pointer leaves, and on a press (not again until the
  pointer leaves). Defaults: 100 ms, 30 s and 200 ms, set for the app with `Tooltips.setShowDelay` and the rest, read
  when a tooltip shows; one tooltip can have its own delay.
- **From one tooltip to the next**: while one shows, or shortly after it went, the next shows at once.
- **Long text wraps** at about 32 em of the tooltip's font. Style class `lad-tooltip`.
- **The node's name**: a node with no accessible text takes the tooltip's, kept in step; a name of its own stays.

## Decided while building

- `LadTooltip extends Tooltip` with timing properties was left out: on JavaFX 9 and later `Tooltip` has final methods of
  those names, and a class built on 8 that declares them would not load there.
- The tooltip is never given to `Tooltip.install`, so JavaFX's own timing does not run as well.
- A disabled node gets no mouse events, so its tooltip does not show. Left open: showing it through the parent.
