package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationTransformer;
import hu.blackbelt.judo.meta.jcl.jcldsl.CallParameter;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclFeature;
import hu.blackbelt.judo.meta.jcl.jcldsl.OperationCall;
import hu.blackbelt.judo.meta.jql.jqldsl.Feature;
import hu.blackbelt.judo.meta.jql.jqldsl.NavigationExpression;
import hu.blackbelt.judo.meta.script.Assignable;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.operation.OperationCallParameter;
import hu.blackbelt.judo.meta.script.operation.util.builder.*;

import javax.swing.text.html.Option;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptExpressionReferenceBuilder;

public class JclNavigationTransformer<NE, P extends NE, PTE, E extends P, C extends NE, AP extends NE, RTE, S, M, U, OP, OPP> extends JqlNavigationTransformer<NE, P, PTE, E, C, AP, RTE, S, M, U> {


    private final JclScriptBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> scriptBuilder;

    public JclNavigationTransformer(JqlTransformers jqlTransformers, JclScriptBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> scriptBuilder) {
        super(jqlTransformers);
        this.scriptBuilder = scriptBuilder;
    }

    @Override
    public Expression doTransform(NavigationExpression jqlExpression, ExpressionBuildingVariableResolver context) {
        return super.doTransform(jqlExpression, context);
    }

    @Override
    protected boolean isExtendedFeaturePresent(NavigationExpression jqlExpression, Feature jqlFeature, ExpressionBuildingVariableResolver context) {
        return jqlFeature instanceof JclFeature && ((JclFeature)jqlFeature).getCall() != null;
    }

    private Optional<Assignable> createParam(OperationCall call, ExpressionBuildingVariableResolver context) {
        CallParameter param = call.getParam();
        if (param != null) {
            Assignable assignable = scriptBuilder.createAssignable(param.getParam(), context);
            return Optional.of(assignable);
        } else {
            return Optional.empty();
        }
    }

    @Override
    protected JqlFeatureTransformResult transformExtendedFeature(NavigationExpression jqlExpression, ExpressionBuildingVariableResolver context, Expression baseExpression, C navigationBase, Feature jqlFeature) {
        JclFeature jclFeature = (JclFeature) jqlFeature;
        if (jclFeature.getCall() != null) {
            TypeName subjectTypeName = getSubjectTypeName(jqlExpression, navigationBase);
            OperationCall jclCall = jclFeature.getCall();
            OP op = scriptBuilder.getScriptModelAdapter().getOperation(navigationBase, jclCall.getName()).orElseThrow(() -> new IllegalArgumentException(String.format("Unknown operation %s in type %s", jclCall.getName(), navigationBase)));
            C resultNavigationBase = (C) scriptBuilder.getScriptModelAdapter().getOperationReturnType(op).orElse(null);
            Expression resultBaseExpression = null;
            if (resultNavigationBase != null) {
                if (scriptBuilder.getScriptModelAdapter().isBound(op)) {
                    if (baseExpression == null) {
                        throw new IllegalArgumentException("No subject of operation call " + jclCall);
                    }
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(op) == 1) {
                        BoundObjectOperationCallBuilder builder = newBoundObjectOperationCallBuilder();
                        builder.withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build());
                        builder.withOperationName(jclCall.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(op).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().getTypeName(resultNavigationBase).ifPresent(builder::withTypeName);                        createParam(jclCall, context).map(assignable -> {
                            OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                            return createOperationCallParameter(assignable, firstParam);
                        }).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    } else {
                        BoundCollectionOperationCallBuilder builder = newBoundCollectionOperationCallBuilder();
                        builder.withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build());
                        builder.withOperationName(jclCall.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(op).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().getTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        createParam(jclCall, context).map(assignable -> {
                            OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                            return createOperationCallParameter(assignable, firstParam);
                        }).ifPresent(builder::withInput);
                        resultBaseExpression = builder.build();
                    }
                } else {
                    if (scriptBuilder.getScriptModelAdapter().getUpperBound(op) == 1) {
                        UnboundObjectOperationCallBuilder builder = newUnboundObjectOperationCallBuilder();
                        builder.withOperationName(jclCall.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclCall, context).map(assignable -> {
                            OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                            return createOperationCallParameter(assignable, firstParam);
                        }).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(op).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().getTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    } else {
                        UnboundCollectionOperationCallBuilder builder = newUnboundCollectionOperationCallBuilder();
                        builder.withOperationName(jclCall.getName())
                                .withName(subjectTypeName.getName())
                                .withNamespace(subjectTypeName.getNamespace());
                        createParam(jclCall, context).map(assignable -> {
                            OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                            return createOperationCallParameter(assignable, firstParam);
                        }).ifPresent(builder::withInput);
                        scriptBuilder.getScriptModelAdapter().getOperationReturnName(op).ifPresent(builder::withOutputName);
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().getTypeName(resultNavigationBase).ifPresent(builder::withTypeName);
                        resultBaseExpression = builder.build();
                    }
                }
            } else {
                if (scriptBuilder.getScriptModelAdapter().isBound(op)) {
                    BoundVoidOperationCallBuilder builder = newBoundVoidOperationCallBuilder();
                    builder
                            .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                            .withOperationName(jclCall.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclCall, context).map(assignable -> {
                        OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                        return createOperationCallParameter(assignable, firstParam);
                    }).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                } else {
                    UnboundVoidOperationCallBuilder builder = newUnboundVoidOperationCallBuilder();
                    builder
                            .withOperationName(jclCall.getName())
                            .withNamespace(subjectTypeName.getNamespace())
                            .withName(subjectTypeName.getName());
                    createParam(jclCall, context).map(assignable -> {
                        OPP firstParam = scriptBuilder.getScriptModelAdapter().getOperationParameters(op).get(0);
                        return createOperationCallParameter(assignable, firstParam);
                    }).ifPresent(builder::withInput);
                    resultBaseExpression = builder.build();
                }
            }
            return new JqlFeatureTransformResult<C>(resultNavigationBase, resultBaseExpression);
        } else {
            return super.transformExtendedFeature(jqlExpression, context, baseExpression, navigationBase, jqlFeature);
        }
    }

    private OperationCallParameter createOperationCallParameter(Assignable assignable, OPP firstParam) {
        OperationCallParameter operationCallParameter = newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(scriptBuilder.getScriptModelAdapter().getParameterLowerBound(firstParam))
                .withUpperBound(scriptBuilder.getScriptModelAdapter().getParameterUpperBound(firstParam))
                .withName(scriptBuilder.getScriptModelAdapter().getOperationParameterName(firstParam))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().getTypeName(
                                scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam).get()).get()).build();
        return operationCallParameter;
    }

    private TypeName getSubjectTypeName(NavigationExpression jqlExpression, C navigationBase) {
        TypeName subjectTypeName;
        if (navigationBase != null) {
            subjectTypeName = getModelAdapter().getTypeName(navigationBase).get();
        } else {
            subjectTypeName = newTypeNameBuilder()
                    .withName(jqlExpression.getBase().getName())
                    .withNamespace(String.join("::", jqlExpression.getBase().getNamespaceElements()))
                    .build();
        }
        return subjectTypeName;
    }
}
