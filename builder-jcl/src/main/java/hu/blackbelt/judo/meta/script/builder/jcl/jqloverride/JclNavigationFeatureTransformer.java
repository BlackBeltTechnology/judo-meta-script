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
import hu.blackbelt.judo.meta.script.operation.OperationCallParameter;
import hu.blackbelt.judo.meta.script.operation.util.builder.*;

import java.util.List;
import java.util.Optional;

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

    @Override
    protected JqlFeatureTransformResult<C> transformExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context, Expression baseExpression, C navigationBase) {
        JclFeature jclFeature = (JclFeature) jqlFeature;
        if (jclFeature.getCall() != null) {
            TypeName subjectTypeName = getSubjectTypeName(navigationBase);
            // TODO: if operation cannot be found, check for queries
            Optional<? extends OP> operationOpt = scriptBuilder.getScriptModelAdapter().getOperation(navigationBase, jclFeature.getName());
//            Optional<? extends RTE> complexQueryOpt = scriptBuilder.getScriptModelAdapter().getComplexQuery(navigationBase, jclFeature.getName());
            OP operation = operationOpt
                    .orElseThrow(() -> new IllegalArgumentException(
                            String.format("Unknown operation %s in type %s",
                                          jclFeature.getName(), getModelAdapter().getFqName(navigationBase))));
            C resultNavigationBase = (C) scriptBuilder.getScriptModelAdapter().getOperationReturnType(operation).orElse(null);
            Expression resultBaseExpression;
            if (resultNavigationBase != null) { // Not void (has return type)
                if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound
                    if (baseExpression == null) {
                        throw new IllegalArgumentException("No subject of operation call " + jclFeature);
                    }
                    if (JclScriptBuilder.isImmutable(baseExpression)) {
                        throw new IllegalArgumentException("Cannot call operation on immutable object");
                    }
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1) { // single
                        BoundObjectOperationCallBuilder builder = newBoundObjectOperationCallBuilder()
                                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                                .withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    } else { // multi
                        BoundCollectionOperationCallBuilder builder = newBoundCollectionOperationCallBuilder()
                                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                                .withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    }
                } else { // unbound
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(operation) == 1) { // single
                        UnboundObjectOperationCallBuilder builder = newUnboundObjectOperationCallBuilder()
                                .withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    } else { // multi
                        UnboundCollectionOperationCallBuilder builder = newUnboundCollectionOperationCallBuilder()
                                .withOperationName(jclFeature.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(operation).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    }
                }
            } else { // void
                if (scriptBuilder.getScriptModelAdapter().isBound(operation)) { // bound void
                    if (JclScriptBuilder.isImmutable(baseExpression)) {
                        throw new IllegalArgumentException("Cannot call operation on immutable object");
                    }
                    BoundVoidOperationCallBuilder builder = newBoundVoidOperationCallBuilder()
                            .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                            .withOperationName(jclFeature.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                } else { // unbound void
                    UnboundVoidOperationCallBuilder builder = newUnboundVoidOperationCallBuilder()
                            .withOperationName(jclFeature.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclFeature.getCall(), (JclScriptBuildingContext<OP>) context, operation).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                }
            }
            return new JqlFeatureTransformResult<>(resultNavigationBase, resultBaseExpression);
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
    
    private OperationCallParameter createOperationCallParameter(ScriptExpressionReference assignable, OPP firstParam) {
        return newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(scriptBuilder.getScriptModelAdapter().getParameterLowerBound(firstParam))
                .withUpperBound(scriptBuilder.getScriptModelAdapter().getParameterUpperBound(firstParam))
                .withName(scriptBuilder.getScriptModelAdapter().getOperationParameterName(firstParam))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter()
                                .getExpressionModelAdapter()
                                .buildTypeName(scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam).get())
                                .get())
                .build();
    }

    private TypeName getSubjectTypeName(C navigationBase) {
        TypeName subjectTypeName = null;
        if (navigationBase != null) {
            subjectTypeName = getModelAdapter().buildTypeName(navigationBase).get();
        }
        return subjectTypeName;
    }
}
