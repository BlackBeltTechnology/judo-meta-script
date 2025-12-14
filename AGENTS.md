<!-- OPENSPEC:START -->
# OpenSpec Instructions

These instructions are for AI assistants working in this project.

Always open `@/openspec/AGENTS.md` when the request:
- Mentions planning or proposals (words like proposal, spec, change, plan)
- Introduces new capabilities, breaking changes, architecture shifts, or big performance/security work
- Sounds ambiguous and you need the authoritative spec before coding

Use `@/openspec/AGENTS.md` to learn:
- How to create and apply change proposals
- Spec format and conventions
- Project structure and guidelines

Keep this managed block so 'openspec update' can refresh the instructions.

<!-- OPENSPEC:END -->

# JUDO Meta Script - Project Documentation

## Project Overview

**Repository:** BlackBeltTechnology/judo-meta-script
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven 3.9.4+ with Tycho (Eclipse build tooling)

This project contains the Script meta model for the JUDO platform. It acts as an Eclipse plugin with features and sites, and can be used standalone and in standard OSGi (without Eclipse).

Key capabilities:
1. **Defines** a Script metamodel via EMF/Ecore for operation binding and scripting
2. **Generates** Java code from the model using MWE2 workflows
3. **Provides** both Eclipse UI and OSGi standalone runtime
4. **Validates** models using dual validation (EVL and Java-based)
5. **Distributes** via both Maven Central and Eclipse P2 repositories

## Directory Structure

```
judo-meta-script/
├── model/                          # Core Script metamodel (Ecore)
│   └── src/main/
│       ├── epsilon/validations/    # EVL validation rules
│       └── java/.../validation/    # Java validation rules (Zeta framework)
├── model-test/                     # Unit tests for metamodel and validation
├── osgi/                           # OSGi bundle repackaging
├── osgi-itest/                     # OSGi integration tests (Pax Exam)
├── adapter-script-asm/             # ASM adapter for Script
├── adapter-script-esm/             # ESM adapter for Script
├── builder-jcl/                    # JCL builder
├── builder-jcl-asm/                # JCL ASM builder
├── feature/                        # Eclipse feature (model)
├── feature-adapter-script-asm/     # ASM adapter feature
├── feature-adapter-script-esm/     # ESM adapter feature
├── feature-builder-jcl/            # JCL builder feature
├── feature-builder-jcl-asm/        # JCL ASM builder feature
├── site/                           # Eclipse P2 update site
├── targetdefinition/               # P2 repository definitions
├── docs/                           # Documentation
│   └── validation/                 # Validation framework documentation
└── openspec/                       # OpenSpec change management
```

## Core Modules

### Model Definition Layer

| Module | Type | Purpose |
|--------|------|---------|
| `model/` | eclipse-plugin | Core Script metamodel via Ecore. Generates EMF code, builders, helpers. Contains EVL and Java validation rules. |
| `model-test/` | test | Unit tests and validation tests using JUnit 5 with parameterized dual validation |

### Runtime/OSGi Layer

| Module | Type | Purpose |
|--------|------|---------|
| `osgi/` | bundle | Repackages model for OSGi environments using Apache Felix Bundle Plugin |
| `osgi-itest/` | test | Pax Exam integration tests for Karaf container |

### Adapter Layer

| Module | Type | Purpose |
|--------|------|---------|
| `adapter-script-asm/` | bundle | ASM (Architecture Specific Model) adapter for Script |
| `adapter-script-esm/` | bundle | ESM (Entity Specific Model) adapter for Script |

### Builder Layer

| Module | Type | Purpose |
|--------|------|---------|
| `builder-jcl/` | bundle | JCL (JUDO Component Language) builder |
| `builder-jcl-asm/` | bundle | JCL ASM builder |

### Distribution Layer

| Module | Type | Purpose |
|--------|------|---------|
| `feature/` | eclipse-feature | Bundles model and plugins |
| `feature-*` | eclipse-feature | Additional adapter and builder features |
| `site/` | eclipse-repository | P2 update site for Eclipse distribution |

## Script Metamodel Structure

The Script metamodel defines elements for operation binding and scripting:

| Element | Purpose |
|---------|---------|
| `Script` | Root script container with blocks and output definition |
| `ScriptBlock` | Container for script statements |
| `OperationBinding` | Binds a script to an operation with type and name |
| `ScriptStatement` | Base for all script statements |
| `ScriptReturnStatement` | Return statement with value expression |
| `ScriptIfStatement` | Conditional branching |
| `ScriptExpressionReference` | Reference to an expression |

## Validation Framework

The Script model supports **dual validation** using both EVL and Java:

### EVL Validation
- **Location:** `model/src/main/epsilon/validations/`
- **Entry point:** `script.evl`
- **Rules:** `script/binding.evl`

### Java Validation (Zeta Framework)
- **Location:** `model/src/main/java/hu/blackbelt/judo/meta/script/validation/`
- **Entry point:** `ScriptValidator.java`
- **Rules:** `rules/OperationBindingValidations.java`
- **Constants:** `ScriptValidationConstants.java`

### Validation Rules

| Constraint | Description | Severity |
|------------|-------------|----------|
| `ScriptReturnStatementCardinalityIsValid` | Single-valued operations must have single-valued return statements | ERROR |
| `ScriptReturnStatementCardinalityIsValidCollection` | Collection operations must have collection return statements | ERROR |
| `ScriptReturnTypeIsValid` | Return statement types must match operation return types | ERROR |

### Zeta Framework Documentation
For detailed information about the Zeta validation framework:
- [Zeta Validation Getting Started](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/getting-started.md)
- [Zeta Validation User Guide](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/user-guide/)
- [Zeta Annotation Reference](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/reference/annotations.md)

## Technology Stack

### Core Technologies
- **Eclipse Modeling Framework (EMF)** - Metamodel foundation
- **Ecore** - Model definition language
- **MWE2** (Model Workflow Engine) - Code generation workflows
- **Epsilon** - Model validation (EVL) and transformation
- **Tycho** - Eclipse plugin build
- **Zeta Validation Framework** - Native Java validation with annotations

### Runtime
- **Apache Karaf** - OSGi container
- **Apache Felix** - OSGi bundle plugin
- **Pax Exam** - OSGi testing

### Build & Quality
- **Maven** 3.9.4+ with wrapper
- **JaCoCo** - Code coverage
- **Lombok** - Annotation processing
- **JUnit 5** - Testing with parameterized tests

## Build Commands

```bash
# Standard build
mvn clean install
# or with wrapper
./mvnw clean install

# Memory requirements (configured in .mvn/jvm.config)
# -Xms1024m -Xmx2048m
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Includes all submodules (default) |
| `sign-artifacts` | GPG signing for release |
| `release-central` | Maven Central deployment |
| `release-blackbelt` | BlackBelt Nexus deployment |
| `update-target-versions` | Version substitution in target definitions |
| `update-category-versions` | Version substitution in P2 site |

## Code Generation Flow

1. **MWE2 Workflow** (`model/src/workflow/generateModel.mwe2`)
   - Generates EMF code from Script Ecore model
   - Produces GenModel-based Java classes
   - Generates builders and helpers

2. **Model Compilation**
   - Tycho compiles eclipse-plugin modules
   - OSGi bundle compilation with Felix

3. **Feature/Site Building**
   - P2 metadata generation
   - Feature packaging
   - Update site assembly

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM with module definitions and plugin management |
| `.mvn/jvm.config` | JVM arguments for Maven build |
| `.mvn/extensions.xml` | Maven extensions |
| `model/model/script.ecore` | Core Script metamodel definition |
| `model/model/script.genmodel` | EMF code generation model |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.9.4+
- Eclipse IDE with:
  - m2e (Maven integration)
  - Epsilon plugin
  - Modeling tools
  - Xtext/Xtend plugins

## Git Workflow

- **Main Branch:** `develop`
- **Versioning:** SNAPSHOT-based development
- **Version Placeholder:** `$VERSION_PLACEHOLDER$` in model metadata
- **Release Process:** CI/CD via Wercker with Maven Central and P2 deployment

## Important Notes

1. **Understand EMF/Ecore patterns** before modifying model code
2. **Respect Tycho build constraints** when modifying Eclipse plugins
3. **Validation rules** - Two implementations available:
   - **EVL (Epsilon):** Located in `model/src/main/epsilon/validations/`
   - **Java Validation (Zeta):** Located in `model/src/main/java/hu/blackbelt/judo/meta/script/validation/`
   - Both validators produce identical results and are tested together
   - See `docs/validation/java-validation-framework.md` for Java framework documentation
4. **Use OpenSpec for significant changes** - See `openspec/AGENTS.md` for proposal workflow

## Related Documentation

- `README.md` - Project overview
- `AGENTS.md` - Detailed project documentation for AI assistants
- `openspec/AGENTS.md` - OpenSpec workflow for spec-driven development
- `openspec/project.md` - Project conventions for OpenSpec
- `docs/validation/README.md` - Validation rules overview
- `docs/validation/java-validation-framework.md` - Script-specific Java validation documentation
- [Zeta Validation Documentation](https://github.com/BlackBeltTechnology/judo-zeta/tree/develop/docs/validation) - Complete Zeta framework documentation
