# Releasing to Maven Central

The build is ready: `./gradlew publishToCentral -Pversion=x.y.z` stages every published module, checks the bundle and uploads it to
the Central Portal, where a person looks at it and presses Publish. What it publishes, in the group `co.vimagox.ladrillo`:

| Artifact | What it is |
|---|---|
| `ladrillo` | the library, with sources and javadoc jars |
| `ladrillo-plot` | the plot, which depends on `ladrillo`, with sources and javadoc jars |
| `ladrillo-variants` | every component's variants, for an Abanico workbench; depends on both and on `abanico-api` |

Each with a POM Central accepts (name, description, URL, MIT licence, developer, source control), Gradle module metadata, checksums and
a signature. JavaFX is not in any POM: an application brings its own. The bytecode is Java 8 whichever JDK builds it. The workbench
is not published.

## Once: what a person does

The Central Portal account, the verified namespace `co.vimagox` (which covers `co.vimagox.ladrillo`), the user token and the signing
key are the ones Abanico is released with: see its `RELEASING.md`. They live in `~/.gradle/gradle.properties`, outside the
repository:

```properties
centralUsername=<token user name>
centralPassword=<token password>
signing.gnupg.executable=gpg
signing.gnupg.keyName=<key id>
signing.gnupg.passphrase=<its passphrase>
```

(or `signingInMemoryKey` and `signingInMemoryKeyPassword`, the exported key, as `ORG_GRADLE_PROJECT_...` in CI).

## Each release

1. Make sure `main` is green on every Java version in CI, and that every component going out has been tried in the workbench and its
   look accepted by a person (`AGENTS.md`). A person accepts a component on its page in the workbench (Accept), which keeps its
   look's fingerprint in `ladrillo-workbench/abanico/accepted.txt`; the release's list of components is
   `ladrillo-workbench/abanico/0.1.txt`. The gate says what is accepted, what changed since and what is left:

   ```sh
   ./gradlew :ladrillo-workbench:abanicoAccepted           # the report
   ./gradlew :ladrillo-workbench:abanicoRequireAccepted    # fails unless the list is accepted and unchanged
   ```

   0.1.0 does not depend on the gate: its looks were accepted by hand on 2026-12-13, with `RELEASE-0.1.md` as the record.
   From 0.1.1 on, a release goes out only when `abanicoRequireAccepted` passes.
2. **Rehearse it, as a user would.** The user docs speak of the released version from Maven Central only; the candidate goes to Maven
   local under that same version, unsigned, and a project of yours follows the docs word for word:

   ```sh
   ./gradlew publishLocal -Pversion=0.1.0
   ```

   In that project, give every Gradle command the init script, which adds Maven local for Ladrillo's group only. The project names
   Central alone, as the docs do, so a wrong snippet fails here:

   ```sh
   ./gradlew build --init-script <ladrillo>/gradle/try-local.init.gradle.kts
   ```

   For `ladrillo-variants`, a workbench made from Abanico's library template, with
   `implementation("co.vimagox.ladrillo:ladrillo-variants:0.1.0")`: `abanicoList` shows Ladrillo's components "from the library
   Ladrillo", and `abanicoCheck` checks only its own.

   The docs for the version wait on a `release-x.y.z` branch (main publishes the site, which must not point at a version Central
   does not have yet). When the rehearsal is done, take the local copy away, so the version comes from Central from then on
   (publishLocal prints the command): `rm -rf ~/.m2/repository/co/vimagox/ladrillo/*/0.1.0`.
3. Look at what would go, without uploading:

   ```sh
   ./gradlew stageForCentral -Pversion=0.1.0
   ```

   It writes `build/central/ladrillo-0.1.0.zip` and says "The bundle is complete: signed, with checksums, sources and javadoc", or what
   is missing. (`-Pcentral.sign=false` stages it unsigned, to look at without the key.)
4. Upload it:

   ```sh
   ./gradlew publishToCentral -Pversion=0.1.0
   ```

   It refuses a `-SNAPSHOT` version, an unsigned bundle or missing credentials. The deployment waits in the portal
   (<https://central.sonatype.com/publishing/deployments>): look at its files, then press **Publish**, or **Drop** to rehearse Central's
   side. (`-Pcentral.publish=automatic` publishes as soon as Central has validated it.) It reaches Maven Central in about half an hour.
5. Once <https://central.sonatype.com> shows `co.vimagox.ladrillo`, merge `release-x.y.z` into `main`: the site and the README now
   speak of the new version.
6. Tag it: `git tag v0.1.0 && git push origin v0.1.0`, and set `version` in `gradle.properties` to the next `-SNAPSHOT`.

A version on Central can never be changed or taken back: a mistake is fixed by the next version.
