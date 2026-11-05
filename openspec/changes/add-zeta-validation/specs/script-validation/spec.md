# Script Validation Capability

## ADDED Requirements

### Requirement: Java-based Validation Framework
The system SHALL provide a native Java validation framework as an alternative to EVL-based validation, using the Zeta validation framework from `judo-zeta`.

#### Scenario: Java validator instantiation
- **WHEN** the ScriptValidator class is invoked
- **THEN** it SHALL register all validation rules from annotated classes
- **AND** it SHALL create a ValidationContext with ScriptUtils

#### Scenario: Validation execution
- **WHEN** validation is executed on a Script model
- **THEN** it SHALL iterate over all model elements
- **AND** it SHALL apply matching validation rules based on element type
- **AND** it SHALL collect and return all validation results

### Requirement: ScriptReturnStatementCardinalityIsValid Constraint
The system SHALL validate that single-valued operations have return statements with single-valued references.

#### Scenario: Single-valued operation with single-valued return
- **WHEN** an OperationBinding references an operation with upperBound = 1
- **AND** all return statements in the script have single-valued references
- **THEN** validation SHALL pass

#### Scenario: Single-valued operation with collection return (error)
- **WHEN** an OperationBinding references an operation with upperBound = 1
- **AND** one or more return statements have collection references (isMany = true)
- **THEN** validation SHALL fail with constraint name "ScriptReturnStatementCardinalityIsValid"
- **AND** the message SHALL indicate "One or more return statement don't match the output cardinality of operation"

### Requirement: ScriptReturnStatementCardinalityIsValidCollection Constraint
The system SHALL validate that collection operations have return statements with collection references.

#### Scenario: Collection operation with collection return
- **WHEN** an OperationBinding references an operation with upperBound != 1
- **AND** all return statements in the script have collection references
- **THEN** validation SHALL pass

#### Scenario: Collection operation with single-valued return (error)
- **WHEN** an OperationBinding references an operation with upperBound != 1
- **AND** one or more return statements have single-valued references
- **THEN** validation SHALL fail with constraint name "ScriptReturnStatementCardinalityIsValidCollection"
- **AND** the message SHALL indicate "One or more return statement don't match the output cardinality of operation"

### Requirement: ScriptReturnTypeIsValid Constraint
The system SHALL validate that return statement types match operation return types.

#### Scenario: Matching return type
- **WHEN** an OperationBinding has return statements
- **AND** each return statement's object type matches or is a subtype of the operation return type
- **THEN** validation SHALL pass

#### Scenario: Mismatched return type (error)
- **WHEN** an OperationBinding has return statements
- **AND** one or more return statements have types that are not assignable to the operation return type
- **THEN** validation SHALL fail with constraint name "ScriptReturnTypeIsValid"
- **AND** the message SHALL indicate "One or more return statement don't match the output type of operation"

### Requirement: Validation Constants
The system SHALL use string constants for all constraint names, error messages, and guard method names to enable compile-time checking and easy refactoring.

#### Scenario: Constant usage
- **WHEN** validation code references a constraint name
- **THEN** it SHALL use a constant from ScriptValidationConstants class
- **AND** the constant value SHALL match the EVL constraint name exactly

### Requirement: Dual Validation Testing
The test infrastructure SHALL support running identical test cases against both EVL and Java validators using parameterized tests.

#### Scenario: Parameterized test execution
- **WHEN** a validation test is executed
- **THEN** it SHALL run with ValidatorType.EVL
- **AND** it SHALL run with ValidatorType.JAVA
- **AND** both executions SHALL expect identical validation results

#### Scenario: Validation parity
- **WHEN** the same model is validated by EVL and Java validators
- **THEN** the constraint names in validation results SHALL be identical
- **AND** the error/warning severity SHALL be identical

### Requirement: Performance Benchmarking
The system SHALL provide performance benchmarks comparing EVL and Java validation on large models.

#### Scenario: Benchmark with 10,000+ elements
- **WHEN** a performance test is executed
- **THEN** it SHALL generate a model with at least 10,000 elements
- **AND** it SHALL measure EVL validation time
- **AND** it SHALL measure Java sequential validation time
- **AND** it SHALL measure Java parallel validation time
- **AND** it SHALL report speedup ratios

### Requirement: Documentation
The system SHALL provide documentation for the Java validation framework.

#### Scenario: Framework documentation
- **WHEN** a developer needs to understand the validation framework
- **THEN** `docs/validation/README.md` SHALL provide an overview
- **AND** `docs/validation/java-validation-framework.md` SHALL reference Zeta documentation
- **AND** each implemented constraint SHALL be documented with its purpose and error conditions

#### Scenario: Zeta reference (no copying)
- **WHEN** documentation references the Zeta framework
- **THEN** it SHALL link to Zeta documentation
- **AND** it SHALL NOT duplicate Zeta framework documentation content
