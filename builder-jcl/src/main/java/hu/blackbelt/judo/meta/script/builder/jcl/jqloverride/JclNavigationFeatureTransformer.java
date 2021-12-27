package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.ObjectExpression;
import hu.blackbelt.judo.meta.expression.ReferenceExpression;
import hu.blackbelt.judo.meta.expression.TypeName;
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
import hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders;
import hu.blackbelt.judo.meta.script.operation.OperationCallParameter;
import hu.blackbelt.judo.meta.script.operation.util.builder.BoundCollectionOperationCallBuilder;
import hu.blackbelt.judo.meta.script.operation.util.builder.BoundObjectOperationCallBuilder;
import hu.blackbelt.judo.meta.script.operation.util.builder.BoundVoidOperationCallBuilder;
import hu.blackbelt.judo.meta.script.operation.util.builder.UnboundCollectionOperationCallBuilder;
import hu.blackbelt.judo.meta.script.operation.util.builder.UnboundObjectOperationCallBuilder;
import hu.blackbelt.judo.meta.script.operation.util.builder.UnboundVoidOperationCallBuilder;

import java.util.Collection;
import java.util.Iterator;
import java.util.Optional;

import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newBoundCollectionOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newBoundObjectOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newBoundVoidOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newOperationCallParameterBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newUnboundCollectionOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newUnboundObjectOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.newUnboundVoidOperationCallBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptExpressionReferenceBuilder;

public class JclNavigationFeatureTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> extends JqlNavigationFeatureTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    private final JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder;

    public JclNavigationFeatureTransformer(JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U>  jqlTransformers, JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder) {
        super(jqlTransformers);
        this.scriptBuilder = scriptBuilder;
    }

    @Override
    protected boolean isExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context) {
        return jqlFeature instanceof JclFeature && ((JclFeature)jqlFeature).isCall();
    }

    private Optional<OperationCallParameter> createParam(CallParameter param, JclScriptBuildingContext<OP> context, OP op) {
        return Optional.ofNullable(param).map( p -> {
            OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
            NE ne = scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam).get();
            Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(ne);
            ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
            return createOperationCallParameter(assignable, firstParam);
        });
    }

    @Override
    protected JqlFeatureTransformResult<C> transformExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context, Expression baseExpression, C navigationBase) {
        JclFeature jclFeature = (JclFeature) jqlFeature;
        if (jclFeature.isCall()) {
            TypeName subjectTypeName = getSubjectTypeName(navigationBase);
            OP operation = null;
            Optional<? extends OP> optOperation = scriptBuilder.getScriptModelAdapter()
                    .getOperation(navigationBase, jclFeature.getName());
            if (optOperation.isPresent()) {
                operation = optOperation.get();
            } else {
                Collection<? extends C> superTypes = getModelAdapter().getSuperTypes(navigationBase);
                Iterator<? extends C> ite = superTypes.iterator();
                while (operation == null && ite.hasNext()) {
                    optOperation = scriptBuilder.getScriptModelAdapter().getOperation(ite.next(), jclFeature.getName());
                    if (optOperation.isPresent()) {
                        operation = optOperation.get();
                    }
                }
            }
            if (operation == null) {
                throw new IllegalArgumentException(String.format("Operation %s of type %s is unknown",
                                                                 jclFeature.getName(),
                                                                 getModelAdapter().getName(navigationBase).orElseGet(navigationBase::toString)));
            }
            C resultNavigationBase = (C) scriptBuilder.getScriptModelAdapter().getOperationReturnType(operation).orElse(null);
            Expression resultBaseExpression = null;
            if (resultNavigationBase != null) { // Not void
                if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound
                    if (baseExpression == null) {
                        throw new IllegalArgumentException("No subject of operation call " + jclFeature);
                    }
                    if (JclScriptBuilder.isImmutable(baseExpression)) {
                        throw new IllegalArgumentException("Cannot call operation on immutable object");
                    }
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1) { // single
                        BoundObjectOperationCallBuilder builder = newBoundObjectOperationCallBuilder();
                        builder.withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build());
                        builder.withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    } else { // multi
                        BoundCollectionOperationCallBuilder builder = newBoundCollectionOperationCallBuilder();
                        builder.withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build());
                        builder.withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    }
                } else { // unbound
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1) {
                        UnboundObjectOperationCallBuilder builder = newUnboundObjectOperationCallBuilder();
                        builder.withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    } else {
                        UnboundCollectionOperationCallBuilder builder = newUnboundCollectionOperationCallBuilder();
                        builder.withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    }
                }
            } else { // void
                if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound void
                    BoundVoidOperationCallBuilder builder = newBoundVoidOperationCallBuilder();
                    if (JclScriptBuilder.isImmutable(baseExpression)) {
                        throw new IllegalArgumentException("Cannot call operation on immutable object");
                    }
                    builder
                            .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                            .withOperationName(jclFeature.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                } else { // unbound void
                    UnboundVoidOperationCallBuilder builder = newUnboundVoidOperationCallBuilder();
                    builder
                            .withOperationName(jclFeature.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclFeature.getParam(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                }
            }
            return new JqlFeatureTransformResult<C>(resultNavigationBase, resultBaseExpression);
        } else {
            return super.transformExtendedFeature(jqlFeature, context, baseExpression, navigationBase);
        }
    }

    @Override
    protected ReferenceExpression createReferenceSelector(RTE reference, String referenceName, ReferenceExpression referenceExpression) {
        if (referenceExpression instanceof ImmutableAware) {
            boolean immutable = ((ImmutableAware) referenceExpression).isImmutable();
            if (getModelAdapter().isCollectionReference(reference)) {
                if (referenceExpression instanceof CollectionExpression) {
                    return ImmutableBuilders.newImmutableAwareCollectionNavigationFromCollectionExpressionBuilder().withReferenceName(referenceName)
                            .withCollectionExpression((CollectionExpression) referenceExpression)
                            .withImmutable(immutable)
                            .build();
                } else if (referenceExpression instanceof ObjectExpression) {
                    return ImmutableBuilders.newImmutableAwareCollectionNavigationFromObjectExpressionBuilder().withImmutable(immutable).withReferenceName(referenceName)
                            .withObjectExpression((ObjectExpression) referenceExpression).build();
                } else {
                    throw new IllegalStateException("Reference expression must be object or collection");
                }
            } else {
                if (referenceExpression instanceof CollectionExpression) {
                    return ImmutableBuilders.newImmutableAwareObjectNavigationFromCollectionExpressionBuilder()
                            .withReferenceName(referenceName)
                            .withCollectionExpression((CollectionExpression) referenceExpression)
                            .withImmutable(immutable)
                            .build();
                } else if (referenceExpression instanceof ObjectExpression) {
                    return ImmutableBuilders.newImmutableAwareObjectNavigationExpressionBuilder()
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
    
    private OperationCallParameter createOperationCallParameter(ScriptExpressionReference assignable, OPP firstParam) {
        OperationCallParameter operationCallParameter = newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(scriptBuilder.getScriptModelAdapter().getParameterLowerBound(firstParam))
                .withUpperBound(scriptBuilder.getScriptModelAdapter().getParameterUpperBound(firstParam))
                .withName(scriptBuilder.getScriptModelAdapter().getOperationParameterName(firstParam))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(
                                scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam).get()).get()).build();
        return operationCallParameter;
    }

    private TypeName getSubjectTypeName(C navigationBase) {
        TypeName subjectTypeName = null;
        if (navigationBase != null) {
            subjectTypeName = getModelAdapter().buildTypeName(navigationBase).get();
        }
        return subjectTypeName;
    }
}
