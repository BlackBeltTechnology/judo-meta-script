# Ecore Model Editing Notes

When editing the `script.ecore` file in Eclipse, the generated resource paths must be corrected afterwards in both the `.ecore` and `.genmodel` XML files.

## The Problem

Eclipse uses relative paths (like `../../../` or `../../` or `../`) to reference external Ecore models (e.g., Expression metamodel). These relative paths depend on your local Eclipse workspace layout and will not resolve correctly in other environments.

## The Fix

Replace relative path prefixes with Eclipse platform resource URIs:

| Before (relative) | After (platform) |
|---|---|
| `../../../hu.blackbelt.judo.meta.expression.model/model/expression.ecore` | `platform:/resource/hu.blackbelt.judo.meta.expression.model/model/expression.ecore` |

The `replace-resource-path.sh` script automates this replacement:

```bash
# Default: replaces "../.." prefix
./replace-resource-path.sh

# Custom prefix (special characters should be escaped for regex)
./replace-resource-path.sh "\.\./\.\./\.\."
```

> **Note:** Run this script every time you save changes to `script.ecore` or `script.genmodel` in Eclipse's graphical editor.
