package hu.blackbelt.judo.meta.script.adapters.asm;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.EReference;

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;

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
        if (!(clazz instanceof EClass) || queryName == null | queryName.isEmpty()) {
            return Optional.empty();
        }

        return ((EClass) clazz).getEAllAttributes().stream()
                .filter(a -> queryName.equals(a.getName()) &&
                             /* this might be a bit overkill */
                             AsmUtils.getExtensionAnnotationCustomValue(a, "expression", "getter.parameter", false).isPresent())
                .findAny();
    }

    @Override
    public Optional<? extends EReference> getComplexQuery(EClassifier clazz, String queryName) {
        if (!(clazz instanceof EClass) || queryName == null | queryName.isEmpty()) {
            return Optional.empty();
        }

        return ((EClass) clazz).getEAllReferences().stream()
                .filter(a -> queryName.equals(a.getName()) &&
                             /* this might be a bit overkill */
                             AsmUtils.getExtensionAnnotationCustomValue(a, "expression", "getter.parameter", false).isPresent())
                .findAny();
    }

    @Override
    public Optional<? extends EOperation> getOperation(EClassifier clazz, String operationName) {
        return ((EClass)clazz).getEOperations().stream().filter(op -> operationName.equals(op.getName())).findAny();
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
    public int getQueryParameterLowerBound(EReference parameter) {
        return parameter.getLowerBound();
    }

    @Override
    public int getQueryParameterUpperBound(EReference parameter) {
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
        if (clazz.getEAllAttributes().size() ==1) {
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
