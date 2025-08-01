package hu.blackbelt.judo.meta.script.adapters.esm;

/*-
 * #%L
 * JUDO :: Script :: Model :: ESM Model adapter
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

import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.*;
import hu.blackbelt.judo.meta.esm.runtime.EsmUtils;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.Primitive;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import org.apache.poi.ss.formula.functions.T;

import javax.swing.text.html.Option;
import java.util.*;

public class EsmScriptModelAdapter implements ScriptModelAdapter<NamespaceElement, Primitive, EnumerationType, Class, PrimitiveTypedElement, ReferenceTypedElement, TransferObjectType, PrimitiveTypedElement, ReferenceTypedElement, Sequence, hu.blackbelt.judo.meta.esm.measure.Measure, hu.blackbelt.judo.meta.esm.measure.Unit, Operation, Parameter> {

    private EsmModelAdapter esmModelAdapter;

    public EsmScriptModelAdapter(EsmModelAdapter asmModelAdapter) {
        this.esmModelAdapter = asmModelAdapter;
    }

    @Override
    public EsmModelAdapter getExpressionModelAdapter() {
        return esmModelAdapter;
    }

    @Override
    public Optional<? extends Operation> getOperation(NamespaceElement clazz, String operationName) {
        if (!(clazz instanceof TransferObjectType) || operationName == null || operationName.isEmpty()) {
            return Optional.empty();
        }

        TransferObjectType transferObject = (TransferObjectType) clazz;
        Optional<Operation> optOperation = transferObject.getOperations().stream()
                                                         .filter(operation -> operationName.equals(operation.getName()))
                                                         .findAny();

        // if not present, operation is potentially in a super type
        if (optOperation.isPresent()) {
            return optOperation;
        }

        if (EsmUtils.getAllSuperTypes(transferObject).contains(transferObject)) {
            throw new RuntimeException(String.format("Operation %s cannot be found because %s has recursive inheritance",
                                                     operationName, transferObject.getFQName()));
        }

        if (!EsmUtils.getAllMultipleInheritedOperationsWithoutImplementation(transferObject).isEmpty()) {
            throw new RuntimeException(String.format("Operation %1$s cannot be found because %2$s has multiple declarations for %1$s",
                                                     operationName, transferObject.getFQName()));
        }

        return EsmUtils.getAllOperations(transferObject).stream()
                       .filter(o -> operationName.equals(o.getName()))
                       .findAny();
    }

    @Override
    public Optional<? extends NamespaceElement> getOperationReturnType(Operation operation) {
        if (operation.getOutput() == null) {
            return Optional.empty();
        } else {
            return Optional.of(operation.getOutput().getTarget());
        }
    }

    @Override
    public List<Parameter> getOperationParameters(Operation operation) {
        if (operation.getInput() != null) {
            return Collections.singletonList(operation.getInput());
        } else {
            return Collections.emptyList();
        }

    }

    @Override
    public Optional<? extends NamespaceElement> getOperationParameterType(Parameter operationParameter) {
        return Optional.of(operationParameter.getTarget());
    }

    @Override
    public String getOperationParameterName(Parameter operationParameter) {
        return operationParameter.getName();
    }

    @Override
    public int getParameterLowerBound(Parameter parameter) {
        return parameter.getLower();
    }

    @Override
    public int getParameterUpperBound(Parameter parameter) {
        return parameter.getUpper();
    }

    @Override
    public boolean isImmutableParameter(Parameter parameter) {
        return true;
    }

    @Override
    public boolean isContainment(ReferenceTypedElement reference) {
        return reference instanceof RelationFeature && ((RelationFeature) reference).isAggregation();
    }

    @Override
    public int getLowerBound(Operation operation) {
        return operation.getOutput().getLower();
    }

    @Override
    public int getUpperBound(Operation operation) {
        return operation.getOutput().getUpper();
    }

    @Override
    public boolean isBound(Operation operation) {
        if (!OperationType.INSTANCE.equals(operation.getOperationType())) {
            return false;
        }
        Object container = operation.eContainer();
        if (container instanceof EntityType) {
            return true;
        }
        if (container instanceof TransferObjectType) {
            return ((TransferObjectType) container).getMappedEntity() != null;
        }
        return false;
    }

    @Override
    public Optional<Class> getOperationThisType(Operation operation) {
        if (!isBound(operation)) {
            return Optional.empty();
        }
        if (operation.eContainer() instanceof EntityType) {
            return Optional.of((Class) operation.eContainer());
        }
        if (operation.eContainer() instanceof TransferObjectType) {
           return Optional.of(((TransferObjectType) operation.eContainer()).getMappedEntity());
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> getDefaultConstructorReference(TransferObjectType clazz) {
        if (clazz.getRelations().size() == 1) {
            return Optional.of(clazz.getRelations().get(0).getName());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getDefaultConstructorAttribute(TransferObjectType clazz) {
        if (clazz.getAttributes().size() == 1) {
            return Optional.of(clazz.getAttributes().get(0).getName());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<? extends NamespaceElement> getType(TypeName elementName, boolean resolveDefaultTo) {
        return getExpressionModelAdapter().get(elementName);
    }

    @Override
    public Optional<String> getOperationReturnName(Operation operation) {
        if (operation.getOutput() == null || operation.getOutput().getName() == null) {
            return Optional.empty();
        } else {
            return Optional.of(operation.getOutput().getName());
        }
    }

    @Override
    public boolean isRequiredTransferAttribute(PrimitiveTypedElement attribute) {
        boolean result = false;
        if (attribute instanceof DataMember) {
            String defaultExpression = ((DataMember) attribute).getDefaultExpression();
            result = attribute.isRequired() && (defaultExpression == null || defaultExpression.isEmpty());
        }
        return result;
    }

    @Override
    public boolean isRequiredTransferRelation(ReferenceTypedElement relation) {
        boolean result = false;
        if (relation instanceof RelationFeature) {
            String defaultExpression = ((RelationFeature) relation).getDefaultExpression();
            result = relation.getLower() > 0 && (defaultExpression == null || defaultExpression.isEmpty());
        }
        return result;
    }

    @Override
    public String getPrimitiveQueryParameterName(PrimitiveTypedElement operationParameter) {
        return operationParameter.getInput().getName();
    }

    @Override
    public String getComplexQueryParameterName(ReferenceTypedElement operationParameter) {
        return operationParameter.getInput().getName();
    }

    @Override
    public Optional<? extends PrimitiveTypedElement> getPrimitiveQuery(NamespaceElement clazz, String queryName) {
        if (!(clazz instanceof TransferObjectType) || queryName == null || queryName.isEmpty()) {
            return Optional.empty();
        }
        return EsmUtils.getAllDataMembers((TransferObjectType) clazz).stream()
                       .filter(r -> r.isIsQuery() && queryName.equals(r.getName()))
                       .findAny();
    }

    @Override
    public Optional<? extends ReferenceTypedElement> getComplexQuery(NamespaceElement clazz, String queryName) {
        if (!(clazz instanceof TransferObjectType) || queryName == null || queryName.isEmpty()) {
            return Optional.empty();
        }
        return EsmUtils.getAllOneWayRelationMembers((TransferObjectType) clazz).stream()
                       .filter(r -> r.isIsQuery() && queryName.equals(r.getName()))
                       .findAny();
    }
}
