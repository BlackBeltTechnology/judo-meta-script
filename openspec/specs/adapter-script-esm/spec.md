# adapter-script-esm Specification

## Purpose
Implements the `ScriptModelAdapter` interface for the ESM (Entity Specification Model) metamodel, enabling script operations to resolve types, operations, and structural features against ESM models.

## Architecture
- `EsmScriptModelAdapter` implements `ScriptModelAdapter<NamespaceElement, Primitive, EnumerationType, Class, PrimitiveTypedElement, ReferenceTypedElement, TransferObjectType, PrimitiveTypedElement, ReferenceTypedElement, Sequence, Measure, Unit, Operation, Parameter>`
- `EsmScriptExpressionModelAdapter` provides the underlying expression model adapter for ESM
- Uses `EsmUtils.getAllOperations()` to resolve operations across the ESM inheritance hierarchy
- Checks `OperationType.INSTANCE` and `EntityType` container to determine boundedness

## Requirements

### Requirement: Bind ScriptModelAdapter to ESM types
EsmScriptModelAdapter SHALL implement ScriptModelAdapter with ESM type bindings: NE=NamespaceElement, P=Primitive, E=EnumerationType, C=Class, PTE=PrimitiveTypedElement, RTE=ReferenceTypedElement, TO=TransferObjectType, etc.

#### Scenario: Adapter instantiation with ESM expression adapter
- **GIVEN** an EsmScriptExpressionModelAdapter
- **WHEN** an EsmScriptModelAdapter is constructed
- **THEN** `getExpressionModelAdapter()` returns the ESM expression adapter

### Requirement: Resolve operations across ESM inheritance
`getOperation(NamespaceElement, String)` SHALL use `EsmUtils.getAllOperations()` to search the class and all its supertypes for a matching operation name.

#### Scenario: Inherited operation
- **GIVEN** a Class that inherits operation "save" from a parent Class
- **WHEN** `getOperation(childClass, "save")` is called
- **THEN** it returns the inherited operation

### Requirement: Determine ESM operation boundedness
`isBound(Operation)` SHALL return true if the operation's type is `OperationType.INSTANCE` and it is contained within an `EntityType`.

#### Scenario: Static operation
- **GIVEN** an Operation with type != INSTANCE
- **WHEN** `isBound(operation)` is called
- **THEN** it returns false

### Requirement: Resolve type from TypeName
`getType(TypeName, boolean)` SHALL resolve a TypeName to its corresponding NamespaceElement, optionally resolving default transfer objects.

#### Scenario: Type resolution
- **GIVEN** a TypeName pointing to an ESM Class
- **WHEN** `getType(typeName, false)` is called
- **THEN** it returns `Optional.of(theClass)`
