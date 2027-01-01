# AGENTS.md — `model-test/src/test/java/hu/blackbelt/judo/meta/script/runtime`

Runtime tests of the Script model against ASM and measure models, run through Epsilon. Contains one binding suite, one execution-context check and one validation smoke test.

| File | Purpose |
| --- | --- |
| `AsmBindingValidationTest.java` | Binding validation through Epsilon: `runEpsilon(expectedErrors, expectedWarnings)` registers the `NORTHWIND` and `NORTHWIND_MEASURES` model contexts with `validateModel(false)`. Six `@Test` methods; one test is disabled with `JNG-1302` (line 265). |
| `ScriptExecutionContextTest.java` | One test, `testScriptReflectiveCreated`, creates a `ScriptModelResourceSupport` and ends at the comment `Build model here`. It asserts nothing, so it passes without checking the created model. |
| `ScriptValidationTest.java` | Single test `test`, which calls `runEpsilon` with no expected errors and null warnings. Holds `executionContext` and `scriptUtils` fields. |
