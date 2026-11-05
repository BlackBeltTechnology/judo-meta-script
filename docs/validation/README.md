# Script Model Validation

This document provides an overview of the Script model validation framework.

## Overview

The Script model supports **dual validation** using both:

1. **EVL (Epsilon Validation Language)** - Traditional declarative validation using `.evl` files
2. **Java-based validation** - Native Java implementation using the Zeta validation framework

Both implementations produce identical results and are tested together using parameterized tests.

## Validation Rules

The Script model defines validation rules for `OperationBinding` elements:

| Constraint | Description | Severity |
|------------|-------------|----------|
| `ScriptReturnStatementCardinalityIsValid` | Single-valued operations must have single-valued return statements | ERROR |
| `ScriptReturnStatementCardinalityIsValidCollection` | Collection operations must have collection return statements | ERROR |
| `ScriptReturnTypeIsValid` | Return statement types must match operation return types | ERROR |

## Directory Structure

```
model/src/main/
├── epsilon/validations/
│   ├── script.evl           # Main EVL entry point
│   └── script/
│       └── binding.evl      # OperationBinding validations
└── java/hu/blackbelt/judo/meta/script/validation/
    ├── ScriptValidator.java              # Java validator entry point
    ├── ScriptValidationConstants.java    # Constraint names & messages
    ├── ScriptValidationContextHolder.java # Thread-local adapter context
    └── rules/
        └── OperationBindingValidations.java  # Java validation rules
```

## Usage

### EVL Validation

EVL validation is executed through the Epsilon runtime:

```java
executionContext.executeProgram(
    evlExecutionContextBuilder()
        .source(new File("validations/script.evl").toURI())
        .expectedErrors(expectedErrors)
        .expectedWarnings(expectedWarnings)
        .build()
);
```

### Java Validation

Java validation requires adapters for accessing operation metadata:

```java
ScriptValidator.validateScript(
    log,
    scriptModelResourceSupport,
    scriptAdapter,     // ScriptModelAdapter implementation
    exprAdapter,       // ModelAdapter implementation
    scriptUtils,       // ScriptUtils instance
    expectedErrors,
    expectedWarnings,
    false              // parallel execution
);
```

## Testing

Validation tests use JUnit 5 parameterized tests to run against both validators:

```java
@ParameterizedTest(name = "{0}")
@EnumSource(ValidatorType.class)
void testSomeValidation(ValidatorType validatorType) throws Exception {
    // Set up model
    runValidation(validatorType, expectedErrors, expectedWarnings);
}
```

## Performance

The Java validator typically provides significant performance improvements over EVL:

- **Sequential Java**: 5-20x faster than EVL
- **Parallel Java**: Additional speedup on multi-core systems

Run `ScriptValidationPerformanceTest` to benchmark your environment.

## Related Documentation

- [Java Validation Framework](java-validation-framework.md) - Detailed framework documentation
- [Zeta Validation Documentation](https://github.com/BlackBeltTechnology/judo-zeta) - Upstream framework docs
