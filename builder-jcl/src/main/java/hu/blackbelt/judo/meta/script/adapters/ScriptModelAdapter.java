package hu.blackbelt.judo.meta.script.adapters;

import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;

import java.util.Optional;

public interface ScriptModelAdapter<NE, P extends NE, PTE, E extends P, C extends NE, AP extends NE, RTE, S, M, U, OP> {

    ModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U> getExpressionModelAdapter();

    Optional<? extends OP> getUnboundOperation(TypeName typeName);

    Optional<? extends OP> getOperation(NE clazz, String operationName);

    Optional<? extends NE> getOperationReturnType(OP operation);

    Optional<? extends NE> getOperationParameterType(OP operation);

    boolean isMany(OP operation);

}
