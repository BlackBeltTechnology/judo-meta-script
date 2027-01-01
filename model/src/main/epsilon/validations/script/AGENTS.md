# AGENTS.md — `model/src/main/epsilon/validations/script`

EVL constraints on `SCRIPT!OperationBinding`. They compare the return statements of a script with the cardinality and type of its operation.

| File | Purpose |
| --- | --- |
| `binding.evl` | Three `constraint` blocks. `ScriptReturnStatementCardinalityIsValid` (guard: upper bound is 1) and `ScriptReturnStatementCardinalityIsValidCollection` (guard: upper bound is not 1) check `scriptUtils.scriptReferenceIsMany`. `ScriptReturnTypeIsValid` checks return types with `exprAdapter.getSuperTypes`. Messages name the operation. |
