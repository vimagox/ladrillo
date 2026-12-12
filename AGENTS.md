# AGENTS.md

Ladrillo is an open-source library of generic JavaFX components, the sibling of Abanico (`../abanico`, github.com/vimagox/abanico),
where each component is built, shown in all its variants and checked before it comes here. Read `design/direction.md` (what a
component is, the layers, the names) and `PLAN.md` (what comes when) before writing one.

## Rules

- Java 8 bytecode that runs on JavaFX 8 and on OpenJFX 17, 21 and 25. No JavaFX internals, and no runtime dependency but JavaFX.
- Fresh code only: every component is designed and written new from the needs in `PLAN.md`. Never copy, port or open the
  sources of another JavaFX codebase while writing one.
- Generic only: a component's names and words are UI words, never one application's (project, device, rail, factor).
- A component comes in through the Abanico workbench: its variants, its checks and its pictures approved by a person, then
  promoted. Agents never approve pictures.
- The brand book is https://claude.ai/artifact/2CHaw9751HBiv78NRQDtz9: copy its logo files, never redraw them. The brick colours
  are separate solid steps, never a gradient, and never mean success or error.
- Commits use the GitHub no-reply email in this repository's git config.

## Build

- `./gradlew build` builds and tests on Java 8; `-Pladrillo.java=17|21|25` on OpenJFX. Abanico must be cloned beside this
  repository (`../abanico`): its libraries and Gradle plugin are included builds.
- `ladrillo` is the library; `ladrillo-workbench` is where a component is built, with its variants and checks. When every
  variant passes and a person has approved its pictures: `./gradlew :ladrillo-workbench:abanicoPromote
  -Ppackage=co.vimagox.ladrillo.<kind> -Pto=../ladrillo`.
- `brand/` holds copies of the brand book's files; `site/` is vimagox.co/ladrillo, published by CI from `main`.
