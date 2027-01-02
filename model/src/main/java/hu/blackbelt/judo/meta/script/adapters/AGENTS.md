# AGENTS.md — `model/src/main/java/hu/blackbelt/judo/meta/script/adapters`

Adapter interface between the Script model and the expression model. Its 14 type parameters mirror the expression and script metamodel classes.

| File | Purpose |
| --- | --- |
| `ScriptModelAdapter.java` | Interface over the Script model with 14 type parameters. `getExpressionModelAdapter` returns the expression adapter. Operations: `getOperation(NE, String)`, `getOperationReturnType`, `getOperationParameters`, parameter type and name getters. Bounds and flags: `getParameterLowerBound`, `getLowerBound`, `getUpperBound`, `isImmutableParameter`, `isContainment`. |
