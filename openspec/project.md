# Project Context

## Purpose
JUDO Meta Script is a metamodel project that defines Script metamodels for the JUDO platform. It provides:
1. Script metamodel definition via EMF/Ecore
2. Code generation from the model using MWE2 workflows
3. EVL (Epsilon Validation Language) based model validation
4. Eclipse plugin, OSGi standalone runtime, and P2 distribution

## Tech Stack
- **Java 21** - Core language
- **Eclipse Modeling Framework (EMF)** 2.38.0+ - Metamodel foundation
- **Ecore** - Model definition language
- **MWE2** (Model Workflow Engine) - Code generation workflows
- **Epsilon** 2.8.0 - Model validation and transformation
- **Tycho** 4.0.13 - Eclipse plugin build
- **Maven** 3.9.4+ with wrapper - Build system
- **Lombok** 1.18.34 - Annotation processing
- **JUnit 5** - Testing framework
- **SLF4J/Logback** - Logging

## Project Conventions

### Code Style
- Java code uses standard Eclipse formatter
- EMF-generated code follows GenModel patterns
- Validation rules follow EVL/Epsilon conventions
- Use Lombok annotations where appropriate

### Architecture Patterns
- **Metamodel Definition:** Ecore-based, located in `model/model/`
- **Validation Rules:** EVL scripts in `model/src/main/epsilon/validations/`
- **OSGi Packaging:** Repackaged in `osgi/` module with Felix Bundle Plugin
- **Eclipse Features:** Distributed via P2 update site

### Testing Strategy
- Unit tests in `model-test/` module
- OSGi integration tests with Pax Exam in `osgi-itest/`
- Tests use JUnit 5 with parameterized tests for dual validation (EVL/Java)

### Git Workflow
- Main development branch: `develop`
- Versioning: SNAPSHOT-based development (currently 1.0.2-SNAPSHOT)
- Version placeholder: `$VERSION_PLACEHOLDER$` in model metadata
- CI/CD via Wercker with Maven Central and P2 deployment

## Domain Context
- **Script Model:** Defines script bindings and operations for JUDO applications
- **Related Models:** Works with ESM, ASM, PSM, Expression, and Measure models
- **Validation:** Ensures script model integrity via constraints on OperationBinding

## Important Constraints
- Eclipse/Tycho build constraints must be respected
- EMF/Ecore patterns must be followed for model code
- Both EVL and Java validation must produce identical results
- OSGi compatibility required for all runtime code

## External Dependencies
- **judo-meta-esm** - Expression Specific Model
- **judo-meta-asm** - Application Specific Model
- **judo-meta-psm** - Platform Specific Model
- **judo-meta-expression** - Expression Model
- **judo-meta-measure** - Measure Model
- **judo-zeta** - Zeta validation framework (to be integrated)
