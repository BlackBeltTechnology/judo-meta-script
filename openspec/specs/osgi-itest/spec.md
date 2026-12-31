# osgi-itest Specification

## Purpose
Integration tests that verify the Script model OSGi bundle loads correctly, services are registered, and models can be validated inside an Apache Karaf container using Pax Exam.

## Architecture
- `ScriptModelLoadITest` uses Pax Exam with `@RunWith(PaxExam.class)` to launch a Karaf container
- Test bundles are created dynamically using TinyBundles with `Script-Models` manifest headers
- Tests verify bundle state, service availability, and model validation within the OSGi runtime
- Karaf configuration includes the project's feature repositories and required JUDO features

## Requirements

### Requirement: Bundle loads in Karaf
The osgi bundle SHALL load and activate successfully in an Apache Karaf 4.5.1 container with all required dependencies resolved.

#### Scenario: Bundle activation
- **GIVEN** a Karaf container provisioned with JUDO features
- **WHEN** the script OSGi bundle is installed
- **THEN** the bundle reaches ACTIVE state

### Requirement: ScriptModel service discovery
When a test bundle with a `Script-Models` header is installed, the `ScriptModelBundleTracker` SHALL discover it and register a ScriptModel service.

#### Scenario: Service available after bundle install
- **GIVEN** the ScriptModelBundleTracker is active in Karaf
- **WHEN** a test bundle with `Script-Models` manifest header is installed
- **THEN** a ScriptModel service is available in the OSGi service registry

### Requirement: Model validation in container
Script models loaded via OSGi SHALL be validatable using the Epsilon EVL rules within the container.

#### Scenario: Validate loaded model
- **GIVEN** a ScriptModel service registered from a test bundle
- **WHEN** Epsilon EVL validation is triggered on the model
- **THEN** the validation completes without container-related errors
