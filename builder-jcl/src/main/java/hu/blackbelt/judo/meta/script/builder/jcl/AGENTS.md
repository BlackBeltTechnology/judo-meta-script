# AGENTS.md — `builder-jcl/src/main/java/hu/blackbelt/judo/meta/script/builder/jcl`

Core JCL (Judo Control Language) to script builder, independent of ASM or ESM. Adapters supply the model access, and the builder produces `Script` objects.

| File | Purpose |
| --- | --- |
| `JclExtractor.java` | Interface with `extractScripts()` returning the script `ResourceSet`, and constant `JQL_DIALECT` = `JCL`. The ASM extractor in the builder-jcl-asm module implements it. |
| `JclScriptBuildException.java` | Runtime exception from `JclScriptBuilder`. Built with a message and a JCL object, or with a partial `Script` and `JclScriptBuildingError` list. `getErrors()` is empty when the message-only constructor is used. |
| `JclScriptBuilder.java` | Builds a `Script` with `createScript` and a partial one with `createPartialScript`. Registers function transformers for `head`, `tail`, `heads`, `tails` and `iscurrentactor`. `TYPEOF`, `KINDOF`, `ASTYPE`, `ASCOLLECTION` and `CONTAINER` throw `UnsupportedOperationException`. Two TODOs skip type checks in `addCreateParameter`. Public `INVALID_UNSET_CALL`. |
| `JclScriptBuildingContext.java` | Scope stack and error list for one build. `pushContext(EObject)` keys a scope by creator, and `findContextForCreator` walks `eContainer`. `pushVariable` throws `IllegalStateException` for a name that already resolves. `setInputParameterType` and `getInputParameterType` throw `UnsupportedOperationException`. |
| `JclScriptBuildingError.java` | Immutable error record with `description` and the `jclObject` it refers to. `toString` joins both. |
| `PartialScript.java` | Pairs a `Script` with its `JclScriptBuildingContext`. The constructor takes the scope of the last built part. If no scope is registered, that is the current context node. `getScopedContext()` returns the whole context only when there is no last built part. |
