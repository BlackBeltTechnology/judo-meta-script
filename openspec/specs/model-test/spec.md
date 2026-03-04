# model-test Specification

## Purpose
Provides the JUnit 5 test suite validating the Script metamodel's runtime behavior, Epsilon EVL validation, ASM binding correctness, and JCL builder functionality.

## Architecture
Test classes in `hu.blackbelt.judo.meta.script`:
- `ScriptValidationTest` — loads script models and runs Epsilon EVL validation, checking for expected errors/warnings
- `ScriptExecutionContextTest` — tests the ExecutionContext setup for script model operations
- `AsmBindingValidationTest` — validates ASM-specific binding constraints on scripts
- `AsmJclBuilderTest` — end-to-end JCL → Script building tests with parameterized scenarios

Uses JUnit 5 (Jupiter), Hamcrest matchers, and loads models from test resources.

## Requirements

### Requirement: EVL validation test coverage
ScriptValidationTest SHALL load script model fixtures and execute Epsilon EVL validation, asserting that the expected set of errors and warnings are produced.

#### Scenario: Valid script model
- **GIVEN** a well-formed script model loaded from test resources
- **WHEN** `ScriptEpsilonValidator.validateScript()` is executed
- **THEN** no errors are reported

#### Scenario: Invalid return cardinality
- **GIVEN** a script model where return statements violate cardinality constraints
- **WHEN** EVL validation is executed
- **THEN** the expected cardinality error messages are reported

### Requirement: ASM binding validation
AsmBindingValidationTest SHALL verify that scripts bound to ASM operations have correct type bindings and reference resolutions.

#### Scenario: Correct ASM binding
- **GIVEN** a script with return statements matching the ASM operation's return type
- **WHEN** validation is run
- **THEN** no binding errors are reported

### Requirement: JCL builder end-to-end tests
AsmJclBuilderTest SHALL test the full pipeline of parsing JCL, building Script models via AsmJclExtractor, and verifying the resulting script structure.

#### Scenario: Builder produces correct statement types
- **GIVEN** JCL source with assignments, conditionals, and loops
- **WHEN** the builder processes the source
- **THEN** the resulting Script contains AssignStatement, ScriptIfStatement, and ScriptForStatement instances in the correct structure

### Requirement: Execution context setup
ScriptExecutionContextTest SHALL verify that the script execution context (resource set, model loading) is correctly initialized.

#### Scenario: Context initialization
- **WHEN** a ScriptExecutionContext is created from a model URI
- **THEN** the resource set is populated and the script model is accessible
