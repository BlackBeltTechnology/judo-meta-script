package hu.blackbelt.judo.meta.script.validation;

/*-
 * #%L
 * JUDO :: Script :: Model :: Eclipse plugin
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.runtime.ScriptUtils;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import hu.blackbelt.judo.meta.script.validation.rules.OperationBindingValidations;
import hu.blackbelt.judo.zeta.common.ExtensionMethodRegistry;
import hu.blackbelt.judo.zeta.validation.core.Severity;
import hu.blackbelt.judo.zeta.validation.core.ValidationContext;
import hu.blackbelt.judo.zeta.validation.core.ValidationExecutor;
import hu.blackbelt.judo.zeta.validation.core.ValidationRegistry;
import hu.blackbelt.judo.zeta.validation.core.ValidationResult;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.slf4j.Logger;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Entry point for Java-based Script model validation.
 *
 * <p>This validator provides a native Java alternative to EVL (Epsilon Validation Language)
 * validation with better IDE integration, debugging support, and performance.</p>
 *
 * <p>Script validation requires external adapters that provide metadata about operations
 * and types. Use the validation methods that accept adapters.</p>
 *
 * <p>Example usage:</p>
 * <pre>
 * {@code
 * ScriptValidator.validateScript(
 *     log,
 *     scriptModelSupport,
 *     scriptAdapter,
 *     exprAdapter,
 *     scriptUtils,
 *     expectedErrors,
 *     expectedWarnings,
 *     false // parallel
 * );
 * }
 * </pre>
 */
public class ScriptValidator {

    /**
     * Validation exception for Script model validation failures.
     */
    public static class ScriptValidationException extends Exception {
        private final List<ValidationResult> errors;
        private final List<ValidationResult> warnings;

        public ScriptValidationException(String message, List<ValidationResult> errors, List<ValidationResult> warnings) {
            super(message);
            this.errors = Collections.unmodifiableList(errors);
            this.warnings = Collections.unmodifiableList(warnings);
        }

        public List<ValidationResult> getErrors() {
            return errors;
        }

        public List<ValidationResult> getWarnings() {
            return warnings;
        }
    }

    /**
     * Validate Script model using Java validation rules.
     *
     * @param log the logger
     * @param scriptModelSupport the script model resource support
     * @param scriptAdapter the script model adapter
     * @param exprAdapter the expression model adapter
     * @param scriptUtils the script utilities
     * @throws ScriptValidationException if validation fails
     */
    public static void validateScript(
            Logger log,
            ScriptModelResourceSupport scriptModelSupport,
            ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter,
            ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter,
            ScriptUtils scriptUtils) throws ScriptValidationException {
        validateScript(log, scriptModelSupport, scriptAdapter, exprAdapter, scriptUtils, null, null, false);
    }

    /**
     * Validate Script model with expected errors and warnings (for testing).
     *
     * @param log the logger
     * @param scriptModelSupport the script model resource support
     * @param scriptAdapter the script model adapter
     * @param exprAdapter the expression model adapter
     * @param scriptUtils the script utilities
     * @param expectedErrors expected error constraint names (format: "ConstraintName|message" or just "ConstraintName")
     * @param expectedWarnings expected warning constraint names
     * @throws ScriptValidationException if validation fails unexpectedly
     */
    public static void validateScript(
            Logger log,
            ScriptModelResourceSupport scriptModelSupport,
            ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter,
            ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter,
            ScriptUtils scriptUtils,
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings) throws ScriptValidationException {
        validateScript(log, scriptModelSupport, scriptAdapter, exprAdapter, scriptUtils,
                expectedErrors, expectedWarnings, false);
    }

    /**
     * Validate Script model with all options.
     *
     * @param log the logger
     * @param scriptModelSupport the script model resource support
     * @param scriptAdapter the script model adapter
     * @param exprAdapter the expression model adapter
     * @param scriptUtils the script utilities
     * @param expectedErrors expected error constraint names (format: "ConstraintName|message" or just "ConstraintName")
     * @param expectedWarnings expected warning constraint names
     * @param parallel use parallel execution
     * @throws ScriptValidationException if validation fails unexpectedly
     */
    public static void validateScript(
            Logger log,
            ScriptModelResourceSupport scriptModelSupport,
            ScriptModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> scriptAdapter,
            ModelAdapter<?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?> exprAdapter,
            ScriptUtils scriptUtils,
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings,
            boolean parallel) throws ScriptValidationException {

        log.info("Starting Java-based Script validation...");

        // Initialize validation context holder with adapters
        try (ScriptValidationContextHolder holder =
                     ScriptValidationContextHolder.initialize(scriptAdapter, exprAdapter, scriptUtils)) {

            // Create validation infrastructure
            ValidationRegistry registry = new ValidationRegistry();
            ExtensionMethodRegistry extensionRegistry = new ExtensionMethodRegistry();

            // Create validation context
            ValidationContext context = new ValidationContext(
                    new ScriptModelProvider(),
                    scriptModelSupport.getResourceSet(),
                    extensionRegistry
            );
            context.setValidationRegistry(registry);

            // Register validation rule classes
            try {
                registry.register(OperationBindingValidations.class);
                log.debug("Registered OperationBinding validation rules");
            } catch (Exception e) {
                log.error("Failed to register validation rules", e);
                throw new RuntimeException("Failed to register validation rules", e);
            }

            // Collect all elements to validate
            List<EObject> elements = collectElements(scriptModelSupport.getResourceSet());
            log.debug("Validating {} elements", elements.size());

            // Execute validation
            ValidationExecutor executor = new ValidationExecutor(registry, context, parallel);
            List<ValidationResult> results = executor.validate(elements);

            // Separate errors and warnings
            List<ValidationResult> errors = results.stream()
                    .filter(r -> r.isFailed() && r.getSeverity() == Severity.ERROR)
                    .collect(Collectors.toList());
            List<ValidationResult> warnings = results.stream()
                    .filter(r -> r.isFailed() && r.getSeverity() == Severity.WARNING)
                    .collect(Collectors.toList());

            // Log results
            for (ValidationResult error : errors) {
                log.error("Constraint violation: {} - {}",
                        error.getConstraintName(), error.getMessage());
            }
            for (ValidationResult warning : warnings) {
                log.warn("Constraint warning: {} - {}",
                        warning.getConstraintName(), warning.getMessage());
            }

            // Handle expected errors/warnings for testing
            if (expectedErrors != null || expectedWarnings != null) {
                validateExpectations(log, errors, warnings, expectedErrors, expectedWarnings);
            } else {
                // No expectations - fail if there are errors
                if (!errors.isEmpty()) {
                    throw new ScriptValidationException(
                            "Script validation failed with " + errors.size() + " error(s)",
                            errors, warnings);
                }
            }

            log.info("Java-based Script validation completed. Errors: {}, Warnings: {}",
                    errors.size(), warnings.size());
        }
    }

    /**
     * Collect all elements from the resource set.
     */
    private static List<EObject> collectElements(ResourceSet resourceSet) {
        List<EObject> elements = new ArrayList<>();
        for (Resource resource : resourceSet.getResources()) {
            resource.getAllContents().forEachRemaining(elements::add);
        }
        return elements;
    }

    /**
     * Validate that actual errors/warnings match expected ones.
     */
    private static void validateExpectations(
            Logger log,
            List<ValidationResult> errors,
            List<ValidationResult> warnings,
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings) throws ScriptValidationException {

        Set<String> expectedErrorSet = expectedErrors != null ?
                new HashSet<>(expectedErrors) : Collections.emptySet();
        Set<String> expectedWarningSet = expectedWarnings != null ?
                new HashSet<>(expectedWarnings) : Collections.emptySet();

        // Convert actual results to constraint names (with messages for comparison)
        Set<String> actualErrors = errors.stream()
                .map(r -> r.getConstraintName() + "|" + r.getMessage())
                .collect(Collectors.toSet());
        Set<String> actualErrorNames = errors.stream()
                .map(ValidationResult::getConstraintName)
                .collect(Collectors.toSet());

        Set<String> actualWarnings = warnings.stream()
                .map(r -> r.getConstraintName() + "|" + r.getMessage())
                .collect(Collectors.toSet());
        Set<String> actualWarningNames = warnings.stream()
                .map(ValidationResult::getConstraintName)
                .collect(Collectors.toSet());

        // Check for unexpected errors
        Set<String> unexpectedErrors = new HashSet<>();
        for (String actual : actualErrors) {
            String constraintName = actual.split("\\|")[0];
            boolean found = expectedErrorSet.stream()
                    .anyMatch(e -> e.equals(actual) || e.equals(constraintName) || e.startsWith(constraintName + "|"));
            if (!found) {
                unexpectedErrors.add(actual);
            }
        }

        // Check for missing expected errors
        Set<String> missingErrors = new HashSet<>();
        for (String expected : expectedErrorSet) {
            String constraintName = expected.split("\\|")[0];
            boolean found = actualErrors.contains(expected) ||
                    actualErrorNames.contains(constraintName) ||
                    actualErrors.stream().anyMatch(a -> a.startsWith(constraintName + "|"));
            if (!found) {
                missingErrors.add(expected);
            }
        }

        // Check for unexpected warnings
        Set<String> unexpectedWarnings = new HashSet<>();
        for (String actual : actualWarnings) {
            String constraintName = actual.split("\\|")[0];
            boolean found = expectedWarningSet.stream()
                    .anyMatch(w -> w.equals(actual) || w.equals(constraintName) || w.startsWith(constraintName + "|"));
            if (!found) {
                unexpectedWarnings.add(actual);
            }
        }

        // Check for missing expected warnings
        Set<String> missingWarnings = new HashSet<>();
        for (String expected : expectedWarningSet) {
            String constraintName = expected.split("\\|")[0];
            boolean found = actualWarnings.contains(expected) ||
                    actualWarningNames.contains(constraintName) ||
                    actualWarnings.stream().anyMatch(a -> a.startsWith(constraintName + "|"));
            if (!found) {
                missingWarnings.add(expected);
            }
        }

        // Build error message if expectations not met
        StringBuilder sb = new StringBuilder();
        if (!unexpectedErrors.isEmpty()) {
            sb.append("Unexpected errors: ").append(unexpectedErrors).append("\n");
        }
        if (!missingErrors.isEmpty()) {
            sb.append("Missing expected errors: ").append(missingErrors).append("\n");
        }
        if (!unexpectedWarnings.isEmpty()) {
            sb.append("Unexpected warnings: ").append(unexpectedWarnings).append("\n");
        }
        if (!missingWarnings.isEmpty()) {
            sb.append("Missing expected warnings: ").append(missingWarnings).append("\n");
        }

        if (sb.length() > 0) {
            log.error("Validation expectation mismatch:\n{}", sb);
            throw new ScriptValidationException(
                    "Validation expectations not met: " + sb,
                    errors, warnings);
        }
    }
}
