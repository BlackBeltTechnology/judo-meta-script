# AGENTS.md — `model/src/main/java/hu/blackbelt/judo/meta/script/runtime`

Runtime support for Script validation: Epsilon execution and queries over return statements.

| File | Purpose |
| --- | --- |
| `ScriptEpsilonValidator.java` | Runs the Epsilon script validation: `validateScript(log, scriptModel, scriptRoot)` and an overload with expected errors and warnings. `calculateScriptValidationScriptURI` finds the `validations/` root for plain, `jar:` and `jar:bundle:` class locations. |
| `ScriptUtils.java` | Return-statement queries over Script models: `collectReturnStatementInScript`, `collectReturnStatementInBlock`, `collectReturnStatementInStatement`, `getReturnReferences` and `scriptReferenceIsMany`. The no-argument constructor leaves `resourceSet` null; the field is never read. |
