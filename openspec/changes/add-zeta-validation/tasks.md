# Tasks: Add Zeta Validation Framework

## 1. Build Configuration
- [ ] 1.1 Add `judo-zeta-version` property to root `pom.xml` (set to SNAPSHOT)
- [ ] 1.2 Add Zeta annotations dependency to `model/pom.xml`
- [ ] 1.3 Add Zeta validation-core dependency to `model/pom.xml`
- [ ] 1.4 Add Zeta test dependencies to `model-test/pom.xml`
- [ ] 1.5 Verify build compiles successfully with new dependencies

## 2. Java Validator Implementation
- [ ] 2.1 Create `validation` package in model: `hu.blackbelt.judo.meta.script.validation`
- [ ] 2.2 Create `ScriptValidationConstants.java` with constraint names, messages, guard method names
- [ ] 2.3 Create `rules/OperationBindingValidations.java` with `@ValidationContext(OperationBinding.class)`
- [ ] 2.4 Implement `ScriptReturnStatementCardinalityIsValid` constraint with guard
- [ ] 2.5 Implement `ScriptReturnStatementCardinalityIsValidCollection` constraint with guard
- [ ] 2.6 Implement `ScriptReturnTypeIsValid` constraint with guard
- [ ] 2.7 Create `ScriptValidator.java` entry point (follows `EsmValidator` pattern)
- [ ] 2.8 Verify Java validator compiles and can be instantiated

## 3. Test Infrastructure
- [ ] 3.1 Create `ValidatorType.java` enum (EVL, JAVA)
- [ ] 3.2 Create `AbstractScriptValidationTest.java` base class
  - [ ] 3.2.1 Add `initModel()` method
  - [ ] 3.2.2 Add `runValidation()` method supporting both EVL and Java
  - [ ] 3.2.3 Add EVL execution logic with constraint name extraction
  - [ ] 3.2.4 Add Java validation invocation
- [ ] 3.3 Update existing `ScriptValidationTest.java` to extend base class
- [ ] 3.4 Convert test methods to use `@ParameterizedTest` with `@EnumSource(ValidatorType.class)`
- [ ] 3.5 Ensure existing tests pass with both validators

## 4. Additional Test Cases
- [ ] 4.1 Create `ScriptValidationBindingTest.java` for OperationBinding validations
  - [ ] 4.1.1 Test `ScriptReturnStatementCardinalityIsValid` error case
  - [ ] 4.1.2 Test `ScriptReturnStatementCardinalityIsValidCollection` error case
  - [ ] 4.1.3 Test `ScriptReturnTypeIsValid` error case
  - [ ] 4.1.4 Test valid model (no errors)
- [ ] 4.2 Verify all tests pass with both EVL and JAVA validator types

## 5. Performance Benchmark
- [ ] 5.1 Create `ScriptValidationPerformanceTest.java`
- [ ] 5.2 Implement model generation method creating 10,000+ elements
  - [ ] 5.2.1 Generate OperationBindings with various configurations
  - [ ] 5.2.2 Match rackinspect model characteristics (scripts, return statements)
- [ ] 5.3 Add warmup iterations
- [ ] 5.4 Add benchmark iterations for EVL, Java Sequential, Java Parallel
- [ ] 5.5 Calculate and log statistics (avg, min, max, speedup)
- [ ] 5.6 Verify both validators produce same validation results on large model

## 6. Documentation
- [ ] 6.1 Create `docs/` directory structure
- [ ] 6.2 Create `docs/validation/README.md` with overview
- [ ] 6.3 Create `docs/validation/java-validation-framework.md`
  - [ ] 6.3.1 Reference Zeta documentation (do not copy)
  - [ ] 6.3.2 Document Script-specific validation rules
  - [ ] 6.3.3 Add usage examples
- [ ] 6.4 Document all implemented validation methods with descriptions
- [ ] 6.5 Convert `README.adoc` to `README.md` (preserve content)
- [ ] 6.6 Convert any PlantUML diagrams to Mermaid

## 7. AGENTS.md Update
- [ ] 7.1 Update `AGENTS.md` to reference validation documentation
- [ ] 7.2 Add validation rules section listing EVL and Java locations
- [ ] 7.3 Reference Zeta docs path: `docs/zeta/`

## 8. Final Validation
- [ ] 8.1 Run full build: `mvn clean install`
- [ ] 8.2 Run all tests and verify pass
- [ ] 8.3 Review validation parity between EVL and Java
- [ ] 8.4 Run performance test and document results
