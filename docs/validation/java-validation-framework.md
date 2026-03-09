# Java Validation Framework

This document describes the Java-based validation framework for the Script model, built on the Zeta validation framework.

## Framework Overview

The Script model uses the **Judo Zeta Validation Framework** for native Java validation. This provides:

- Compile-time type safety
- IDE support for debugging and refactoring
- Better performance than EVL
- Identical validation results to EVL

For detailed framework documentation, see:
- [Zeta Validation Getting Started](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/getting-started.md)
- [Zeta Validation User Guide](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/user-guide/)
- [Zeta Annotation Reference](https://github.com/BlackBeltTechnology/judo-zeta/blob/develop/docs/validation/reference/annotations.md)

## Architecture

### Components

```
┌─────────────────────────────────────────────────────────────┐
│                     ScriptValidator                          │
│  Entry point for Java validation                             │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌──────────────────┐  ┌─────────────────────────────────┐ │
│  │ ValidationRegistry│  │ ScriptValidationContextHolder   │ │
│  │ (from Zeta)       │  │ (adapter access)                │ │
│  └──────────────────┘  └─────────────────────────────────┘ │
│                                                              │
│  ┌─────────────────────────────────────────────────────────┐│
│  │              OperationBindingValidations                 ││
│  │  @ValidationContext(OperationBinding.class)              ││
│  │  - ScriptReturnStatementCardinalityIsValid              ││
│  │  - ScriptReturnStatementCardinalityIsValidCollection    ││
│  │  - ScriptReturnTypeIsValid                              ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
```

### Adapter Dependencies

Script validation requires access to external adapters for operation and type metadata:

| Adapter | Purpose |
|---------|---------|
| `ScriptModelAdapter` | Access operation cardinality and return types |
| `ModelAdapter` | Access expression types and supertypes |
| `ScriptUtils` | Helper methods for script analysis |

These are injected via `ScriptValidationContextHolder` using thread-local storage.

## Implemented Constraints

### ScriptReturnStatementCardinalityIsValid

**File**: `OperationBindingValidations.java`

**Purpose**: Validates that single-valued operations (upperBound == 1) have return statements with single-valued references.

**Guard**: `operationUpperBoundIsOne` - Only applies when operation returns a single value.

**Logic**:
```java
List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());
boolean allSingleValued = refs.stream()
    .allMatch(ref -> !scriptUtils.scriptReferenceIsMany(ref));
```

### ScriptReturnStatementCardinalityIsValidCollection

**File**: `OperationBindingValidations.java`

**Purpose**: Validates that collection operations (upperBound != 1) have return statements with collection references.

**Guard**: `operationUpperBoundIsNotOne` - Only applies when operation returns a collection.

**Logic**:
```java
List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());
boolean allCollection = refs.stream()
    .allMatch(ref -> scriptUtils.scriptReferenceIsMany(ref));
```

### ScriptReturnTypeIsValid

**File**: `OperationBindingValidations.java`

**Purpose**: Validates that return statement object types are assignable to the operation return type.

**Guard**: `hasReturnReferences` - Only applies when script has return statements.

**Logic**:
```java
for (ScriptExpressionReference ref : refs) {
    Object refType = ref.getObjectType(exprAdapter);
    Collection<?> superTypes = exprAdapter.getSuperTypes(refType);
    boolean typeMatches = refType.equals(operationReturnType) ||
        superTypes.contains(operationReturnType);
}
```

## Constants

All constraint names, messages, and guard method names are defined in `ScriptValidationConstants`:

```java
public final class ScriptValidationConstants {
    // Constraint names
    public static final String SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID =
        "ScriptReturnStatementCardinalityIsValid";
    public static final String SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID_COLLECTION =
        "ScriptReturnStatementCardinalityIsValidCollection";
    public static final String SCRIPT_RETURN_TYPE_IS_VALID =
        "ScriptReturnTypeIsValid";

    // Messages
    public static final String MSG_RETURN_CARDINALITY_MISMATCH =
        "One or more return statement don't match the output cardinality of operation '%s'";
    public static final String MSG_RETURN_TYPE_MISMATCH =
        "One or more return statement don't match the output type of operation '%s'";

    // Guard methods
    public static final String GUARD_OPERATION_UPPER_BOUND_IS_ONE = "operationUpperBoundIsOne";
    public static final String GUARD_OPERATION_UPPER_BOUND_IS_NOT_ONE = "operationUpperBoundIsNotOne";
    public static final String GUARD_HAS_RETURN_REFERENCES = "hasReturnReferences";
}
```

## Adding New Validation Rules

To add a new validation rule:

1. **Define constants** in `ScriptValidationConstants.java`:
   ```java
   public static final String NEW_CONSTRAINT = "NewConstraintName";
   public static final String MSG_NEW_CONSTRAINT = "Error message for '%s'";
   ```

2. **Add guard method** if needed in the validations class:
   ```java
   public boolean guardMethod(EObject element, ValidationContext ctx) {
       return /* condition */;
   }
   ```

3. **Add constraint method** with annotations:
   ```java
   @Constraint(
       name = ScriptValidationConstants.NEW_CONSTRAINT,
       message = "Description"
   )
   @Guard(method = "guardMethod")  // Optional
   public ValidationRule newConstraint() {
       return (element, ctx) -> {
           // Validation logic
           return condition
               ? ValidationResult.pass()
               : ValidationResult.fail(
                     ScriptValidationConstants.NEW_CONSTRAINT,
                     String.format(ScriptValidationConstants.MSG_NEW_CONSTRAINT, ...),
                     Severity.ERROR,
                     element
                 );
       };
   }
   ```

4. **Add EVL equivalent** in the corresponding `.evl` file to maintain parity.

5. **Add test case** using `@ParameterizedTest` with `@EnumSource(ValidatorType.class)`.

## Testing

### Dual Validation Testing

Tests extend `AbstractScriptValidationTest` and use parameterized tests:

```java
@ParameterizedTest(name = "{0}")
@EnumSource(ValidatorType.class)
void testMyValidation(ValidatorType validatorType) throws Exception {
    // Set up model
    Script script = createScript("Tester", "operation", scriptBody);
    scriptModelResourceSupport.addContent(script);

    // Run validation with both EVL and Java
    runValidation(validatorType,
        ImmutableList.of("ExpectedConstraint|Expected message"),
        Collections.emptyList());
}
```

### Performance Testing

Use `ScriptValidationPerformanceTest` to benchmark:

```bash
mvn test -Dtest=ScriptValidationPerformanceTest
```

## Troubleshooting

### Common Issues

1. **Guard method not found**: Ensure guard method name in `@Guard` matches exactly with constants.

2. **Adapter not available**: Ensure `ScriptValidationContextHolder.initialize()` is called before validation.

3. **Type resolution failures**: Check that adapters are properly initialized with the correct resource sets.

### Debugging

Enable debug logging to see validation progress:

```xml
<logger name="hu.blackbelt.judo.meta.script.validation" level="DEBUG"/>
```
