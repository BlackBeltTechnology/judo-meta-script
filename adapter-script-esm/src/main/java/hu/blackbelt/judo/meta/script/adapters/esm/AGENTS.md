# AGENTS.md — `adapter-script-esm/src/main/java/hu/blackbelt/judo/meta/script/adapters/esm`

ESM (`TransferObjectType`, `Operation`, `Parameter`) adapters for the script model, used by the JCL builder.

| File | Purpose |
| --- | --- |
| `EsmScriptExpressionModelAdapter.java` | `EsmScriptExpressionModelAdapter`: overrides `isDerivedAttribute` and `isDerivedReference`, both always `false`. Constructor takes the ASM and measure resource sets. |
| `EsmScriptModelAdapter.java` | `EsmScriptModelAdapter` implements `ScriptModelAdapter` over ESM. `getOperation` throws `RuntimeException` on recursive inheritance or multiple declarations of one operation. `getType` ignores `resolveDefaultTo`. `getLowerBound` and `getUpperBound` dereference `getOutput()` without a null check. `isImmutableParameter` always returns `true`. |
