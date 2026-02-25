# adapter-script-asm Specification

## Purpose
Implements the `ScriptModelAdapter` interface for the ASM (Assembly) metamodel, binding all 13 generic type parameters to Ecore types so that script operations can work against ASM models.

## Architecture
- `AsmScriptModelAdapter` implements `ScriptModelAdapter<EClassifier, EDataType, EEnum, EClass, EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit, EOperation, EParameter>`
- `AsmScriptExpressionModelAdapter` provides the underlying expression model adapter for ASM
- Uses Ecore reflection (EClass, EAttribute, EReference, EOperation, EParameter) to resolve types, operations, and structural features
- Reads annotations (e.g., `instanceRepresentation`, `parameterized`) from EStructuralFeatures for metadata

## Requirements

### Requirement: Bind ScriptModelAdapter to Ecore types
AsmScriptModelAdapter SHALL implement ScriptModelAdapter with Ecore-based type bindings: NE=EClassifier, P=EDataType, E=EEnum, C=EClass, PTE=EAttribute, RTE=EReference, TO=EClass, TA=EAttribute, TR=EReference, S=EClassifier, M=Measure, U=Unit, OP=EOperation, OPP=EParameter.

#### Scenario: Adapter instantiation
- **GIVEN** an AsmScriptExpressionModelAdapter
- **WHEN** an AsmScriptModelAdapter is constructed
- **THEN** `getExpressionModelAdapter()` returns the provided expression adapter

### Requirement: Resolve operations from EClass
`getOperation(EClassifier, String)` SHALL search the EClass's EOperations (including inherited) for an operation matching the given name.

#### Scenario: Operation found
- **GIVEN** an EClass with an EOperation named "calculate"
- **WHEN** `getOperation(eClass, "calculate")` is called
- **THEN** it returns `Optional.of(calculateOperation)`

#### Scenario: Operation not found
- **GIVEN** an EClass with no matching operation
- **WHEN** `getOperation(eClass, "nonExistent")` is called
- **THEN** it returns `Optional.empty()`

### Requirement: Determine operation boundedness
`isBound(EOperation)` SHALL return true if the operation is an instance method (has an `instanceRepresentation` annotation), false if it is static/unbound.

#### Scenario: Bound operation
- **GIVEN** an EOperation with an `instanceRepresentation` annotation
- **WHEN** `isBound(operation)` is called
- **THEN** it returns true

### Requirement: Detect containment references
`isContainment(EReference)` SHALL return true if the EReference has `containment=true`.

#### Scenario: Containment reference
- **GIVEN** an EReference with containment=true
- **WHEN** `isContainment(ref)` is called
- **THEN** it returns true

### Requirement: Detect parameterized features
`isParameterizedFeature(EStructuralFeature)` SHALL check for a `parameterized` annotation on the feature.

#### Scenario: Parameterized attribute
- **GIVEN** an EAttribute with a `parameterized` annotation
- **WHEN** `isParameterizedFeature(attr)` is called
- **THEN** it returns true
