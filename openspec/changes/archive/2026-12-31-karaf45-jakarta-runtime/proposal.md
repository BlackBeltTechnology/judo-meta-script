## Why

This change is part of the multi-module feature: **karaf45-jakarta-runtime**

### Master Feature Context
> Batch position 3 of 4. `karaf45-jakarta-spike` has the verdict `GO`; the scope comes from its findings.

## Why

Karaf 4.4 does not run on JDK 25, so the Karaf runtime of JUDO is limited to Java 21. Karaf 4.5 supports both. It runs on Java 21, which lets JUDO move the container first and the JDK later.

Karaf 4.5 uses Jakarta EE. Inside one container a bundle that uses `javax.ws.rs` or `javax.servlet` cannot work with services of the `jakarta` packages. Libraries, runtime, generators and application code therefore have to move together.

## What Changes

- **BREAKING**: Karaf 4.4.7 and 4.4.8 become 4.5.1, still on Java 21.
- **BREAKING**: REST, servlet and JAXB move from `javax.*` to `jakarta.*` in runtime, generators and templates. All other `javax` packages stay, because Karaf 4.5 and the libraries still work with them.
- CXF moves to 4.2.5, Jetty to 12, Jackson to 2.23.1. CXF 4 has no Karaf support any more, so JUDO maintains its own feature file and five classes.
- **BREAKING**: a new major version. Karaf 4.4 and the `javax` line get no more fixes after the switch.
- A migration guide for custom operations, interceptors and hand-written REST code.

## Capabilities

### New Capabilities
- `jakarta-karaf-runtime`: running JUDO applications on Karaf 4.5 with Jakarta APIs.

### Modified Capabilities
None at master level.

## Impact

- **19 modules** need real changes. Most work: `judo-platform`, `judo-runtime-core`, `cxf-jaxrs-application-manager`.
- **20 modules** only need the conversion script, for their integration tests.
- **Applications**: regenerate, and convert custom code that uses `javax` APIs.
- `judo-documentation` gets the migration guide; two of its pages show `javax.ws.rs` code.
- **`standalone-guice-runtime`** uses the same `judo-runtime-core` and moves to Jakarta too. Its application jars are rebuilt, or converted with Eclipse Transformer. Decided on 2026-12-30.
- **Out of scope**: JDK 25, removing Karaf, Spring Boot 4, the lightweight Karaf services (`karaf-web`, `karaf-light`).


### Module-Specific Context (judo-meta-script)
# judo-meta-script — module agent doctrine

## Module purpose

`judo-meta-script` owns the **Script metamodel** — the typed, in-memory form of
a JCL (JUDO Class/Control Language) operation body. A JCL source body is not
executed and not stored as text: `builder-jcl` parses it into a `Script` graph
in this metamodel, and `runtime/judo-script-codegen` then transpiles that graph
into Java (one `AbstractGeneratedScript` subclass per `OperationBinding`) which
the runtime actually runs. This module is the contract between those two halves.

**What a script statement binds to** is the point of the metamodel. `Script`
holds a `ScriptBlock` of `ScriptStatement`s — `ScriptDeclaration`,
`AddStatement`, `AssignStatement`, `RemoveStatement`, `ScriptDeleteStatement`,
`ScriptUnsetStatement`, `CallStatement`, `NewStatement`, and the control flow
`ScriptIfStatement` / `ScriptWhileStatement` / `ScriptForStatement` /
`ScriptReturnStatement`. The mutating ones are `ReferenceActor`s: each names the
model reference it acts upon, so "add to this collection" is a resolved
metamodel edge, not a string. Every expression slot is a `judo-meta-expression`
node — the script subclasses extend expression classifiers directly
(`SpawnExpression`, `PrincipalExpression`, `IsCurrentActorExpression`,
`ScriptObjectSelectorExpression`, `TypeReference`, `ActorReference`), so a
script is one graph with the JQL expressions embedded, never a separate parse
tree. Subpackages narrow the call and query surface: `operation` types every
call by boundness and result shape (`Bound`/`Unbound` × `Void`/`Object`/
`Collection`), `query` types every parameterized query call by its returned
primitive (`StringQueryCall`, `IntegerQueryCall`, `DecimalQueryCall`,
`TimeQueryCall`, `DateQueryCall`, `TimestampQueryCall`, …, plus
`ComplexQueryCall`), and `immutable` carries the `ImmutableAware` flag through
variables, references and navigations so the transpiler knows which values it
may not write through.

`binding/OperationBinding` is the anchor: it ties one `script` to a `typeName` +
`operationName` pair on the target metamodel. That is what
`judo-script-codegen` iterates, and what the EVL rules in
`model/src/main/epsilon/validations/script/` check — return-statement
cardinality must match the bound operation's upper bound, and every returned
reference's type must be the operation's return type or a subtype.

The target metamodel is not hardcoded: `ScriptModelAdapter` abstracts it, and
`adapter-script-asm` / `adapter-script-esm` bind it to ASM Ecore types and to
ESM types respectively, so the same Script metamodel and the same validation
rules apply against either.

**Repository:** BlackBeltTechnology/judo-meta-script ·
**Artifact:** `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.script`
(packaging `pom`, version `${revision}` = `1.0.2-SNAPSHOT`) ·
**License:** EPL-2.0 · **Java:** 21 (JavaSE-21) ·
**Build:** Maven 3.9.4+ / Eclipse Tycho 4.0.13.

## Reactor map

The root `pom.xml` declares its `<modules>` inside the `modules` profile, active
by default and disabled with `-DskipModules=true`. Fourteen modules, in the
declared build order:

<modules>
  <module>adapter-script-asm</module>
  <module>adapter-script-esm</module>
  <module>builder-jcl</module>
  <module>builder-jcl-asm</module>
  <module>model</module>
  <module>model-test</module>
  <module>osgi</module>
  <module>osgi-itest</module>
  <module>feature</module>
  <module>feature-adapter-script-asm</module>
  <module>feature-adapter-script-esm</module>
  <module>feature-builder-jcl</module>
  <module>feature-builder-jcl-asm</module>
  <module>site</module>
</modules>

| Module | Artifact / packaging | What it contributes |
|---|---|---|
| `adapter-script-asm` | `…script.model.adapter.asm`, `eclipse-plugin` | `AsmScriptModelAdapter` — binds `ScriptModelAdapter`'s generics to raw Ecore types (`EClassifier`, `EClass`, `EAttribute`, `EReference`, `EOperation`, `EParameter`), letting scripts be built and validated against an ASM model. Hand-written Tycho MANIFEST.MF imports no Epsilon (6 unused Import-Package entries removed: `hu.blackbelt.epsilon.runtime.execution{,.api,.contexts,.exceptions,.model.emf}`, `org.eclipse.epsilon.common.util`; source never used them). See change: split-etl-artifacts. |
| `adapter-script-esm` | `…script.model.adapter.esm`, `eclipse-plugin` | `EsmScriptModelAdapter` — the same binding against ESM types (`NamespaceElement`, `Class`, `PrimitiveTypedElement`, `ReferenceTypedElement`, `Operation`, `Parameter`), so authoring-time ESM models get the identical script semantics. Manifest likewise Epsilon-free (same 6 Import-Package entries removed). Downstream `judo-meta-script-asm` Karaf features need no `epsilon-runtime`. See change: split-etl-artifacts. |
| `builder-jcl` | `…script.builder.jcl`, `eclipse-plugin` | `JclScriptBuilder` — turns parsed JCL into a `Script` graph. Owns the hierarchical scope stack (`JclScriptBuildingContext`), the transformer registry for navigation, unary operations, spawn and object selectors (including the `jqloverride` transformers that specialise JQL handling inside script context), error accumulation, and the `JclExtractor` interface. Metamodel-agnostic. |
| `builder-jcl-asm` | `…script.builder.jcl.asm`, `eclipse-plugin` | `AsmJclExtractor` — the ASM-side `JclExtractor`: walks `EOperation`s carrying script annotations, pulls out the JCL body and drives `builder-jcl` to produce the bound `Script`. |
| `model` | `…script.model`, `eclipse-plugin` | The metamodel and everything derived from it: `model/model/script.ecore` + `.genmodel`, the MWE2 workflow in `src/workflow/` that regenerates `src-gen/` builders and helpers, the EVL rules under `src/main/epsilon/validations/`, and the hand-written runtime (`ScriptUtils`, `ScriptEpsilonValidator`, the `ScriptModelAdapter` interface, validation rules, Eclipse activator). Only module keeping Epsilon: `ScriptEpsilonValidator` + Require-Bundle on Epsilon unchanged; adapters do not depend on it. 151 tests pass. See change: split-etl-artifacts. |
| `model-test` | `…script.model.test`, `jar` | The behavioural contract: `ScriptValidationTest` (EVL rules), `ScriptExecutionContextTest` (execution context wiring), `AsmBindingValidationTest` (ASM binding), and `AsmJclBuilderTest` (parameterized JCL-build scenarios over `src/test/model` fixtures, including the `ParameterizedQueryTest` resources). Declares `epsilon-runtime-execution` `${epsilon-runtime-version}` test scope explicitly (EVL tests; no longer transitive via `meta.asm.model`). See change: split-etl-artifacts. |
| `osgi` | `…script.osgi`, `bundle` | Repackages `model` with the Epsilon runtime for non-Eclipse OSGi containers, shipping `ScriptModelBundleTracker` (a Declarative Services component) which discovers bundles carrying the `Script-Models` manifest header and registers each as a `ScriptModel` service. |
| `osgi-itest` | `…script.osgi.itest`, `jar` | Pax Exam 4.13.5 tests booting an Apache Karaf 4.4.7 container to assert the bundle resolves, the services register and validation runs live — the check the unit tests structurally cannot make. |
| `feature` | `…script.feature`, `eclipse-feature` | Installable Eclipse feature for the core script model plugin. Descriptor-only, no sources. |
| `feature-adapter-script-asm` | `…script.adapter.asm.feature`, `eclipse-feature` | Installable Eclipse feature packaging the ASM adapter plugin. Descriptor-only. |
| `feature-adapter-script-esm` | `…script.adapter.esm.feature`, `eclipse-feature` | Installable Eclipse feature packaging the ESM adapter plugin. Descriptor-only. |
| `feature-builder-jcl` | `…script.builder.jcl.feature`, `eclipse-feature` | Installable Eclipse feature packaging the metamodel-agnostic JCL builder. Descriptor-only. |
| `feature-builder-jcl-asm` | `…script.builder.jcl.asm.feature`, `eclipse-feature` | Installable Eclipse feature packaging the ASM JCL extractor. Descriptor-only. |
| `site` | `…script.site`, `eclipse-repository` | Aggregates every feature above into the P2 update site published for "Install New Software" and consumed by downstream Tycho builds. Its category P2 URLs carry hardcoded versions (see `update-category-versions`). |

`targetdefinition/` is not a reactor module — it holds the Eclipse target
platform definition with version-dependent P2 repository URLs.

## Build commands

```bash
# Full build (all modules)
./mvnw clean install

# Build a single module
./mvnw clean install -pl model
./mvnw clean install -pl builder-jcl

# Run all unit tests
./mvnw clean test -pl model-test

# Run a single test class
./mvnw clean test -pl model-test -Dtest=ScriptValidationTest

# Run a single test method
./mvnw clean test -pl model-test -Dtest=AsmJclBuilderTest#testMethodName

# Run OSGi integration tests (requires prior full build)
./mvnw clean test -pl osgi-itest

# Update Eclipse target definition versions
./mvnw clean install -P update-target-versions -f targetdefinition/pom.xml

# Update site category versions
./mvnw clean install -P update-category-versions -f site/pom.xml

# Run parent-only (skip modules)
./mvnw clean install -DskipModules=true
```

### Maven profiles

| Profile | Purpose |
|---|---|
| `modules` | Active by default. Includes all 14 submodules. Disable with `-DskipModules=true`. |
| `sign-artifacts` | GPG-sign all artifacts using `sign-maven-plugin`. |
| `release-dummy` | Deploy to `/tmp` for testing the release process. |
| `release-judong` | Deploy to JUDO nexus (`nexus.judo.technology`). |
| `release-central` | Deploy to Maven Central via Sonatype OSSRH. Requires `sign-artifacts`. |
| `generate-github-asciidoc-diagrams` | Generate PNG diagrams from AsciiDoc using PlantUML. |
| `update-source-code-license` | Update EPL-2.0 license headers on all source files. |

## Technology stack

- **Eclipse EMF 2.12+** — Ecore metamodeling, code generation, resource management
- **Epsilon 2.8.0** — EVL validation rules
- **XText 2.39.0** — DSL infrastructure
- **MWE2** — code generation from Ecore via `model/src/workflow/generateModel.mwe2`
- **Lombok 1.18.48** — non-Eclipse modules only (Tycho incompatible)
- **Google Guava 30.0**; **SLF4J 2.0.16 + Logback 1.5.12** logging
- **Tycho 4.0.13** — Eclipse plugin / OSGi bundle builds
- **JUnit 5 (Jupiter)** with Hamcrest; **Pax Exam 4.13.5** on **Karaf 4.4.7**
- **JaCoCo 0.8.16** coverage; **SonarQube** static analysis in CI
- **Maven 3.9.4+** with wrapper (`./mvnw`); **GitHub Actions** CI/CD

### JUDO meta dependencies

`judo-meta-expression` (expression base for script expressions),
`judo-meta-jql` (JUDO Query Language), `judo-meta-jcl` (the language parsed by
`builder-jcl`), `judo-meta-asm` (ASM adapter target),
`judo-meta-esm` (ESM adapter target), `judo-meta-measure` (units of measure),
`judo-meta-psm` (Platform Specific Model).

The root `pom.xml` is the parent POM: the single `<revision>` property driving
all module versions, all dependency versions, plugin configuration and profile
definitions. Root-level `logback-test.xml` configures test logging. CI lives in
`.github/workflows/build.yml` (build, test, deploy, release) with a manual
`.github/workflows/release.yml`.

## Development environment

**Required:**
- Java 21 JDK
- Maven 3.9.4+ (or use `./mvnw`)
- BlackBelt nexus repository access (credentials in `~/.m2/settings.xml`)

**For Eclipse development:** m2e, Epsilon and Modeling Tools plugins; XTend,
XText, MWE and MWE2 features (for code generation).

**Maven `settings.xml`** must include:
```xml
<mirrors>
    <mirror>
        <id>blackbelt-nexus-mirror</id>
        <url>https://nexus.blackbelt.cloud/repository/maven</url>
        <mirrorOf>central</mirrorOf>
    </mirror>
</mirrors>
```

## Git workflow

- **Main branch:** `develop`; **release branch:** `master`
- **Versioning:** `1.0.2-SNAPSHOT` — a single `<revision>` property in the root POM
- **Branch naming:** `feature/JNG-xxx_summary`, `bugfix/JNG-xxx_summary`, `release/X.Y-betaN`
- **Commit rule:** every commit must reference a `JNG-xxx` JIRA ticket
- **CI versioning:** SNAPSHOT builds get computed versions like `1.0.2.20260125_182755_commitId_branchName`
- See [.github/CIFLOW.md](.github/CIFLOW.md) for detailed workflow diagrams

## Important notes

1. **`src-gen/` is generated code** — never edit files under a `src-gen/`
   directory. Regenerate via the MWE2 workflow or a full Maven build.
2. **Ecore path fixup** — after editing `script.ecore` in Eclipse, run
   the repository-root `replace-resource-path.sh` to convert relative paths back to
   `platform:/resource/` URIs. The metamodel cross-references
   `judo-meta-expression` classifiers by such URIs; a relative path breaks
   resolution for every consumer.
3. **Lombok exclusion** — Lombok is not used in the Eclipse plugin projects
   (`model`, `feature`, `site`) due to Tycho incompatibility; it is used in the
   adapter and builder modules.
4. **Version synchronization** — all module versions derive from the single
   `<revision>` property in the root POM. Tycho replaces `.qualifier` with the
   computed version at build time.
5. **OSGi bundle discovery** — bundles exposing Script models must carry a
   `Script-Models` manifest header of the form
   `file=model/name.model;name=model-name`.
6. **`ScriptModelAdapter` has 13 type parameters** — an implementation must bind
   every generic to the target metamodel's concrete types (e.g. `EClassifier`,
   `EClass`, … for ASM). Adding a type parameter breaks both adapters at once.
7. **Downstream contract.** `runtime/judo-script-codegen` consumes this
   metamodel per `OperationBinding` to emit Java. A new statement or expression
   classifier here is only half a feature — the transpiler must learn to emit
   it, or generation fails on the first model that uses it.

## Related documentation

- [README.md](README.md) — project overview, build instructions, architecture diagrams
- [.github/CIFLOW.md](.github/CIFLOW.md) — branching strategy and CI/CD workflow diagrams
- [model/model/README.md](model/model/README.md) — Ecore model editing notes and path fixup instructions

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.


## What Changes

Changes specific to `judo-meta-script` as part of the karaf45-jakarta-runtime feature.
See design.md and tasks.md for implementation details.
