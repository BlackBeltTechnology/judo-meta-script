# AGENTS.md — `osgi/src/main/java/hu/blackbelt/judo/meta/script/osgi`

OSGi extender for script models. Loads models from bundles that declare a `Script-Models` header.

| File | Purpose |
| --- | --- |
| `ScriptModelBundleTracker.java` | Registers `ScriptModel` services from `Script-Models` header entries. Only `IOException` and `ScriptModel.ScriptValidationException` are caught. A missing `file` param is passed to `getEntry` unchecked; a runtime exception from there is not caught. |
