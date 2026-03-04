# model Specification

## Purpose
Defines the Script metamodel in Ecore and provides the generated Java classes, hand-written runtime utilities, adapter interface, and Epsilon EVL validation rules for script model instances.

## Architecture
The module is structured around the `script.ecore` metamodel at `model/model/script.ecore`, which defines the `Script`, `ScriptBlock`, `ScriptStatement` hierarchy and all statement subtypes. EMF-generated code lives in `src-gen/` (package `hu.blackbelt.judo.meta.script`). Hand-written code in `src/main/java/` provides:
- `ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP>` — generic 13-type-parameter interface for platform-specific model operations
- `ScriptUtils` — utility methods for collecting return statements from scripts, blocks, and statements
- `ScriptEpsilonValidator` — orchestrates Epsilon EVL validation on script models

Validation rules in `src/main/epsilon/validations/script/binding.evl` check return statement cardinality and type compatibility.

## Requirements

### Requirement: Script containment structure
A Script SHALL contain zero or more ScriptBlocks, zero or more ScriptInputs, an optional output ScriptInput, and an optional thisInstance ScriptInput.

#### Scenario: Empty script
- **GIVEN** a new Script instance
- **WHEN** no blocks or inputs are added
- **THEN** the script has empty blocks, inputs, null output, and null thisInstance

#### Scenario: Script with blocks and inputs
- **GIVEN** a Script instance
- **WHEN** blocks, inputs, output, and thisInstance are set
- **THEN** all containment references are populated and accessible

### Requirement: ScriptBlock nests statements
A ScriptBlock SHALL be a ScriptStatement that contains an ordered list of child ScriptStatements and has an optional name.

#### Scenario: Named block with statements
- **GIVEN** a ScriptBlock with name "main"
- **WHEN** AddStatement and AssignStatement children are added
- **THEN** the block's `statements` reference contains both in insertion order

### Requirement: Statement type coverage
The metamodel SHALL define the following concrete ScriptStatement subtypes: AddStatement, AssignStatement, RemoveStatement, CallStatement, ScriptForStatement, ScriptWhileStatement, ScriptIfStatement, ScriptReturnStatement, ScriptDeleteStatement, ScriptUnsetStatement, ScriptDeclaration.

#### Scenario: All statement types are instantiable
- **WHEN** each concrete statement type is instantiated via the ScriptFactory
- **THEN** all are valid EObjects assignable to ScriptStatement

### Requirement: ReferenceActor provides a reference
AddStatement, AssignStatement, RemoveStatement, ScriptForStatement, ScriptDeleteStatement, and ScriptUnsetStatement SHALL implement the abstract ReferenceActor interface, requiring a `reference` to a ScriptExpressionReference.

#### Scenario: AddStatement has a reference
- **GIVEN** an AddStatement
- **WHEN** its reference is set to a ScriptExpressionReference
- **THEN** `getReferenceActorReference()` returns the set reference

### Requirement: ScriptModelAdapter generic interface
ScriptModelAdapter SHALL define methods for resolving types, operations, operation parameters, containment, boundedness, and transfer object attributes/relations in a platform-independent way using 13 generic type parameters.

#### Scenario: Adapter resolves operation by name
- **GIVEN** a ScriptModelAdapter bound to a specific metamodel
- **WHEN** `getOperation(clazz, "operationName")` is called
- **THEN** it returns an Optional containing the operation if found, or empty

### Requirement: ScriptUtils collects return statements
`ScriptUtils.collectReturnStatementInScript(Script)` SHALL traverse all blocks and nested statements to collect every ScriptReturnStatement.

#### Scenario: Nested return statements
- **GIVEN** a Script with a block containing an IfStatement, each branch containing a ReturnStatement
- **WHEN** `collectReturnStatementInScript` is called
- **THEN** both ReturnStatements are returned

### Requirement: Epsilon validation of return cardinality
The EVL constraint `ScriptReturnStatementCardinalityIsValid` SHALL check that when an operation's output cardinality is 1, no return statement reference is "many" (collection-valued).

#### Scenario: Single-valued return with collection reference
- **GIVEN** a script bound to an operation with output cardinality 1
- **WHEN** a return statement references a collection-valued expression
- **THEN** the EVL validation reports an error: "return statements don't match output cardinality"

### Requirement: Epsilon validation of return type
The EVL constraint `ScriptReturnTypeIsValid` SHALL check that return expression types match (or are subtypes of) the operation's declared return type.

#### Scenario: Return type mismatch
- **GIVEN** a script bound to an operation returning type A
- **WHEN** a return statement returns an expression of unrelated type B
- **THEN** the EVL validation reports an error
