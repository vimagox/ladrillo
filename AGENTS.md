# AGENTS.md

Ladrillo is an open-source library of generic JavaFX components, the sibling of Abanico (`../abanico`, github.com/vimagox/abanico),
whose workbench shows each component in all its variants and checks them. Read `design/direction.md` (what a
component is, the layers, the names) and `PLAN.md` (what comes when) before writing one.

## Rules

- Java 8 bytecode that runs on JavaFX 8 and on OpenJFX 17, 21 and 25. No JavaFX internals, and no runtime dependency but JavaFX.
- Fresh code only: every component is designed and written new from the needs in `PLAN.md`. Never copy, port or open the
  sources of another JavaFX codebase while writing one.
- Generic only: a component's names and words are UI words, never one application's (project, device, rail, factor).
- A component is written in `ladrillo`, in its final package, with its tests; its variants are in `ladrillo-variants` and
  its style test in `ladrillo-workbench`. It is released when a person has tried it there and accepted its look; agents never accept a look
  for a person.
- No approved pictures. Each state's look is checked from the styles JavaFX resolved (a style test per component in
  `ladrillo-workbench`, like `LadTextFieldStyleTest`: border, fill, cursor per state, the palette, an app's override, read
  with Abanico's `ResolvedLook`), on every JavaFX version in CI.
- The brand book is https://claude.ai/artifact/2CHaw9751HBiv78NRQDtz9: copy its logo files, never redraw them. The brick colours
  are separate solid steps, never a gradient, and never mean success or error.
- Commits use the GitHub no-reply email in this repository's git config.

## Build

- Gradle runs on Java 17 to 25 (the wrapper is Gradle 9): `JAVA_HOME` must be one of them, whatever `-Pladrillo.java` says.
- `./gradlew build` builds and tests on Java 8; `-Pladrillo.java=17|21|25` on OpenJFX. Abanico (its libraries and Gradle
  plugin) comes from Maven Central, at the version in `gradle/libs.versions.toml`; `-Pabanico.source=../abanico` builds it
  from a clone instead, with the same `-Pabanico.java=...` as `-Pladrillo.java` (that build defaults to 8).
- `ladrillo` is the library and its behaviour tests (no dependency on Abanico, even in tests); `ladrillo-variants` holds
  the variants (each set names its `library()`, "Ladrillo", and is listed in its `META-INF/services`), published so another
  app's workbench shows them; `ladrillo-workbench` shows and checks them, and holds the style tests
  (`./gradlew :ladrillo-workbench:run` opens it). It takes `ladrillo-variants` as folders, not its jar: Abanico shows a set
  from a jar that names its library as another library's, never checked. No promote step: the code is already home.
- `ladrillo-plot` is the plot, a module of its own on top of `ladrillo` (most apps never need it), with its own tests.
- A component's path has two levels above its name: a group (App-wide, Controls, Display, Feedback,
  Layout, Navigation) and a part of it (`catalog.component("Controls", "Fields", "LadTextField")`). Put a new component
  in the part it belongs to; add a part before a group grows past a screen.
- Releases go to Maven Central as `co.vimagox.ladrillo:ladrillo`, `:ladrillo-plot` and `:ladrillo-variants`
  (`RELEASING.md`); the workbench is never published. A person uploads and presses Publish: agents only stage (`stageForCentral -Pcentral.sign=false`).
- `brand/` holds copies of the brand book's files; `site/` (the landing page, the template, `docs.txt`, the order of `docs/`) and `docs/` are vimagox.dev/ladrillo,
  rendered by `ladrillo-site` (`./gradlew :ladrillo-site:site`) with the workbench's catalog and published by CI from `main`.
