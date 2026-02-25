# builder-jcl-asm Specification

## Purpose
Provides the ASM-specific implementation of `JclExtractor` that iterates EOperations annotated with script bodies in an ASM model and builds Script model instances for each.

## Architecture
- `AsmJclExtractor` implements `JclExtractor`
- Uses `AsmUtils` to navigate the ASM model and find EOperations with JCL script annotations
- Delegates to `JclScriptBuilder` (configured with `AsmScriptModelAdapter`) for actual script building
- Returns a `ResourceSet` containing all extracted Script models

## Requirements

### Requirement: Extract scripts from ASM operations
`AsmJclExtractor.extractScripts()` SHALL iterate all EOperations in the ASM model that have script annotations, build a Script for each using JclScriptBuilder, and return them in a ResourceSet.

#### Scenario: ASM model with annotated operations
- **GIVEN** an ASM model containing an EClass with two EOperations that have JCL script body annotations
- **WHEN** `extractScripts()` is called
- **THEN** the returned ResourceSet contains two Script resources

#### Scenario: ASM model with no script annotations
- **GIVEN** an ASM model where no EOperations have script annotations
- **WHEN** `extractScripts()` is called
- **THEN** the returned ResourceSet is empty

### Requirement: Configure builder with ASM adapter
AsmJclExtractor SHALL configure the JclScriptBuilder with an AsmScriptModelAdapter and AsmScriptExpressionModelAdapter so that type resolution and operation lookup use Ecore/ASM types.

#### Scenario: Type resolution during extraction
- **GIVEN** a JCL script body referencing an EClass type by name
- **WHEN** the script is built during extraction
- **THEN** the builder's adapter resolves the type to the correct EClass in the ASM model
