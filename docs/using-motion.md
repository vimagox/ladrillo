# Motion

The design is in [`design/motion.md`](../design/motion.md).

```java
Motion.enabledProperty().bind(settings.motionProperty());   // or -Dladrillo.reduceMotion=true
Motion.reveal(panel);                                       // fade in with a small lift
Motion.hide(panel, () -> parent.getChildren().remove(panel));
Motion.turn(chevron, open ? 90 : 0);
Motion.size(sidePanel, Orientation.HORIZONTAL, open ? 240 : 0);
Runnable stop = Motion.pulse(dot);                          // until stop.run()
```

An app's own animation keeps the same rules through `Motion.play(node, "opacity", animation)`: a running move of that kind
on the node is stopped first, and nothing animates outside a showing window or with motion off.

## The look

Motion has no look of its own: no style class, no pseudo-class, no stylesheet. Its moves change a node's opacity, place,
turn or size, never its colours, so what a stylesheet gives a node holds through a move.
