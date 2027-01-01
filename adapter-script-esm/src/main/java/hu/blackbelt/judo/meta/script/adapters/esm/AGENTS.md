# AGENTS.md — `adapter-script-esm/src/main/java/hu/blackbelt/judo/meta/script/adapters/esm`

ESM (`TransferObjectType`, `Operation`, `Parameter`) adapters for the script model, used by the JCL builder.

| File | Purpose |
| --- | --- |
| `EsmScriptExpressionModelAdapter.java` | `EsmScriptExpressionModelAdapter`: overrides `isDerivedAttribute` and `isDerivedReference`, both always `false`. Constructor passes a model resource set (parameter named `asmResourceSet`) and a measure resource set to `EsmModelAdapter`. |
| `EsmScriptModelAdapter.java` | `EsmScriptModelAdapter` implements `ScriptModelAdapter` over ESM. For an undeclared operation, `getOperation` throws `RuntimeException` on recursive inheritance or if any inherited operation is ambiguous. `getType` ignores `resolveDefaultTo`. `getLowerBound` and `getUpperBound` dereference `getOutput()` without a null check. `isImmutableParameter` always returns `true`. |
