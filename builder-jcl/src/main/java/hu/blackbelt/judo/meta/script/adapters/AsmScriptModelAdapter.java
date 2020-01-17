package hu.blackbelt.judo.meta.script.adapters;

import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;

public class AsmScriptModelAdapter implements ScriptModelAdapter<EClassifier, EDataType, EAttribute, EEnum, EClass, EClass, EReference, EClassifier, Measure, Unit, EOperation, EParameter> {

    private AsmModelAdapter asmModelAdapter;

    public AsmScriptModelAdapter(AsmModelAdapter asmModelAdapter) {
        this.asmModelAdapter = asmModelAdapter;
    }

    @Override
    public ModelAdapter<EClassifier, EDataType, EAttribute, EEnum, EClass, EClass, EReference, EClassifier, Measure, Unit> getExpressionModelAdapter() {
        return asmModelAdapter;
    }

    @Override
    public Optional<? extends EOperation> getUnboundOperation(TypeName typeName) {
        TypeName unboundServicesTypeName = newTypeNameBuilder().withNamespace(typeName.getNamespace()).withName("__UnboundServices").build();
        Optional<? extends EClassifier> eClassifier = asmModelAdapter.get(unboundServicesTypeName);
        if (eClassifier.isPresent()) {
            return getOperation(eClassifier.get(), typeName.getName());
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Optional<? extends EOperation> getOperation(EClassifier clazz, String operationName) {
        return ((EClass)clazz).getEOperations().stream().filter(op -> operationName.equals(op.getName())).findAny();
    }

    @Override
    public Optional<? extends EClassifier> getOperationReturnType(EOperation operation) {
        return Optional.of((EClass) operation.getEType());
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
    public boolean isManyParameter(EParameter operationParameter) {
        return operationParameter.isMany();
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
    public boolean isMany(EOperation operation) {
        return operation.isMany();
    }

}
