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

/**
 * Constants for Script model validation rules.
 *
 * <p>This class defines string constants for all constraint names, error messages,
 * and guard method names used in Script validation. Using constants ensures:
 * <ul>
 *   <li>Compile-time checking of constraint references</li>
 *   <li>Easy refactoring across the codebase</li>
 *   <li>Consistency between EVL and Java validation</li>
 * </ul>
 *
 * <p>Constraint names MUST match the EVL constraint names exactly to ensure
 * test parity between EVL and Java validators.</p>
 */
public final class ScriptValidationConstants {

    private ScriptValidationConstants() {
        // Prevent instantiation
    }

    // ========================================================================
    // Constraint Names - OperationBinding
    // ========================================================================

    /**
     * Validates that single-valued operations have single-valued return statements.
     */
    public static final String SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID =
        "ScriptReturnStatementCardinalityIsValid";

    /**
     * Validates that collection operations have collection return statements.
     */
    public static final String SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID_COLLECTION =
        "ScriptReturnStatementCardinalityIsValidCollection";

    /**
     * Validates that return statement types match operation return types.
     */
    public static final String SCRIPT_RETURN_TYPE_IS_VALID =
        "ScriptReturnTypeIsValid";

    // ========================================================================
    // Error Messages
    // ========================================================================

    /**
     * Message for cardinality mismatch errors.
     * Format: String.format(MSG_RETURN_CARDINALITY_MISMATCH, operationName)
     */
    public static final String MSG_RETURN_CARDINALITY_MISMATCH =
        "One or more return statement don't match the output cardinality of operation '%s'";

    /**
     * Message for return type mismatch errors.
     * Format: String.format(MSG_RETURN_TYPE_MISMATCH, operationName)
     */
    public static final String MSG_RETURN_TYPE_MISMATCH =
        "One or more return statement don't match the output type of operation '%s'";

    // ========================================================================
    // Guard Method Names
    // ========================================================================

    /**
     * Guard method: returns true if operation upper bound equals 1.
     */
    public static final String GUARD_OPERATION_UPPER_BOUND_IS_ONE =
        "operationUpperBoundIsOne";

    /**
     * Guard method: returns true if operation upper bound is NOT 1.
     */
    public static final String GUARD_OPERATION_UPPER_BOUND_IS_NOT_ONE =
        "operationUpperBoundIsNotOne";

    /**
     * Guard method: returns true if script has return references.
     */
    public static final String GUARD_HAS_RETURN_REFERENCES =
        "hasReturnReferences";
}
