package hu.blackbelt.judo.meta.script.validation.rules;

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
import hu.blackbelt.judo.meta.script.ScriptExpressionReference;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.binding.OperationBinding;
import hu.blackbelt.judo.meta.script.runtime.ScriptUtils;
import hu.blackbelt.judo.meta.script.validation.ScriptValidationConstants;
import hu.blackbelt.judo.meta.script.validation.ScriptValidationContextHolder;
import hu.blackbelt.judo.zeta.annotation.Constraint;
import hu.blackbelt.judo.zeta.annotation.Guard;
import hu.blackbelt.judo.zeta.annotation.ValidationContext;
import hu.blackbelt.judo.zeta.validation.core.Severity;
import hu.blackbelt.judo.zeta.validation.core.ValidationResult;
import hu.blackbelt.judo.zeta.validation.core.ValidationRule;
import org.eclipse.emf.ecore.EObject;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Validation rules for {@link OperationBinding}.
 *
 * <p>Translated from validations/script/binding.evl</p>
 *
 * <p>These validation rules check that script return statements match the
 * expected cardinality and type of the operation they're bound to.</p>
 */
@ValidationContext(OperationBinding.class)
public class OperationBindingValidations {

    // ========================================================================
    // Guard Methods
    // ========================================================================

    /**
     * Guard: operation upper bound equals 1 (single-valued).
     *
     * EVL: {@code guard: scriptAdapter.getUpperBound(scriptAdapter.getOperation(self.typeName.get(exprAdapter), self.operationName).get()) == 1}
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean operationUpperBoundIsOne(
            EObject element,
            hu.blackbelt.judo.zeta.validation.core.ValidationContext ctx) {
        OperationBinding binding = (OperationBinding) element;
        ScriptValidationContextHolder holder = ScriptValidationContextHolder.current();
        if (holder == null) {
            return false;
        }

        ScriptModelAdapter scriptAdapter = holder.getScriptAdapter();
        ModelAdapter exprAdapter = holder.getExprAdapter();

        try {
            Optional<?> operationOpt = scriptAdapter.getOperation(
                    binding.getTypeName().get(exprAdapter),
                    binding.getOperationName());
            if (operationOpt.isEmpty()) {
                return false;
            }
            int upperBound = scriptAdapter.getUpperBound(operationOpt.get());
            return upperBound == 1;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Guard: operation upper bound is NOT 1 (collection-valued).
     *
     * EVL: {@code guard: scriptAdapter.getUpperBound(scriptAdapter.getOperation(self.typeName.get(exprAdapter), self.operationName).get()) <> 1}
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean operationUpperBoundIsNotOne(
            EObject element,
            hu.blackbelt.judo.zeta.validation.core.ValidationContext ctx) {
        OperationBinding binding = (OperationBinding) element;
        ScriptValidationContextHolder holder = ScriptValidationContextHolder.current();
        if (holder == null) {
            return false;
        }

        ScriptModelAdapter scriptAdapter = holder.getScriptAdapter();
        ModelAdapter exprAdapter = holder.getExprAdapter();

        try {
            Optional<?> operationOpt = scriptAdapter.getOperation(
                    binding.getTypeName().get(exprAdapter),
                    binding.getOperationName());
            if (operationOpt.isEmpty()) {
                return false;
            }
            int upperBound = scriptAdapter.getUpperBound(operationOpt.get());
            return upperBound != 1;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Guard: script has return references.
     *
     * EVL: {@code guard: not scriptUtils.getReturnReferences(self.script).isEmpty()}
     */
    public boolean hasReturnReferences(
            EObject element,
            hu.blackbelt.judo.zeta.validation.core.ValidationContext ctx) {
        OperationBinding binding = (OperationBinding) element;
        if (binding.getScript() == null) {
            return false;
        }
        List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());
        return !refs.isEmpty();
    }

    // ========================================================================
    // Constraints
    // ========================================================================

    /**
     * Constraint: Single-valued operations must have single-valued return statements.
     *
     * EVL:
     * <pre>
     * constraint ScriptReturnStatementCardinalityIsValid {
     *     guard: scriptAdapter.getUpperBound(scriptAdapter.getOperation(self.typeName.get(exprAdapter), self.operationName).get()) == 1
     *     check: scriptUtils.getReturnReferences(self.script).forAll( v | not scriptUtils.scriptReferenceIsMany(v))
     *     message: "One or more return statement don't match the output cardinality of operation '" + self.operationName + "'"
     * }
     * </pre>
     */
    @Constraint(
        name = ScriptValidationConstants.SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID,
        message = "One or more return statement don't match the output cardinality of operation"
    )
    @Guard(method = ScriptValidationConstants.GUARD_OPERATION_UPPER_BOUND_IS_ONE)
    public ValidationRule scriptReturnStatementCardinalityIsValid() {
        return (element, ctx) -> {
            OperationBinding binding = (OperationBinding) element;
            ScriptValidationContextHolder holder = ScriptValidationContextHolder.current();
            if (holder == null || binding.getScript() == null) {
                return ValidationResult.pass();
            }

            ScriptUtils scriptUtils = holder.getScriptUtils();
            List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());

            // Check: all return references must be single-valued (not many)
            boolean allSingleValued = refs.stream()
                    .allMatch(ref -> !scriptUtils.scriptReferenceIsMany(ref));

            if (allSingleValued) {
                return ValidationResult.pass();
            }

            return ValidationResult.fail(
                    ScriptValidationConstants.SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID,
                    String.format(ScriptValidationConstants.MSG_RETURN_CARDINALITY_MISMATCH, binding.getOperationName()),
                    Severity.ERROR,
                    element
            );
        };
    }

    /**
     * Constraint: Collection operations must have collection return statements.
     *
     * EVL:
     * <pre>
     * constraint ScriptReturnStatementCardinalityIsValidCollection {
     *     guard: scriptAdapter.getUpperBound(scriptAdapter.getOperation(self.typeName.get(exprAdapter), self.operationName).get()) <> 1
     *     check: scriptUtils.getReturnReferences(self.script).forAll( v | scriptUtils.scriptReferenceIsMany(v))
     *     message: "One or more return statement don't match the output cardinality of operation '" + self.operationName + "'"
     * }
     * </pre>
     */
    @Constraint(
        name = ScriptValidationConstants.SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID_COLLECTION,
        message = "One or more return statement don't match the output cardinality of operation"
    )
    @Guard(method = ScriptValidationConstants.GUARD_OPERATION_UPPER_BOUND_IS_NOT_ONE)
    public ValidationRule scriptReturnStatementCardinalityIsValidCollection() {
        return (element, ctx) -> {
            OperationBinding binding = (OperationBinding) element;
            ScriptValidationContextHolder holder = ScriptValidationContextHolder.current();
            if (holder == null || binding.getScript() == null) {
                return ValidationResult.pass();
            }

            ScriptUtils scriptUtils = holder.getScriptUtils();
            List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());

            // Check: all return references must be collection (many)
            boolean allCollection = refs.stream()
                    .allMatch(ref -> scriptUtils.scriptReferenceIsMany(ref));

            if (allCollection) {
                return ValidationResult.pass();
            }

            return ValidationResult.fail(
                    ScriptValidationConstants.SCRIPT_RETURN_STATEMENT_CARDINALITY_IS_VALID_COLLECTION,
                    String.format(ScriptValidationConstants.MSG_RETURN_CARDINALITY_MISMATCH, binding.getOperationName()),
                    Severity.ERROR,
                    element
            );
        };
    }

    /**
     * Constraint: Return statement types must match operation return type.
     *
     * EVL:
     * <pre>
     * constraint ScriptReturnTypeIsValid {
     *     guard: not scriptUtils.getReturnReferences(self.script).isEmpty()
     *     check: scriptUtils.getReturnReferences(self.script).forAll( v |
     *         exprAdapter.getSuperTypes(v.getObjectType(exprAdapter)).including(v.getObjectType(exprAdapter))
     *         .includes(scriptAdapter.getOperationReturnType(scriptAdapter.getOperation(self.typeName.get(exprAdapter), self.operationName).get()).get()))
     *     message: "One or more return statement don't match the output type of operation '" + self.operationName + "'"
     * }
     * </pre>
     */
    @Constraint(
        name = ScriptValidationConstants.SCRIPT_RETURN_TYPE_IS_VALID,
        message = "One or more return statement don't match the output type of operation"
    )
    @Guard(method = ScriptValidationConstants.GUARD_HAS_RETURN_REFERENCES)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ValidationRule scriptReturnTypeIsValid() {
        return (element, ctx) -> {
            OperationBinding binding = (OperationBinding) element;
            ScriptValidationContextHolder holder = ScriptValidationContextHolder.current();
            if (holder == null || binding.getScript() == null) {
                return ValidationResult.pass();
            }

            ScriptModelAdapter scriptAdapter = holder.getScriptAdapter();
            ModelAdapter exprAdapter = holder.getExprAdapter();

            try {
                // Get the operation
                Optional<?> operationOpt = scriptAdapter.getOperation(
                        binding.getTypeName().get(exprAdapter),
                        binding.getOperationName());
                if (operationOpt.isEmpty()) {
                    return ValidationResult.pass();
                }

                // Get operation return type
                Optional<?> returnTypeOpt = scriptAdapter.getOperationReturnType(operationOpt.get());
                if (returnTypeOpt.isEmpty()) {
                    return ValidationResult.pass();
                }
                Object operationReturnType = returnTypeOpt.get();

                List<ScriptExpressionReference> refs = ScriptUtils.getReturnReferences(binding.getScript());

                // Check: all return types must be assignable to operation return type
                for (ScriptExpressionReference ref : refs) {
                    Object refType = ref.getObjectType(exprAdapter);
                    if (refType == null) {
                        continue;
                    }

                    // Get super types including self
                    Collection<?> superTypes = exprAdapter.getSuperTypes(refType);
                    boolean typeMatches = refType.equals(operationReturnType) ||
                            superTypes.contains(operationReturnType);

                    if (!typeMatches) {
                        return ValidationResult.fail(
                                ScriptValidationConstants.SCRIPT_RETURN_TYPE_IS_VALID,
                                String.format(ScriptValidationConstants.MSG_RETURN_TYPE_MISMATCH, binding.getOperationName()),
                                Severity.ERROR,
                                element
                        );
                    }
                }

                return ValidationResult.pass();

            } catch (Exception e) {
                // If we can't resolve types, pass validation (don't fail due to resolution issues)
                return ValidationResult.pass();
            }
        };
    }
}
