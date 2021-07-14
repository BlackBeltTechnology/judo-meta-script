package hu.blackbelt.judo.meta.script.adapters.esm;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import hu.blackbelt.judo.meta.esm.namespace.NamedElement;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.Operation;
import hu.blackbelt.judo.meta.esm.operation.OperationType;
import hu.blackbelt.judo.meta.esm.operation.Parameter;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.DataMember;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.PrimitiveTypedElement;
import hu.blackbelt.judo.meta.esm.structure.ReferenceTypedElement;
import hu.blackbelt.judo.meta.esm.structure.RelationFeature;
import hu.blackbelt.judo.meta.esm.structure.Sequence;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.type.EnumerationType;
import hu.blackbelt.judo.meta.esm.type.Primitive;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;

public class EsmScriptModelAdapter implements
		ScriptModelAdapter<NamedElement, NamespaceElement, Primitive, EnumerationType, Class, PrimitiveTypedElement, ReferenceTypedElement, TransferObjectType, PrimitiveTypedElement, ReferenceTypedElement, Sequence, hu.blackbelt.judo.meta.esm.measure.Measure, hu.blackbelt.judo.meta.esm.measure.Unit, Operation, Parameter> {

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
		return ((TransferObjectType) clazz).getOperations().stream()
				.filter(operation -> operationName.equals(operation.getName())).findAny();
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
			boolean emptyDefault = ((DataMember) attribute).getDefaultExpression() == null
					|| ((DataMember) attribute).getDefaultExpression().isEmpty()
							&& !esmModelAdapter.isString(attribute.getDataType());
			result = attribute.isRequired() && emptyDefault;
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
