package hu.blackbelt.judo.meta.script.adapters.asm;

/*-
 * #%L
 * JUDO :: Script :: Model :: ASM Model adapter
 * %%
 * Copyright (C) 2018 - 2022 BlackBelt Technology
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

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import org.eclipse.emf.ecore.*;

import java.util.List;
import java.util.Optional;

public class AsmScriptModelAdapter implements ScriptModelAdapter<EClassifier, EDataType, EEnum, EClass, EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit, EOperation, EParameter> {

    private static final String DEFAULT_VALUE_ANNOTATION = "default";
    private AsmScriptExpressionModelAdapter asmModelAdapter;

    public AsmScriptModelAdapter(AsmScriptExpressionModelAdapter asmModelAdapter) {
        this.asmModelAdapter = asmModelAdapter;
    }

    @Override
    public AsmScriptExpressionModelAdapter getExpressionModelAdapter() {
        return asmModelAdapter;
    }

    @Override
    public Optional<? extends EAttribute> getPrimitiveQuery(EClassifier clazz, String queryName) {
        if (!(clazz instanceof EClass) || queryName == null || queryName.isEmpty()) {
            return Optional.empty();
        }
        return ((EClass) clazz).getEAllAttributes().stream()
                               .filter(r -> queryName.equals(r.getName())).findAny()
                               .filter(AsmScriptModelAdapter::isParameterizedFeature);
    }

    @Override
    public Optional<? extends EReference> getComplexQuery(EClassifier clazz, String queryName) {
        if (!(clazz instanceof EClass) || queryName == null || queryName.isEmpty()) {
            return Optional.empty();
        }

        return ((EClass) clazz).getEAllReferences().stream()
                               .filter(r -> queryName.equals(r.getName())).findAny()
                               .filter(AsmScriptModelAdapter::isParameterizedFeature);
    }

    public static boolean isParameterizedFeature(EStructuralFeature feature) {
        return feature.getEAnnotations().stream()
                      .anyMatch(a -> a.getSource() != null &&
                                     a.getSource().endsWith("parameterized") &&
                                     "true".equals(a.getDetails().get("value")));
    }

    @Override
    public Optional<? extends EOperation> getOperation(EClassifier clazz, String operationName) {
        return ((EClass) clazz).getEOperations().stream().filter(op -> operationName.equals(op.getName())).findAny();
    }

    @Override
    public List<EParameter> getOperationParameters(EOperation operation) {
        return operation.getEParameters();
    }

    @Override
    public Optional<? extends EClassifier> getOperationParameterType(EParameter operationParameter) {
        return Optional.of(operationParameter.getEType());
    }

    @Override
    public String getOperationParameterName(EParameter operationParameter) {
        return operationParameter.getName();
    }

    @Override
    public String getComplexQueryParameterName(EReference operationParameter) {
        return "input";
    }

    @Override
    public String getPrimitiveQueryParameterName(EAttribute operationParameter) {
        return "input";
    }

    @Override
    public int getParameterLowerBound(EParameter parameter) {
        return parameter.getLowerBound();
    }

    @Override
    public int getParameterUpperBound(EParameter parameter) {
        return parameter.getUpperBound();
    }

    @Override
    public boolean isImmutableParameter(EParameter parameter) {
        return !AsmUtils.annotatedAsFalse(parameter, "immutable");
    }

    public Optional<? extends EClassifier> getOperationParameterType(EOperation operation) {
        if (operation.getEParameters().size() > 0) {
            return Optional.of(operation.getEParameters().get(0).getEType());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public boolean isContainment(EReference reference) {
        return reference.isContainment();
    }

    @Override
    public int getLowerBound(EOperation operation) {
        return operation.getLowerBound();
    }

    @Override
    public int getUpperBound(EOperation operation) {
        return operation.getUpperBound();
    }

    @Override
    public boolean isBound(EOperation operation) {
        return AsmUtils.isBound(operation);
    }

    @Override
    public Optional<EClass> getOperationThisType(EOperation operation) {
        return AsmUtils.getExtensionAnnotationValue(operation, "instanceRepresentation", false)
                       .map(fqName -> (EClass) asmModelAdapter.getAsmUtils().resolve(fqName).get());
    }

    @Override
    public Optional<String> getDefaultConstructorReference(EClass clazz) {
        if (clazz.getEAllReferences().size() == 1) {
            return Optional.of(clazz.getEAllReferences().get(0).getName());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getDefaultConstructorAttribute(EClass clazz) {
        if (clazz.getEAllAttributes().size() == 1) {
            return Optional.of(clazz.getEAllAttributes().get(0).getName());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<? extends EClassifier> getType(TypeName elementName, boolean resolveDefaultTransferObject) {
        return getExpressionModelAdapter().get(elementName, resolveDefaultTransferObject);
    }

    @Override
    public Optional<? extends EClassifier> getOperationReturnType(EOperation operation) {
        if (operation.getEType() != null) {
            return Optional.of((EClass) operation.getEType());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getOperationReturnName(EOperation operation) {
        return AsmUtils.getOutputParameterName(operation);
    }

    @Override
    public boolean isRequiredTransferAttribute(EAttribute attribute) {
        return attribute.isRequired() && !AsmUtils.getExtensionAnnotationByName(attribute, DEFAULT_VALUE_ANNOTATION, false).isPresent();
    }

    @Override
    public boolean isRequiredTransferRelation(EReference relation) {
        return relation.isRequired() && !AsmUtils.getExtensionAnnotationByName(relation, DEFAULT_VALUE_ANNOTATION, false).isPresent();
    }

}
