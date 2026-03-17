# JUDO Script Meta Model - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/judo-meta-script
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21 (JavaSE-21)
**Build System:** Maven 3.9.4+ with Tycho 4.0.13 for Eclipse/OSGi packaging

1. Defines the **Script metamodel** in Ecore (`model/model/script.ecore`) — a typed scripting language with CRUD operations (add, assign, remove, delete, unset), control flow (if/while/for), function calls, variable declarations, and return statements.
2. Provides **platform-specific adapters** that translate the Script metamodel to ASM (Assembly) and ESM (Entity Specification) target metamodels via the generic `ScriptModelAdapter` interface.
3. Implements a **JCL script builder** that parses JUDO Control Language and constructs Script model instances with hierarchical scoping, transformer registration, and error accumulation.
4. Ships as both an **Eclipse plugin** (with P2 update site features) and a standalone **OSGi bundle** with automatic bundle tracking and service registration.
5. Validates script models using **Epsilon EVL** rules that check return statement cardinality and type compatibility.

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
judo-meta-script/
├── model/                          # Core Eclipse plugin: Ecore metamodel + generated Java
│   ├── model/script.ecore          # The metamodel definition
│   ├── src/main/java/              # Hand-written runtime, adapters, utils
│   ├── src-gen/                    # EMF-generated code (DO NOT edit)
│   └── src/main/epsilon/           # EVL validation rules
├── adapter-script-asm/             # ASM metamodel adapter implementation
├── adapter-script-esm/             # ESM metamodel adapter implementation
├── builder-jcl/                    # JCL → Script builder (platform-independent)
├── builder-jcl-asm/                # ASM-specific JCL extractor
├── model-test/                     # JUnit 5 unit tests
├── osgi/                           # OSGi bundle with ScriptModelBundleTracker
├── osgi-itest/                     # Pax Exam integration tests on Karaf
├── feature/                        # Eclipse feature descriptor
├── feature-adapter-script-asm/     # Feature for ASM adapter
├── feature-adapter-script-esm/     # Feature for ESM adapter
├── feature-builder-jcl/            # Feature for JCL builder
├── feature-builder-jcl-asm/        # Feature for ASM JCL builder
├── site/                           # P2 Eclipse update site aggregator
├── targetdefinition/               # Eclipse target platform definition
├── .github/workflows/              # CI/CD GitHub Actions
└── pom.xml                         # Parent POM with all dependency versions
```

## Core Modules

### Metamodel Layer

| Module | Type | Purpose |
|--------|------|---------|
| `model/` | Eclipse Plugin | Core Ecore metamodel (`script.ecore`), EMF-generated Java classes in `src-gen/`, MWE2-generated builders/helpers, Epsilon EVL validation rules, and hand-written runtime classes (`ScriptUtils`, `ScriptEpsilonValidator`, `ScriptModelAdapter` interface) |

### Adapter Layer

| Module | Type | Purpose |
|--------|------|---------|
| `adapter-script-asm/` | Maven JAR | `AsmScriptModelAdapter` — implements `ScriptModelAdapter` using Ecore types (`EClassifier`, `EClass`, `EAttribute`, `EReference`, `EOperation`, `EParameter`) for the ASM metamodel |
| `adapter-script-esm/` | Maven JAR | `EsmScriptModelAdapter` — implements `ScriptModelAdapter` using ESM types (`NamespaceElement`, `Class`, `PrimitiveTypedElement`, `ReferenceTypedElement`, `Operation`, `Parameter`) |

### Builder Layer

| Module | Type | Purpose |
|--------|------|---------|
| `builder-jcl/` | Maven JAR | `JclScriptBuilder` — parses JCL and builds Script models with hierarchical scoping (`JclScriptBuildingContext`), registers JCL-specific transformers for navigation, unary operations, spawn, and object selectors. Defines `JclExtractor` interface. |
| `builder-jcl-asm/` | Maven JAR | `AsmJclExtractor` — ASM-specific implementation of `JclExtractor` that iterates `EOperation`s with script annotations to extract and build scripts |

### OSGi Layer

| Module | Type | Purpose |
|--------|------|---------|
| `osgi/` | OSGi Bundle | Repackages the model with Epsilon runtime integration. Provides `ScriptModelBundleTracker` (OSGi Declarative Services component) that automatically discovers bundles with `Script-Models` manifest headers and registers `ScriptModel` services. |
| `osgi-itest/` | Integration Test | Pax Exam tests that verify OSGi bundle loading, service registration, and model validation inside an Apache Karaf container |

### Test Layer

| Module | Type | Purpose |
|--------|------|---------|
| `model-test/` | JUnit 5 | `ScriptValidationTest` (Epsilon EVL validation), `ScriptExecutionContextTest` (execution context), `AsmBindingValidationTest` (ASM binding), `AsmJclBuilderTest` (JCL builder with parameterized scenarios) |

### Eclipse Distribution

| Module | Type | Purpose |
|--------|------|---------|
| `feature/` | Eclipse Feature | Base feature descriptor for the script model |
| `feature-adapter-script-asm/` | Eclipse Feature | Feature for ASM adapter |
| `feature-adapter-script-esm/` | Eclipse Feature | Feature for ESM adapter |
| `feature-builder-jcl/` | Eclipse Feature | Feature for JCL builder |
| `feature-builder-jcl-asm/` | Eclipse Feature | Feature for ASM JCL builder |
| `site/` | P2 Update Site | Aggregates all features into an installable Eclipse update site |

## Technology Stack

### Core Technologies
- **Eclipse EMF 2.12+** — Ecore metamodeling, code generation, resource management
- **Epsilon 2.8.0** — EVL model validation rules
- **XText 2.39.0** — DSL infrastructure
- **MWE2 (Modeling Workflow Engine)** — Code generation from Ecore via `src/workflow/generateModel.mwe2`
- **Lombok 1.18.34** — Boilerplate reduction (non-Eclipse modules only; Tycho incompatible)
- **Google Guava 30.0** — Collection and utility support
- **SLF4J 2.0.16 + Logback 1.5.12** — Logging

### JUDO Meta Dependencies
- `judo-meta-expression` — Expression metamodel (base for script expressions)
- `judo-meta-jql` — JUDO Query Language
- `judo-meta-jcl` — JUDO Control Language (parsed by builder-jcl)
- `judo-meta-asm` — Assembly metamodel (target for ASM adapter)
- `judo-meta-esm` — Entity Specification Model (target for ESM adapter)
- `judo-meta-measure` — Units of measure support
- `judo-meta-psm` — Platform-Specific Model

### Build & Quality
- **Maven 3.9.4+** with Maven wrapper (`./mvnw`)
- **Tycho 4.0.13** — Eclipse plugin/OSGi bundle builds
- **JUnit 5 (Jupiter)** with Hamcrest matchers
- **Pax Exam 4.13.5** — OSGi integration testing on Karaf 4.4.7
- **JaCoCo 0.8.12** — Code coverage
- **SonarQube** — Static analysis (CI integration)
- **GitHub Actions** — CI/CD workflows

## Build Commands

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

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Active by default. Includes all 14 submodules. Disable with `-DskipModules=true`. |
| `sign-artifacts` | GPG-sign all artifacts using `sign-maven-plugin`. |
| `release-dummy` | Deploy to `/tmp` for testing the release process. |
| `release-judong` | Deploy to JUDO nexus (`nexus.judo.technology`). |
| `release-central` | Deploy to Maven Central via Sonatype OSSRH. Requires `sign-artifacts`. |
| `generate-github-asciidoc-diagrams` | Generate PNG diagrams from AsciiDoc using PlantUML. |
| `update-source-code-license` | Update EPL-2.0 license headers on all source files. |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM with `<revision>` property controlling all module versions, all dependency versions, plugin configurations, and profile definitions |
| `model/model/script.ecore` | The Ecore metamodel definition — source of truth for all generated code |
| `model/model/script.genmodel` | EMF GenModel configuration controlling Java code generation |
| `model/src/workflow/generateModel.mwe2` | MWE2 workflow that drives EMF code generation |
| `model/src/main/epsilon/validations/script.evl` | Entry point for Epsilon EVL validation rules |
| `model/src/main/epsilon/validations/script/binding.evl` | Validation constraints for return statement cardinality and type checking |
| `.github/workflows/build.yml` | Main CI build, test, deploy, and release workflow |
| `.github/workflows/release.yml` | Manual release workflow |
| `targetdefinition/` | Eclipse target platform with P2 repository URLs (version-dependent) |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.9.4+ (or use `./mvnw`)
- BlackBelt nexus repository access (credentials in `~/.m2/settings.xml`)

**For Eclipse development:**
- m2e, Epsilon, and Modeling Tools plugins
- XTend, XText, MWE, and MWE2 features (for code generation)

**Maven settings.xml** must include:
```xml
<mirrors>
    <mirror>
        <id>blackbelt-nexus-mirror</id>
        <url>https://nexus.blackbelt.cloud/repository/maven</url>
        <mirrorOf>central</mirrorOf>
    </mirror>
</mirrors>
```

## Git Workflow

- **Main Branch:** `develop`
- **Release Branch:** `master`
- **Versioning:** `1.0.2-SNAPSHOT` (single `<revision>` property in root POM)
- **Branch naming:** `feature/JNG-xxx_summary`, `bugfix/JNG-xxx_summary`, `release/X.Y-betaN`
- **Commit rule:** Every commit must reference a `JNG-xxx` JIRA ticket
- **CI versioning:** SNAPSHOT builds get computed versions like `1.0.2.20260125_182755_commitId_branchName`
- See [.github/CIFLOW.md](.github/CIFLOW.md) for detailed workflow diagrams

## Important Notes

1. **`src-gen/` is generated code** — never edit files in `src-gen/` directories. Regenerate via MWE2 workflow or full Maven build.
2. **Ecore path fixup** — after editing `script.ecore` in Eclipse, run `model/model/replace-resource-path.sh` to convert relative paths to `platform:/resource/` URIs.
3. **Lombok exclusion** — Lombok is not used in Eclipse plugin projects (model, feature, site) due to Tycho incompatibility. It is only used in adapter and builder modules.
4. **Version synchronization** — all module versions are driven by the single `<revision>` property in the root POM. Tycho replaces `.qualifier` with the computed version at build time.
5. **OSGi bundle discovery** — bundles exposing Script models must include a `Script-Models` manifest header in the format `file=model/name.model;name=model-name`.
6. **ScriptModelAdapter has 13 type parameters** — implementations must bind all generic types to the target metamodel's specific types (e.g., `EClassifier`, `EClass`, etc. for ASM).

## Related Documentation

- [README.md](README.md) — Project overview, build instructions, and architecture diagrams
- [.github/CIFLOW.md](.github/CIFLOW.md) — Branching strategy and CI/CD workflow diagrams
- [model/model/README.md](model/model/README.md) — Ecore model editing notes and path fixup instructions
