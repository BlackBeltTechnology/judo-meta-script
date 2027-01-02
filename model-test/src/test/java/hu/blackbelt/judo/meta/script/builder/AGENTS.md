# AGENTS.md — `model-test/src/test/java/hu/blackbelt/judo/meta/script/builder`

JCL builder tests. They build Script models from JCL text and check them with Epsilon validation.

| File | Purpose |
| --- | --- |
| `AsmJclBuilderTest.java` | JCL builder tests: 82 `@Test` methods and 5 parameterized tests; 34 methods are `...WithShortenedNames` variants. `defaultInitialization` loads `asm.model` and `measure.model`; `createScript` builds each script and `runEpsilon` validates it. Covers declarations, assignments, loops, operations, create, containment and collection operations. |
