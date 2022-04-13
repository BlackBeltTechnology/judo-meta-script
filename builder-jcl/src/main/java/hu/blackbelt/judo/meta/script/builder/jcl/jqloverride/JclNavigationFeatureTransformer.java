package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.*;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer;
import hu.blackbelt.judo.meta.jcl.jcldsl.CallParameter;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclFeature;
import hu.blackbelt.judo.meta.jql.jqldsl.Feature;
import hu.blackbelt.judo.meta.script.ScriptExpressionReference;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildingContext;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAware;
import hu.blackbelt.judo.meta.script.operation.ComplexQueryCall;
import hu.blackbelt.judo.meta.script.operation.OperationCallParameter;
import hu.blackbelt.judo.meta.script.operation.util.builder.*;

import java.util.*;

import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.*;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptExpressionReferenceBuilder;

public class JclNavigationFeatureTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> extends JqlNavigationFeatureTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    private final JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder;

    public JclNavigationFeatureTransformer(JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U>  jqlTransformers, JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder) {
        super(jqlTransformers);
        this.scriptBuilder = scriptBuilder;
    }

    @Override
    protected boolean isExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context) {
        return (jqlFeature instanceof JclFeature) && (((JclFeature) jqlFeature).getCall() != null);
    }

    private Optional<OperationCallParameter> createParam(CallParameter param, JclScriptBuildingContext<OP> context, OP op) {
        return Optional.ofNullable(param).flatMap(p -> {
            List<OPP> operationParameters = scriptBuilder.getScriptModelAdapter().getOperationParameters(op);
            // TODO: It works for now, but proper validation will be needed in the future (JNG-3608)
            if (operationParameters.isEmpty() || param.getParam() == null) return Optional.empty();
            OPP firstParam = operationParameters.get(0);
            NE ne = scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam)
                    .orElseThrow(() -> new RuntimeException(String.format("Operation parameter type %s cannot be found", firstParam)));
            Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(ne);
            ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
            return Optional.of(createOperationCallParameter(assignable, firstParam));
        });
    }

    private Optional<OperationCallParameter> createQueryParam(CallParameter param, JclScriptBuildingContext<OP> context, RTE queryReference) {
        return Optional.ofNullable(param).flatMap(p -> {
            NE parameter = getModelAdapter().getReferenceParameterType(queryReference).orElseThrow(() -> new IllegalStateException("Query input type cannot be null"));
            // TODO: It works for now, but proper validation will be needed in the future (JNG-3608)
            Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(parameter);
            ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
            return Optional.of(createComplexQueryCallParameter(assignable, queryReference));
        });
    }

    @Override
    protected JqlFeatureTransformResult<C> transformExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context, Expression baseExpression, C navigationBase) {
        JclFeature jclFeature = (JclFeature) jqlFeature;
        if (jclFeature.getCall() != null) {
            if (navigationBase == null) {
                throw new IllegalArgumentException("Navigation base cannot be null");
            }
            TypeName subjectTypeName = getModelAdapter().buildTypeName(navigationBase).orElseThrow(() -> new IllegalArgumentException("Subject type name cannot be null"));
            JclScriptBuildingContext<OP> jclContext = (JclScriptBuildingContext<OP>) context;
            String jclFeatureName = jclFeature.getName();
            Optional<? extends OP> operationOpt = scriptBuilder.getScriptModelAdapter().getOperation(navigationBase, jclFeatureName);
            Optional<? extends PTE> primitiveQueryOpt = scriptBuilder.getScriptModelAdapter().getPrimitiveQuery(navigationBase, jclFeatureName);
            Optional<? extends RTE> complexQueryOpt = scriptBuilder.getScriptModelAdapter().getComplexQuery(navigationBase, jclFeatureName);
            Expression resultBaseExpression;
            C resultNavigationBase;
            if (operationOpt.isPresent()) {
                OP operation = operationOpt.get();
                resultNavigationBase = (C) scriptBuilder.getScriptModelAdapter().getOperationReturnType(operation).orElse(null);
                resultBaseExpression = getOperationExpression(baseExpression, jclFeature, subjectTypeName, jclContext, resultNavigationBase, operation);
            } else if (primitiveQueryOpt.isPresent()) {
                // TODO: Currently operation cannot return primitive type
                throw new UnsupportedOperationException(); // TODO
            } else if (complexQueryOpt.isPresent()) {
                RTE complexQuery = complexQueryOpt.get();
                // this might be not needed (?)
                context.setInputParameterType(getModelAdapter().getReferenceParameterType(complexQuery).orElseThrow());
                resultNavigationBase = getModelAdapter().getTarget(complexQuery);
                resultBaseExpression = getComplexQueryExpression(baseExpression, jclFeature, subjectTypeName, jclContext, resultNavigationBase, jclFeatureName, complexQuery);
            } else {
                throw new NoSuchElementException(String.format("Callable feature of %s (%s) cannot be found: %s",
                                                               getModelAdapter().getName(navigationBase).orElseThrow(),
                                                               getModelAdapter().getFqName(navigationBase), jclFeatureName));
            }
            return new JqlFeatureTransformResult<>(resultNavigationBase, resultBaseExpression);
        } else {
            return super.transformExtendedFeature(jqlFeature, context, baseExpression, navigationBase);
        }
    }

    private ComplexQueryCall getComplexQueryExpression(Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, JclScriptBuildingContext<OP> jclContext, C resultNavigationBase, String jclFeatureName, RTE complexQuery) {
        return newComplexQueryCallBuilder()
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace())
                .withQueryName(jclFeatureName)
                .withInput(createQueryParam(jclFeature.getCall(), jclContext, complexQuery).orElseThrow())
                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                .withTypeName(getModelAdapter().buildTypeName(resultNavigationBase).orElseThrow())
                .build();
    }

    private Expression getOperationExpression(Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, JclScriptBuildingContext<OP> jclContext, C resultNavigationBase, OP operation) {
        Expression resultBaseExpression;
        if (resultNavigationBase != null) { // Not void (has return type)
            if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound
                if (baseExpression == null) {
                    throw new IllegalArgumentException("No subject of operation call " + jclFeature);
                }
                if (JclScriptBuilder.isImmutable(baseExpression)) {
                    throw new IllegalArgumentException("Cannot call operation on immutable object");
                }
                resultBaseExpression = scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1
                        ? getSingleBoundOperationExpression(jclContext, baseExpression, jclFeature, subjectTypeName, resultNavigationBase, operation)
                        : getMultiBoundOperationExpression(jclContext, baseExpression, jclFeature, subjectTypeName, resultNavigationBase, operation);
            } else { // unbound
                resultBaseExpression = scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1
                        ? getSingleUnboundOperationExpression(jclContext, jclFeature, subjectTypeName, resultNavigationBase, operation)
                        : getMultiUnboundOperationExpression(jclContext, jclFeature, subjectTypeName, resultNavigationBase, operation);
            }
        } else { // void
            if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound void
                if (JclScriptBuilder.isImmutable(baseExpression)) {
                    throw new IllegalArgumentException("Cannot call operation on immutable object");
                }
                resultBaseExpression = getVoidBoundOperationExpression(jclContext, baseExpression, jclFeature, subjectTypeName, operation);
            } else { // unbound void
                resultBaseExpression = getVoidUnboundOperationExpression(jclContext, jclFeature, subjectTypeName, operation);
            }
        }
        return resultBaseExpression;
    }

    private Expression getVoidUnboundOperationExpression(JclScriptBuildingContext<OP> context, JclFeature jclFeature, TypeName subjectTypeName, OP operation) {
        UnboundVoidOperationCallBuilder builder = newUnboundVoidOperationCallBuilder()
                .withOperationName(jclFeature.getName())
                .withNamespace(subjectTypeName.getNamespace())
                .withName(subjectTypeName.getName());
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        return builder.build();
    }

    private Expression getVoidBoundOperationExpression(JclScriptBuildingContext<OP> context, Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, OP operation) {
        BoundVoidOperationCallBuilder builder = newBoundVoidOperationCallBuilder()
                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                .withOperationName(jclFeature.getName())
                .withNamespace(subjectTypeName.getNamespace())
                .withName(subjectTypeName.getName());
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        return builder.build();
    }

    private Expression getMultiUnboundOperationExpression(JclScriptBuildingContext<OP> context, JclFeature jclFeature, TypeName subjectTypeName, C resultNavigationBase, OP operation) {
        UnboundCollectionOperationCallBuilder builder = newUnboundCollectionOperationCallBuilder()
                .withOperationName(jclFeature.getName())
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace());
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
        return builder.build();
    }

    private Expression getSingleUnboundOperationExpression(JclScriptBuildingContext<OP> context, JclFeature jclFeature, TypeName subjectTypeName, C resultNavigationBase, OP operation) {
        UnboundObjectOperationCallBuilder builder = newUnboundObjectOperationCallBuilder()
                .withOperationName(jclFeature.getName())
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace());
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
        return builder.build();
    }

    private Expression getMultiBoundOperationExpression(JclScriptBuildingContext<OP> context, Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, C resultNavigationBase, OP operation) {
        BoundCollectionOperationCallBuilder builder = newBoundCollectionOperationCallBuilder()
                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                .withOperationName(jclFeature.getName())
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace());
        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        return builder.build();
    }

    private Expression getSingleBoundOperationExpression(JclScriptBuildingContext<OP> context, Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, C resultNavigationBase, OP operation) {
        BoundObjectOperationCallBuilder builder = newBoundObjectOperationCallBuilder()
                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                .withOperationName(jclFeature.getName())
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace());
        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
        createParam(jclFeature.getCall(), context, operation).ifPresent(builder::withInput);
        return builder.build();
    }

    @Override
    protected ReferenceExpression createReferenceSelector(RTE reference, String referenceName, ReferenceExpression referenceExpression) {
        if (referenceExpression instanceof ImmutableAware) {
            boolean immutable = ((ImmutableAware) referenceExpression).isImmutable();
            if (getModelAdapter().isCollectionReference(reference)) {
                if (referenceExpression instanceof CollectionExpression) {
                    return newImmutableAwareCollectionNavigationFromCollectionExpressionBuilder()
                            .withReferenceName(referenceName)
                            .withCollectionExpression((CollectionExpression) referenceExpression)
                            .withImmutable(immutable)
                            .build();
                } else if (referenceExpression instanceof ObjectExpression) {
                    return newImmutableAwareCollectionNavigationFromObjectExpressionBuilder()
                            .withImmutable(immutable)
                            .withReferenceName(referenceName)
                            .withObjectExpression((ObjectExpression) referenceExpression)
                            .build();
                } else {
                    throw new IllegalStateException("Reference expression must be object or collection");
                }
            } else {
                if (referenceExpression instanceof CollectionExpression) {
                    return newImmutableAwareObjectNavigationFromCollectionExpressionBuilder()
                            .withReferenceName(referenceName)
                            .withCollectionExpression((CollectionExpression) referenceExpression)
                            .withImmutable(immutable)
                            .build();
                } else if (referenceExpression instanceof ObjectExpression) {
                    return newImmutableAwareObjectNavigationExpressionBuilder()
                            .withReferenceName(referenceName)
                            .withObjectExpression((ObjectExpression) referenceExpression)
                            .withImmutable(immutable)
                            .build();
                } else {
                    throw new IllegalStateException("Reference expression must be object or collection");
                }
            }
            
        } else {
            return super.createReferenceSelector(reference, referenceName, referenceExpression);
        }
    }
    
    private OperationCallParameter createOperationCallParameter(ScriptExpressionReference assignable, OPP param) {
        return newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(scriptBuilder.getScriptModelAdapter().getParameterLowerBound(param))
                .withUpperBound(scriptBuilder.getScriptModelAdapter().getParameterUpperBound(param))
                .withName(scriptBuilder.getScriptModelAdapter().getOperationParameterName(param))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter()
                                .getExpressionModelAdapter()
                                .buildTypeName(scriptBuilder.getScriptModelAdapter().getOperationParameterType(param).get())
                                .get())
                .build();
    }

    private OperationCallParameter createComplexQueryCallParameter(ScriptExpressionReference assignable, RTE query) {
        return newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(scriptBuilder.getScriptModelAdapter().getQueryParameterLowerBound(query))
                .withUpperBound(scriptBuilder.getScriptModelAdapter().getQueryParameterUpperBound(query))
                .withName(scriptBuilder.getScriptModelAdapter().getComplexQueryParameterName(query))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter()
                                .getExpressionModelAdapter()
                                .buildTypeName(getModelAdapter().getReferenceParameterType(query).get())
                                .get())
                .build();
    }
}
