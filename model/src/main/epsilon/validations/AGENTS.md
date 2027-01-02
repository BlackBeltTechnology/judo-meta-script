# AGENTS.md — `model/src/main/epsilon/validations`

Epsilon EVL entry points for the Script model. The root files import the constraint files in the `script` subdirectory.

| File | Purpose |
| --- | --- |
| `script-plugin-validation.evl` | Plugin entry point for Script validation. Imports `script.evl`; its `pre` block creates `scriptUtils` as a native `ScriptUtils` on `SCRIPT.resource.resourceSet` with `false` as second argument. |
| `script.evl` | Root EVL file that imports `script/binding.evl` and nothing else. |
