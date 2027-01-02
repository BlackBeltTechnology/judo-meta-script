# AGENTS.md — `adapter-script-asm/src/main/java/hu/blackbelt/judo/meta/script/adapters/asm`

ASM (EMF `EClass`/`EOperation`) adapters for the script model. They let the JCL builder read ASM types, operations and parameters.

| File | Purpose |
| --- | --- |
| `AsmScriptExpressionModelAdapter.java` | `AsmScriptExpressionModelAdapter`: `get(TypeName)` calls `get(name, true)`, which maps an entity type to its `_default_transferobjecttypes` twin. `isDerivedAttribute` is true only for attributes of entity types. A commented-out `getAllClasses` override is kept in the file. |
| `AsmScriptModelAdapter.java` | `AsmScriptModelAdapter` implements `ScriptModelAdapter` over ASM. Queries are found through `isParameterizedFeature` (annotation `parameterized` with `value` `true`). Two `getOperationParameterType` overloads exist: the `EOperation` one has no `@Override` and returns the first parameter's type. `getOperationReturnType` casts `getEType()` to `EClass`. |
