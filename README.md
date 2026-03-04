# JUDO Script Meta Model

The JUDO Script Meta Model defines a platform-independent scripting language for the JUDO framework. It provides an Ecore-based metamodel that captures script structures — variable declarations, CRUD operations (add, assign, remove, delete, unset), control flow (if/while/for), function calls, and return statements — along with typed inputs and outputs.

This project acts as both an Eclipse plugin (with features and update sites) and a standalone OSGi bundle, making the metamodel usable inside Eclipse IDE, in OSGi containers like Apache Karaf, and in plain Maven-based Java projects.

## Module Architecture

The project is organized as a multi-module Maven build using Tycho for Eclipse/OSGi packaging. Each module serves a specific role in the metamodel lifecycle:

```mermaid
graph TD
    subgraph Core
        MODEL[model<br/>Ecore metamodel + generated Java]
    end

    subgraph Adapters
        ASM_ADAPTER[adapter-script-asm<br/>ASM metamodel adapter]
        ESM_ADAPTER[adapter-script-esm<br/>ESM metamodel adapter]
    end

    subgraph Builders
        BUILDER_JCL[builder-jcl<br/>JCL → Script builder]
        BUILDER_JCL_ASM[builder-jcl-asm<br/>ASM-specific JCL extractor]
    end

    subgraph OSGi
        OSGI[osgi<br/>OSGi bundle + Epsilon runtime]
    end

    subgraph Eclipse Features
        FEATURE[feature]
        FEATURE_ASM[feature-adapter-script-asm]
        FEATURE_ESM[feature-adapter-script-esm]
        FEATURE_JCL[feature-builder-jcl]
        FEATURE_JCL_ASM[feature-builder-jcl-asm]
        SITE[site<br/>P2 update site]
    end

    subgraph Tests
        MODEL_TEST[model-test<br/>JUnit 5 tests]
        OSGI_ITEST[osgi-itest<br/>Pax Exam integration tests]
    end

    ASM_ADAPTER --> MODEL
    ESM_ADAPTER --> MODEL
    BUILDER_JCL --> MODEL
    BUILDER_JCL_ASM --> BUILDER_JCL
    BUILDER_JCL_ASM --> ASM_ADAPTER
    OSGI --> MODEL
    MODEL_TEST -.->|tests| MODEL
    MODEL_TEST -.->|tests| BUILDER_JCL_ASM
    OSGI_ITEST -.->|tests| OSGI
    FEATURE --> MODEL
    FEATURE_ASM --> ASM_ADAPTER
    FEATURE_ESM --> ESM_ADAPTER
    FEATURE_JCL --> BUILDER_JCL
    FEATURE_JCL_ASM --> BUILDER_JCL_ASM
    SITE --> FEATURE
    SITE --> FEATURE_ASM
    SITE --> FEATURE_ESM
    SITE --> FEATURE_JCL
    SITE --> FEATURE_JCL_ASM
```

| Module | Type | Description |
|--------|------|-------------|
| `model` | Eclipse Plugin | Core Ecore metamodel (`script.ecore`), EMF-generated Java classes, MWE2-generated builders/helpers, and Epsilon EVL validation rules |
| `adapter-script-asm` | Maven JAR | Adapts the Script metamodel to the ASM (Assembly) metamodel using Ecore types (EClass, EAttribute, EReference) |
| `adapter-script-esm` | Maven JAR | Adapts the Script metamodel to the ESM (Entity Specification) metamodel using ESM types (Class, PrimitiveTypedElement, etc.) |
| `builder-jcl` | Maven JAR | Parses JCL (JUDO Control Language) and builds Script model instances, with hierarchical scoping and transformer registration |
| `builder-jcl-asm` | Maven JAR | ASM-specific implementation of `JclExtractor` that iterates EOperations with script annotations |
| `model-test` | Test | JUnit 5 tests covering validation, execution context, ASM binding, and JCL builder |
| `osgi` | OSGi Bundle | Repackages the model with Epsilon runtime integration and provides `ScriptModelBundleTracker` for automatic service registration |
| `osgi-itest` | Integration Test | Pax Exam tests running against Apache Karaf to verify OSGi bundle loading and service discovery |
| `feature` / `feature-*` | Eclipse Feature | Eclipse feature descriptors for P2 update site installation |
| `site` | Eclipse Update Site | Aggregates all features into a P2 update site |

## Script Metamodel Overview

The metamodel is defined in `model/model/script.ecore` and centered around the Script-Block-Statement hierarchy:

```mermaid
classDiagram
    class Script {
        +toString() String
    }
    class ScriptInput {
        +name: String
        +lowerBound: int
        +upperBound: int
        +immutable: boolean
    }
    class ScriptBlock {
        +name: String
        +toString() String
    }
    class ScriptStatement {
        <<abstract>>
    }
    class ScriptDeclaration
    class AddStatement {
        +embedded: boolean
    }
    class AssignStatement {
        +embedded: boolean
        +integerType: boolean
    }
    class RemoveStatement {
        +embedded: boolean
    }
    class CallStatement
    class ScriptForStatement
    class ScriptWhileStatement
    class ScriptIfStatement
    class ScriptReturnStatement
    class ScriptDeleteStatement
    class ScriptUnsetStatement {
        +embedded: boolean
    }
    class ReferenceActor {
        <<abstract>>
    }
    class ScriptExpressionReference

    Script *-- ScriptBlock : blocks
    Script *-- ScriptInput : inputs
    Script *-- ScriptInput : output
    Script *-- ScriptInput : thisInstance
    ScriptInput --> TypeName : typeName

    ScriptBlock --|> ScriptStatement
    ScriptBlock *-- ScriptStatement : statements

    ScriptDeclaration --|> ScriptStatement
    AddStatement --|> ScriptStatement
    AssignStatement --|> ScriptStatement
    RemoveStatement --|> ScriptStatement
    CallStatement --|> ScriptStatement
    ScriptForStatement --|> ScriptStatement
    ScriptWhileStatement --|> ScriptStatement
    ScriptIfStatement --|> ScriptStatement
    ScriptReturnStatement --|> ScriptStatement
    ScriptDeleteStatement --|> ScriptStatement
    ScriptUnsetStatement --|> ScriptStatement

    AddStatement ..|> ReferenceActor
    AssignStatement ..|> ReferenceActor
    RemoveStatement ..|> ReferenceActor
    ScriptForStatement ..|> ReferenceActor
    ScriptDeleteStatement ..|> ReferenceActor
    ScriptUnsetStatement ..|> ReferenceActor

    ScriptReturnStatement --> ScriptExpressionReference : value
    AddStatement --> ScriptExpressionReference : value
    AssignStatement --> ScriptExpressionReference : value
```

**Statement types at a glance:**

| Statement | Purpose | Key References |
|-----------|---------|----------------|
| `AddStatement` | Add an element to a collection reference | reference (via ReferenceActor), value |
| `AssignStatement` | Assign a value to a reference, with optional unit conversion | reference, value, unitDividend/unitDivisor |
| `RemoveStatement` | Remove an element from a collection reference | reference, value |
| `CallStatement` | Invoke an operation | call (ScriptOperationCall) |
| `ScriptForStatement` | Iterate over a collection | reference, variable, statement |
| `ScriptWhileStatement` | Loop with condition | condition, statement |
| `ScriptIfStatement` | Conditional branching | condition, ifBranch, elseBranch |
| `ScriptReturnStatement` | Return a value | value (ScriptExpressionReference) |
| `ScriptDeleteStatement` | Delete an object | reference |
| `ScriptUnsetStatement` | Unset/clear a reference | reference |

## Build Lifecycle

```mermaid
flowchart LR
    subgraph Standard["Maven Build"]
        V[validate] --> C[compile]
        C --> T[test]
        T --> P[package]
        P --> VR[verify]
        VR --> I[install]
    end

    subgraph Plugins["Key Plugins"]
        MWE2[MWE2 Workflow<br/>Code Generation]
        TYCHO[Tycho<br/>Eclipse Packaging]
        BUNDLE[Maven Bundle Plugin<br/>OSGi Manifest]
        FLATTEN[Flatten Plugin<br/>POM Deployment]
        REPLACER[Replacer Plugin<br/>Version Placeholders]
    end

    C --> MWE2
    P --> TYCHO
    P --> BUNDLE
    I --> FLATTEN

    subgraph Profiles["Maven Profiles"]
        MODULES[modules<br/>default - all submodules]
        SIGN[sign-artifacts<br/>GPG signing]
        JUDONG[release-judong<br/>JUDO nexus]
        CENTRAL[release-central<br/>Maven Central]
        DUMMY[release-dummy<br/>test to /tmp]
    end
```

## Compilation

### Prerequisites

- **Java 21** JDK
- **Maven 3.9.4+** (or use the included Maven wrapper `./mvnw`)
- BlackBelt nexus repository access (see [Maven Settings](#maven-settings) below)

### Building

```bash
# Full build using Maven wrapper
./mvnw clean install

# Standard Maven (if installed)
mvn clean install
```

The build uses Tycho to produce Eclipse plugin artifacts alongside standard Maven JARs.

### Running Tests

Tests in `model-test` use JUnit 5 with Hamcrest matchers. Integration tests in `osgi-itest` use Pax Exam with Apache Karaf.

```bash
# Unit tests only
./mvnw clean test -pl model-test

# OSGi integration tests (requires prior full build)
./mvnw clean test -pl osgi-itest
```

### Code Generation in Eclipse

To regenerate model code from within Eclipse, run as MWE2 Workflow:

```
hu.blackbelt.judo.meta.script.model project → src/workflow/generateModel.mwe2
```

Requires the XTend, XText, MWE, and MWE2 Eclipse features.

## External Dependencies

```mermaid
graph LR
    subgraph External["External Frameworks"]
        EMF[Eclipse EMF 2.12+<br/>Metamodeling]
        EPSILON[Epsilon 2.8<br/>Model Validation]
        XTEXT[XText 2.39<br/>DSL Support]
        MWE2[MWE2<br/>Code Generation]
        KARAF[Apache Karaf 4.4.7<br/>OSGi Container]
    end

    subgraph JUDO["JUDO Meta Libraries"]
        EXPR[judo-meta-expression<br/>Expression metamodel]
        JQL[judo-meta-jql<br/>Query language]
        JCL[judo-meta-jcl<br/>Control language]
        ASM_META[judo-meta-asm<br/>Assembly metamodel]
        ESM_META[judo-meta-esm<br/>Entity specification]
        MEASURE[judo-meta-measure<br/>Units of measure]
        PSM[judo-meta-psm<br/>Platform-specific model]
    end

    subgraph Project["This Project"]
        MODEL_MOD[model]
        ADAPTER_ASM[adapter-script-asm]
        ADAPTER_ESM[adapter-script-esm]
        BUILDER[builder-jcl]
    end

    MODEL_MOD --> EMF
    MODEL_MOD --> EPSILON
    MODEL_MOD --> EXPR
    ADAPTER_ASM --> ASM_META
    ADAPTER_ESM --> ESM_META
    BUILDER --> JCL
    BUILDER --> JQL
    BUILDER --> MEASURE
```

## Version Policy

This project bridges two versioning worlds:

| Ecosystem | SNAPSHOT Convention | Example |
|-----------|-------------------|---------|
| Maven | `1.0.2-SNAPSHOT` | Standard Maven snapshot |
| Eclipse/OSGi | `1.0.2.qualifier` | Tycho replaces `qualifier` at build time |

The CI build replaces both SNAPSHOT and qualifier with a computed version: `{base}.{date}_{commitId}_{branchName}`. For example, version `1.0.2-SNAPSHOT` on the develop branch at commit 40 becomes `1.0.2.develop_40`.

All module versions are controlled by the single `<revision>` property in the root POM.

## Maven Settings

The build requires access to the BlackBelt nexus repository. Add the following to your `~/.m2/settings.xml`:

```xml
<servers>
    <server>
        <id>blackbelt-nexus-mirror</id>
        <username>${env.BLACKBELT_NEXUS_USERNAME}</username>
        <password>${env.BLACKBELT_NEXUS_PASSWORD}</password>
    </server>
</servers>

<mirrors>
    <mirror>
        <id>blackbelt-nexus-mirror</id>
        <name>blackbelt-nexus-mirror</name>
        <url>https://nexus.blackbelt.cloud/repository/maven</url>
        <mirrorOf>central</mirrorOf>
    </mirror>
</mirrors>
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Active by default. Includes all submodules. Disable with `-DskipModules=true` to run parent-only operations. |
| `sign-artifacts` | GPG-signs all artifacts. Requires GPG key configured in `settings.xml`. |
| `release-dummy` | Deploys to `/tmp` for testing the release process. |
| `release-judong` | Deploys to JUDO nexus (`nexus.judo.technology`). |
| `release-central` | Deploys to Maven Central via Sonatype OSSRH. Requires `sign-artifacts`. |
| `generate-github-asciidoc-diagrams` | Generates PNG diagrams from AsciiDoc using PlantUML. |
| `update-source-code-license` | Updates EPL-2.0 license headers on source files. |

## Eclipse Installation

The P2 update site produced by the `site` module can be installed directly into Eclipse:

1. Go to **Help > Install New Software**
2. Add the URL from the [GitHub Releases](https://github.com/BlackBeltTechnology/judo-meta-script/releases) page, or point to an uncompressed ZIP of the site artifact
3. Select the desired features and complete installation

> **Note:** The Eclipse target definition encodes version-specific P2 repository URLs. When dependency versions change, run `./mvnw clean install -P update-target-versions -f targetdefinition/pom.xml` to regenerate them.

## Troubleshooting

### JUnit in Eclipse

Tycho does not automatically add JUnit to the classpath. The workaround is a `Required-Bundle` entry in the MANIFEST for JUnit. See [Eclipse Bug 534587](https://bugs.eclipse.org/bugs/show_bug.cgi?id=534587).

### Lombok

Tycho does not support Lombok generation directly ([lombok#285](https://github.com/rzwitserloot/lombok/issues/285)). Lombok is therefore not used in Eclipse plugin projects — all model code is EMF-generated instead.

### Tycho Repository References

Tycho 1.4.0 and below does not handle repository references inside site definitions, so all referenced plugin sites must be added manually. See [Eclipse Bug 453708](https://bugs.eclipse.org/bugs/show_bug.cgi?id=453708).
