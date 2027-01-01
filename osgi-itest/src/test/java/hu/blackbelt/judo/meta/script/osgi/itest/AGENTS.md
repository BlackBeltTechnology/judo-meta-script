# AGENTS.md — `osgi-itest/src/test/java/hu/blackbelt/judo/meta/script/osgi/itest`

Pax Exam OSGi integration tests for the script model bundle, run in Karaf.

| File | Purpose |
| --- | --- |
| `KarafFeatureProvider.java` | Pax Exam helper for Karaf. Same helper set as the JCL and UI copies, but `KARAF_VERSION` is `4.5.1`, not 4.3.3. |
| `ScriptModelLoadITest.java` | Pax Exam test. `config()` installs `script.osgi`, `expression.osgi` and the zeta bundles. `getScriptModelBundle()` sets `Script-Models` to `file=model/northwind-script.model;name=northwind-script`. `testModelValidation` validates that model. |
