# AGENTS.md — `builder-jcl-asm/src/main/java/hu/blackbelt/judo/meta/script/builder/jcl/asm`

ASM-side JCL extraction. Turns the `script` extension bodies of ASM operations into `Script` and `OperationBinding` objects.

| File | Purpose |
| --- | --- |
| `AsmJclExtractor.java` | `AsmJclExtractor` implements `JclExtractor`. `extractScripts()` builds each `script` body with `JclScriptBuilder` and adds the `Script` and `OperationBinding` to resource 0 of the script set. `assignContainmentIds` gives deterministic XMI IDs. If `asmResourceSet` is null, `AsmUtils` gets a new set, but `modelAdapter` still gets null. |
