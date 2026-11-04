# Change: Add Zeta-based Java Validation Framework

## Why
The current Script model validation relies exclusively on EVL (Epsilon Validation Language) scripts. While EVL is powerful, it has limitations:
- Poor IDE support for debugging and refactoring
- Performance overhead compared to native Java
- Difficult to maintain and test in isolation
- No compile-time type safety

The ESM module has already implemented a dual validation approach using the Zeta framework, running both EVL and Java validators in parallel with identical test cases. This proposal brings the same capability to the Script model.

## What Changes

### Core Implementation
- Add Zeta validation framework dependency (`judo-zeta-version` property)
- Create `ScriptValidator.java` in model project using Zeta annotations
- Convert 3 EVL constraints to Java validation rules:
  - `ScriptReturnStatementCardinalityIsValid`
  - `ScriptReturnStatementCardinalityIsValidCollection`
  - `ScriptReturnTypeIsValid`
- Use string constants for all constraint names, messages, and guard method names

### Test Infrastructure
- Create `AbstractScriptValidationTest` base class for dual validation
- Create `ValidatorType` enum (EVL, JAVA)
- Modify existing `ScriptValidationTest` to use parameterized tests
- Ensure all test cases run with both EVL and Java validation
- Add performance benchmark test with 10,000+ elements

### Documentation Updates
- Create `docs/validation/` directory structure
- Add `README.md` with validation overview
- Add `java-validation-framework.md` referencing Zeta documentation
- Document all implemented validation methods
- Convert existing `.adoc` files (except under `pages/`) to Markdown
- Convert PlantUML diagrams to Mermaid

### Build Configuration
- Add `judo-zeta-version` property in parent `pom.xml`
- Add Zeta dependencies to model and model-test modules
- Update all Zeta references to use the version property

## Impact
- **Affected specs:** script-validation (new capability)
- **Affected code:**
  - `model/pom.xml` - Add Zeta dependency
  - `model-test/pom.xml` - Add test dependencies
  - `pom.xml` - Add judo-zeta-version property
  - `model/src/main/java/hu/blackbelt/judo/meta/script/validation/` - New package
  - `model-test/src/test/java/hu/blackbelt/judo/meta/script/` - Updated tests
  - `docs/` - New documentation directory
  - `README.adoc` - Convert to Markdown
