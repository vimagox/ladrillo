# Brief: what a field description must hold

For an agent that reads a real JavaFX application and reports what a schema of fields would need to describe its screens.
The person who starts you gives you the path of that application. Read `../direction.md` first: it says what Ladrillo is,
its three layers, and what its fields treat as first class.

## The rules (read twice)

- **Clean room.** Ladrillo's code is written without anyone opening the application's code. Your report is the only thing
  that crosses over, so it holds **needs in words**: no code, no snippets, no class, method or package names of the
  application, no copied messages or labels.
- **Generic words only.** The application is about one domain; your report must not be. Say "a decimal with a unit, between
  two bounds, the upper one a quarter of another field" and never what the field is about. No product, company, device,
  protocol or customer names. The report goes into a public repository.
- **Read only.** Change nothing in the application.

## What to find

Look at every place the application builds an input from a description, or by hand in a way that a description could
have done: forms, settings pages, inspectors, dialogs, and the layer (if there is one) that binds fields to a data source.

1. **Field kinds** and how many: integer, decimal, text, boolean, one-of (from a fixed list, from a list that changes),
   several-of, hexadecimal, others. For each, with counts.
2. **Constraints**: required, minimum, maximum, step, allowed values, length, pattern; how often each is static, and how
   often it **depends on something else** (another field, a mode, a value from the data source). For each dependency say
   its shape: "a bound equals another field times a constant", "a list depends on a choice", "enabled only when a box is
   on".
3. **Units and numbers**: shown unit versus stored unit (a scale between them), negation, precision and pattern, radix,
   locale. How often a unit changes at run time.
4. **Checks and messages**: what is checked, the message for each, severity (does anything warn without refusing?), where
   the message shows, checks that involve several fields, checks that need time or a server.
5. **Logic**: every rule that is not a plain constraint. Sort each into one of:
   - **a reference**: a value, a bound or a state taken from another field (with or without arithmetic, say which);
   - **a condition**: shown, enabled or required when something holds;
   - **a named rule**: logic only code can express (say what it does in a sentence);
   - **would need a language**: say why the three above are not enough. This list is the one that matters most: it is
     the case for or against ever adding expressions.
6. **The description**: label, help, placeholder, tooltip, grouping into sections, order, layout hints (columns, width,
   "advanced" or hidden by default).
7. **The value's life**: written at once or sent and answered later; committed on Enter, on focus loss, on each change;
   a form-wide submit and reset; dirty tracking; read-only fields and why they are read-only.
8. **Value or widget**: the schema describes the value, never the component (see the direction). For each field kind, say
   what the screens show it as (a check box, a choice, toggle buttons, a text field) and whether a rule on the value alone
   (its type, how many allowed values) would have picked that; list the cases where it would not, and what told the screen.
9. **Dynamic data**: lists of choices or bounds that come from the data source; what happens to a value that leaves the
   list.

## The report

Write it to `design/metadata-needs.md` in the Ladrillo repository, in this order:

1. A table of needs: one row per need, with how often it occurs (a count, rough is fine), and where it fits:
   - **JSON Schema**: the keyword that already says it (`type`, `minimum`, `exclusiveMaximum`, `enum`, `pattern`,
     `multipleOf`, `title`, `description`, `default`, `readOnly`, `if`/`then`, ...);
   - **extension**: a proposed `x-` keyword, when JSON Schema has none;
   - **field knob**: something the field must offer (layer 1 of the direction) whether or not a schema uses it;
   - **form**: something only the form layer does (grouping, layout, form-wide submit);
   - **hook**: needs a named function from the app.
2. The logic list (point 5), sorted, with the "would need a language" cases in full.
3. A proposed **first schema**: the smallest set of keywords that covers the most common needs (say what share), as a short
   example in JSON with generic field names (`maxCurrent` is too specific; `limit`, `level`, `mode` are fine).
4. What you would leave for later, and why.
5. Anything in the direction document the application contradicts or that it is missing.

Be precise about counts and dependencies; that is what decides what the first schema holds. Keep it to what you saw.
