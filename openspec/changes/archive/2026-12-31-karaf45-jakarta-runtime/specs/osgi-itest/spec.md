## MODIFIED Requirements

### Requirement: Bundle loads in Karaf
The osgi bundle SHALL load and activate successfully in an Apache Karaf 4.5.1 container with all required dependencies resolved.

#### Scenario: Bundle activation
- **GIVEN** a Karaf container provisioned with JUDO features
- **WHEN** the script OSGi bundle is installed
- **THEN** the bundle reaches ACTIVE state
