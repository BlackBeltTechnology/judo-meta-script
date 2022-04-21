package hu.blackbelt.judo.meta.script.adapters.esm;

import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.Parameter;
import hu.blackbelt.judo.meta.esm.runtime.EsmUtils;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.Primitive;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
    public Optional<? extends PrimitiveTypedElement> getPrimitiveQuery(NamespaceElement clazz, String queryName) {
        return !(clazz instanceof TransferObjectType) || queryName == null || queryName.isEmpty()
                ? Optional.empty()
                : EsmUtils.getAllDataMembers((TransferObjectType) clazz).stream()
                          .filter(r -> r.isIsQuery() && queryName.equals(r.getName()))
                          .findAny();
    }

    @Override
    public Optional<? extends ReferenceTypedElement> getComplexQuery(NamespaceElement clazz, String queryName) {
        return !(clazz instanceof TransferObjectType) || queryName == null || queryName.isEmpty()
                ? Optional.empty()
                : EsmUtils.getAllOneWayRelationMembers((TransferObjectType) clazz).stream()
                          .filter(r -> r.isIsQuery() && queryName.equals(r.getName()))
                          .findAny();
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
    public String getPrimitiveQueryParameterName(PrimitiveTypedElement operationParameter) {
        return operationParameter.getInput().getName();
    }

    @Override
    public String getComplexQueryParameterName(ReferenceTypedElement operationParameter) {
        return operationParameter.getInput().getName();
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
    public int getQueryParameterLowerBound(ReferenceTypedElement parameter) {
        return parameter.getLower();
    }

    @Override
    public int getQueryParameterUpperBound(ReferenceTypedElement parameter) {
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
        return OperationType.INSTANCE.equals(operation.getOperationType())
               && (operation.eContainer() instanceof EntityType);
    }

    @Override
    public Optional<Class> getOperationThisType(Operation operation) {
        return isBound(operation) ? Optional.of((Class) operation.eContainer()) : null;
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
            result = relation.getLower() > 0 && (((RelationFeature) relation).getDefaultExpression() == null
                                                 || ((RelationFeature) relation).getDefaultExpression().isEmpty());
        }
        return result;
    }

}
