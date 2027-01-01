# AGENTS.md — `model/src/workflow`

MWE2 workflow that regenerates the Script model sources from its GenModel.

| File | Purpose |
| --- | --- |
| `generateModel.mwe2` | Workflow `ScriptModelBuilder`. Cleans `src-gen`, runs `EcoreGenerator` on `script.genmodel`, then the helper, builder and runtime-model generators. Paths are relative to `rootPath`, with `modelDir` set to `model`. |
