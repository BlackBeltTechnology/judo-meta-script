# builder-jcl Specification

## Purpose
Parses JUDO Control Language (JCL) source and builds Script metamodel instances. Provides hierarchical scoping, variable resolution, transformer registration for JCL-specific language constructs, and structured error accumulation.

## Architecture
Core classes:
- `JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP>` — main builder, extends JQL expression building, registers JCL-specific transformers
- `JclScriptBuildingContext<OP>` — manages build state: error list, current operation, context graph nodes. Inner class `JclContextGraphNode` provides hierarchical scoping with parent references.
- `PartialScript<OP>` — wraps a partially-built Script with its building context
- `JclExtractor` interface — defines `extractScripts()` returning a ResourceSet, with `JQL_DIALECT = "JCL"`
- `JclScriptBuildException` — wraps error list with partial script

Transformer overrides in `jqloverride/` package:
- `JclNavigationFeatureTransformer` — extends JQL navigation with operation/query call handling
- `JclNavigationTransformer` — JCL-specific navigation expressions
- `JclUnaryOperationTransformer` — JCL unary operation handling
- `JclSpawnOperationTransformer` — spawn/new object creation
- `JclObjectSelectorFunctionTransformer` — HEAD, TAIL, HEADS, TAILS selectors

Registered functions: head, tail, heads, tails, getvariable, isassignable, principal, iscurrentactor.
Blocked functions: TYPEOF, KINDOF, ASTYPE, ASCOLLECTION, CONTAINER.

## Requirements

### Requirement: Parse JCL and build Script
`JclScriptBuilder.createScript(String operationBody, TypeName owner, String operationName)` SHALL parse the JCL string and return a Script model instance with correctly typed inputs, outputs, and statement blocks.

#### Scenario: Simple assignment script
- **GIVEN** a JCL operation body `self.name := "test"`
- **WHEN** `createScript` is called with the body, owner type, and operation name
- **THEN** a Script is returned containing a block with an AssignStatement

### Requirement: Hierarchical variable scoping
JclScriptBuildingContext SHALL maintain a stack of JclContextGraphNode instances where each node has a parent reference, enabling variables declared in outer scopes to be visible in inner scopes.

#### Scenario: Variable visible in inner scope
- **GIVEN** a variable "x" declared in the outer block
- **WHEN** a for-loop creates an inner scope and references "x"
- **THEN** `resolveVariable("x")` in the inner context finds the outer declaration

#### Scenario: Inner variable shadows outer
- **GIVEN** a variable "x" in outer scope and "x" in inner scope
- **WHEN** `resolveVariable("x")` is called in the inner context
- **THEN** the inner "x" is returned

### Requirement: Error accumulation
JclScriptBuildingContext SHALL accumulate `JclScriptBuildingError` instances (description + source EObject) without aborting the build, allowing partial scripts to be constructed.

#### Scenario: Multiple errors accumulated
- **GIVEN** a JCL body with two type errors
- **WHEN** the builder processes the body
- **THEN** `context.getErrors()` returns a list with two JclScriptBuildingError entries

### Requirement: JCL-specific transformer registration
JclScriptBuilder SHALL override NavigationExpression, UnaryOperation, and SpawnOperation transformers with JCL-specific implementations and register functions for head, tail, heads, tails, getvariable, isassignable, principal, and iscurrentactor.

#### Scenario: HEAD selector function
- **GIVEN** a JCL expression using `head(collection)`
- **WHEN** the builder processes the expression
- **THEN** `JclObjectSelectorFunctionTransformer` handles it and produces the correct expression tree

### Requirement: Blocked functions
JclScriptBuilder SHALL block TYPEOF, KINDOF, ASTYPE, ASCOLLECTION, and CONTAINER functions as unsupported in JCL context.

#### Scenario: TYPEOF usage
- **GIVEN** a JCL expression using `TYPEOF(x)`
- **WHEN** the builder processes the expression
- **THEN** a build error is recorded indicating the function is unsupported

### Requirement: Partial script support
`createPartialScript(EObject, TypeName, String)` SHALL build a Script from a partial JCL AST, returning a `PartialScript` with both the script and its building context for further composition.

#### Scenario: Partial build
- **GIVEN** an EObject representing a partial JCL subtree
- **WHEN** `createPartialScript` is called
- **THEN** a PartialScript is returned with the script and the scoped context
