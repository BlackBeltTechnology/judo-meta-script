package hu.blackbelt.judo.meta.script.adapters;

import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import org.eclipse.emf.ecore.*;

import java.util.Optional;

public class AsmScriptModelAdapter implements ScriptModelAdapter<EClassifier, EDataType, EAttribute, EEnum, EClass, EReference, EClassifier, Measure, Unit, EOperation> {

    private AsmModelAdapter asmModelAdapter;

    public AsmScriptModelAdapter(AsmModelAdapter asmModelAdapter) {
        this.asmModelAdapter = asmModelAdapter;
    }

    @Override
    public ModelAdapter<EClassifier, EDataType, EAttribute, EEnum, EClass, EReference, EClassifier, Measure, Unit> getExpressionModelAdapter() {
        return asmModelAdapter;
    }

    @Override
    public Optional<? extends EOperation> getOperation(EClassifier clazz, String operationName) {
        return Optional.empty();
    }

    @Override
    public Optional<? extends EClassifier> getOperationReturnType(EOperation operation) {
        return Optional.empty();
    }

    @Override
    public Optional<? extends EClassifier> getOperationParameterType(EOperation operation) {
        return Optional.empty();
    }
}
