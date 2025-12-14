# Design: Zeta Validation Framework Integration

## Context

The Script model currently has 3 EVL constraints in `model/src/main/epsilon/validations/script/binding.evl`:

1. **ScriptReturnStatementCardinalityIsValid** - Validates that single-valued operations have single-valued return statements
2. **ScriptReturnStatementCardinalityIsValidCollection** - Validates that collection operations have collection return statements
3. **ScriptReturnTypeIsValid** - Validates that return types match operation return types

The ESM module has successfully implemented a dual validation approach using the Zeta framework from `judo-zeta`. This design follows the same pattern.

## Goals
- Implement Java-based validation that produces identical results to EVL
- Enable dual testing where the same test cases validate both implementations
- Improve debugging and IDE support for validation rules
- Provide performance benchmarks comparing EVL vs Java validation
- Document the validation framework for maintainers

## Non-Goals
- Replace EVL validation (both will run in parallel)
- Change the semantics of existing validation rules
- Copy Zeta framework code into this project (use as dependency)

## Decisions

### 1. Package Structure
**Decision:** Place validation code in `model/src/main/java/hu/blackbelt/judo/meta/script/validation/`

**Rationale:** Follows ESM module structure. The model project is appropriate because validation rules are closely tied to the metamodel.

**Structure:**
```
model/src/main/java/hu/blackbelt/judo/meta/script/validation/
├── ScriptValidator.java           # Main entry point
├── ScriptValidationConstants.java # Constraint names, messages
└── rules/
    └── OperationBindingValidations.java  # @ValidationContext rules
```

### 2. Test Structure
**Decision:** Create `AbstractScriptValidationTest` base class with `ValidatorType` enum

**Rationale:** Matches ESM pattern. Parameterized tests ensure both validators are tested identically.

**Structure:**
```
model-test/src/test/java/hu/blackbelt/judo/meta/script/
├── AbstractScriptValidationTest.java  # Base class with runValidation()
├── ValidatorType.java                 # Enum: EVL, JAVA
├── ScriptValidationBindingTest.java   # Parameterized binding tests
└── ScriptValidationPerformanceTest.java # Benchmark tests
```

### 3. Zeta Dependency Management
**Decision:** Add `judo-zeta-version` property to root `pom.xml`, reference in module POMs

**Rationale:** Centralized version management follows existing patterns for other judo-meta dependencies.

```xml
<properties>
    <judo-zeta-version>1.0.0-SNAPSHOT</judo-zeta-version>
</properties>
```

### 4. Constants Pattern
**Decision:** Use a dedicated constants class for all validation identifiers

**Rationale:** Prevents typos, enables refactoring, matches best practices.

```java
public final class ScriptValidationConstants {
    // Constraint names
    public static final String SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID =
        "ScriptReturnStatementCardinalityIsValid";

    // Messages
    public static final String MSG_RETURN_CARDINALITY_MISMATCH =
        "One or more return statement don't match the output cardinality of operation '%s'";

    // Guard methods
    public static final String GUARD_OPERATION_UPPER_BOUND_IS_ONE =
        "operationUpperBoundIsOne";
}
```

### 5. Performance Test Model Generation
**Decision:** Generate test model programmatically based on rackinspect characteristics

**Rationale:**
- Rackinspect script model has 731 lines, representing a real-world example
- Generate similar characteristics: multiple OperationBindings with various scripts
- Target 10,000+ elements for stress testing
- Do not import rackinspect directly; create synthetic models

**Model Characteristics (from rackinspect-script.model):**
- OperationBinding elements with typeName, operationName, and script
- Script content with return statements and references
- Various cardinality combinations

## Risks / Trade-offs

### Risk: EVL and Java validation divergence
**Mitigation:** Parameterized tests ensure identical behavior. Both validators must pass the same test cases.

### Risk: Zeta framework changes
**Mitigation:** Pin to specific version via `judo-zeta-version` property. Follow semantic versioning.

### Trade-off: Dual validation overhead
**Accepted:** Running both validators in tests takes more time, but ensures correctness. Production can choose one validator.

## Migration Plan

1. Add Zeta dependency (no breaking changes)
2. Implement Java validator alongside existing EVL
3. Update test infrastructure for dual validation
4. Convert existing tests to parameterized format
5. Add performance benchmarks
6. Update documentation

**Rollback:** Remove Zeta dependency and new code; tests continue using EVL.

## Open Questions

1. **Q: Should parallel execution be enabled by default for Java validation?**
   A: Follow ESM pattern - sequential for tests (deterministic), parallel option available.

2. **Q: What Zeta version should be used?**
   A: Use SNAPSHOT initially for development, pin to release version before merge.
