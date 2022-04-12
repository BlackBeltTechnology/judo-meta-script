package hu.blackbelt.judo.meta.script.adapters;

import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;

import java.util.List;
import java.util.Optional;

public interface ScriptModelAdapter<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> {

    ModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getExpressionModelAdapter();

    Optional<? extends PTE> getPrimitiveQuery(NE clazz, String queryName);

    Optional<? extends RTE> getComplexQuery(NE clazz, String queryName);

    Optional<? extends OP> getOperation(NE clazz, String operationName);

    Optional<? extends NE> getOperationReturnType(OP operation);

    List<OPP> getOperationParameters(OP operation);

    Optional<? extends NE> getOperationParameterType(OPP operationParameter);

    String getOperationParameterName(OPP operationParameter);

    String getPrimitiveQueryParameterName(PTE operationParameter);

    String getComplexQueryParameterName(RTE operationParameter);

    int getParameterLowerBound(OPP parameter);

    int getParameterUpperBound(OPP parameter);

    int getQueryParameterLowerBound(RTE parameter);

    int getQueryParameterUpperBound(RTE parameter);

    boolean isImmutableParameter(OPP parameter);

    boolean isContainment(RTE reference);

    int getLowerBound(OP operation);

    int getUpperBound(OP operation);

    boolean isBound(OP operation);

    Optional<C> getOperationThisType(OP operation);

    Optional<String> getDefaultConstructorReference(TO clazz);

    Optional<String> getDefaultConstructorAttribute(TO clazz);

    Optional<? extends NE> getType(TypeName elementName, boolean resolveDefaultTransferObject);

    Optional<String> getOperationReturnName(OP operation);
    
    boolean isRequiredTransferAttribute(TA attribute);
        
    boolean isRequiredTransferRelation(TR relation);

}
