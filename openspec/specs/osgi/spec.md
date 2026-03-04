# osgi Specification

## Purpose
Repackages the Script model as an OSGi bundle with Epsilon runtime integration and provides automatic discovery and registration of Script models from other bundles via the `ScriptModelBundleTracker` component.

## Architecture
- `ScriptModelBundleTracker` is an OSGi Declarative Services `@Component(immediate = true)` that uses `BundleTrackerManager` to watch for bundles
- `ScriptBundlePredicate` filters bundles containing a `Script-Models` manifest header
- `ScriptRegisterCallback` loads the model file specified in the header and registers a `ScriptModel` OSGi service
- `ScriptUnregisterCallback` unregisters the service and unloads the model
- Manifest header format: `Script-Models: file=model/name.model;name=model-name`

## Requirements

### Requirement: Automatic bundle discovery
ScriptModelBundleTracker SHALL activate on component start and begin tracking bundles that match ScriptBundlePredicate (presence of `Script-Models` manifest header).

#### Scenario: Bundle with Script-Models header arrives
- **GIVEN** the ScriptModelBundleTracker is active
- **WHEN** a new bundle with `Script-Models: file=model/test.model;name=test` is installed and started
- **THEN** ScriptRegisterCallback is invoked and a ScriptModel service is registered

### Requirement: Service registration
ScriptRegisterCallback SHALL load the model file from the bundle, create a ScriptModel instance, and register it as an OSGi service with the model name as a service property.

#### Scenario: Model loaded and registered
- **GIVEN** a bundle with a valid `Script-Models` header pointing to an existing model file
- **WHEN** the register callback is triggered
- **THEN** a `ServiceRegistration<ScriptModel>` is created and stored in the tracker's registry

### Requirement: Service unregistration on bundle stop
ScriptUnregisterCallback SHALL unregister the ScriptModel service and clean up resources when the tracked bundle is stopped or uninstalled.

#### Scenario: Bundle stopped
- **GIVEN** a bundle with a registered ScriptModel service
- **WHEN** the bundle is stopped
- **THEN** the ServiceRegistration is unregistered and removed from the tracker's registry

### Requirement: Component lifecycle
ScriptModelBundleTracker SHALL start tracking on `@Activate` and stop tracking on `@Deactivate`, cleaning up all registrations.

#### Scenario: Component deactivation
- **GIVEN** multiple ScriptModel services registered from various bundles
- **WHEN** the ScriptModelBundleTracker component is deactivated
- **THEN** all tracked registrations are unregistered
