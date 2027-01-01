# AGENTS.md — `model-test/src/test/java/hu/blackbelt/judo/meta/script`

Base class and shared types for the script validation tests. `ScriptBindingValidationTest` runs its scenarios through both the EVL and the Java validator, so the results can be compared.

| File | Purpose |
| --- | --- |
| `AbstractScriptValidationTest.java` | Abstract base of the script validation tests. `setup` loads `src/test/model/asm.model` and `measure.model` through `initResources`. `runValidation` dispatches to `runEvlValidation` or `runJavaValidation` by `ValidatorType`. `ScriptBinder` and `createScript` bind script bodies to operations. |
| `ScriptBindingValidationTest.java` | Parameterized binding validation tests with `@EnumSource(ValidatorType.class)`, so each test runs with EVL and with Java. One test is disabled with `JNG-1302`, whose reason says the script must be rewritten without JCL. |
| `ScriptValidationPerformanceTest.java` | Benchmark of EVL against Java validation on a generated model with `OPERATION_BINDING_COUNT` bindings. `benchmarkEvlVsJavaValidation` runs warmup and `BENCHMARK_ITERATIONS`. It only logs times; it contains no assertion. |
| `ValidatorType.java` | Enum that selects the validation engine: `EVL` runs the Epsilon `script.evl`, `JAVA` runs `ScriptValidator`. Used as the `@EnumSource` argument in the binding tests. |
