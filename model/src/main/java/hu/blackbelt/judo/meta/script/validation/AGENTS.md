# AGENTS.md — `model/src/main/java/hu/blackbelt/judo/meta/script/validation`

Java validation of the Script model, the counterpart of the EVL rules in `model/src/main/epsilon/validations`.

| File | Purpose |
| --- | --- |
| `ScriptModelProvider.java` | `ModelProvider` for the Script metamodel. `getAllContents(ResourceSet, Class)` walks all resources with `EcoreUtil.getAllContents` and keeps objects of the given type. |
| `ScriptValidationConstants.java` | Constraint names, messages and guard names for script validation. Holds three `SCRIPT_RETURN_*` constraint names, `MSG_RETURN_CARDINALITY_MISMATCH`, `MSG_RETURN_TYPE_MISMATCH` and the `GUARD_*` names that `OperationBindingValidations` uses in `@Guard`. |
| `ScriptValidationContextHolder.java` | Thread-local holder of the script and expression adapters and `ScriptUtils` for one run. `initialize` sets it for the current thread, `current` returns it, and `close` removes it, so the holder must be closed after each run. |
| `ScriptValidator.java` | Java entry point for Script validation. `validateScript` overloads run `ValidationExecutor`, optionally in parallel, over `OperationBindingValidations`. Without expectations it fails on ERROR results; the nested `ScriptValidationException` carries errors and warnings. |
