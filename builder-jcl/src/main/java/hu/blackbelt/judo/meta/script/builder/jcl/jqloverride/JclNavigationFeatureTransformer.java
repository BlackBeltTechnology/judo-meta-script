package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

/*-
 * #%L
 * JUDO :: Script :: Model :: JCL builder
 * %%
 * Copyright (C) 2018 - 2022 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 * 
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 * 
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.expression.*;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer;
import hu.blackbelt.judo.meta.expression.collection.ImmutableCollection;
import hu.blackbelt.judo.meta.jcl.jcldsl.CallParameter;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclFeature;
import hu.blackbelt.judo.meta.jql.jqldsl.Feature;
import hu.blackbelt.judo.meta.script.ScriptExpressionReference;
import hu.blackbelt.judo.meta.script.TypeReference;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildingContext;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAware;
import hu.blackbelt.judo.meta.script.operation.OperationCallParameter;
import hu.blackbelt.judo.meta.script.operation.util.builder.*;
import hu.blackbelt.judo.meta.script.query.ComplexQueryCall;
import hu.blackbelt.judo.meta.script.query.PrimitiveQueryCall;
import hu.blackbelt.judo.meta.script.query.util.builder.TimestampQueryCallBuilder;

import java.util.*;

import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.*;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.query.util.builder.QueryBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptExpressionReferenceBuilder;

public class JclNavigationFeatureTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> extends JqlNavigationFeatureTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    private final JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder;

    public static final String UNKNOWN_NAVIGATION_BASE = "Navigation base cannot be null";
    public static final String EMPTY_QUERY_INPUT = "Query input parameter cannot be empty";

    public static final String UNKNOWN_CALLABLE_FEATURE_FORMAT = "Callable feature of %s cannot be found: %s";
    public static final String UNSUPPORTED_STATIC_QUERY_CALL_FORMAT = "Static parameterized query calls are only supported on unmapped transferobjects: %s#%s(...)";
    public static final String UNSUPPORTED_PRIMITIVE_QUERY_CALL_FORMAT = "Primitive query call's return type is not supported: %s";

    public JclNavigationFeatureTransformer(JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlTransformers, JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptBuilder) {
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
            if (operationParameters.isEmpty() || param.getParam() == null) {
                return Optional.empty();
            }
            OPP firstParam = operationParameters.get(0);
            NE ne = scriptBuilder.getScriptModelAdapter().getOperationParameterType(firstParam)
                                 .orElseThrow(() -> new RuntimeException(String.format("Operation parameter type %s cannot be found", firstParam)));
            Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(ne);
            ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
            return Optional.of(createOperationCallParameter(assignable, firstParam));
        });
    }

    private OperationCallParameter createComplexQueryParam(CallParameter param, JclScriptBuildingContext<OP> context, RTE queryReference) {
        if (param == null || param.getParam() == null) {
            context.addError(EMPTY_QUERY_INPUT, param);
            return null;
        }
        NE parameter = getModelAdapter().getTransferRelationParameterType((TR) queryReference).orElseThrow(() -> new IllegalStateException("Query input type cannot be null"));
        Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(parameter);
        ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
        return createComplexQueryCallParameter(assignable, queryReference);
    }

    private OperationCallParameter createPrimitiveQueryParam(CallParameter param, JclScriptBuildingContext<OP> context, PTE queryAttribute) {
        if (param == null || param.getParam() == null) {
            context.addError(EMPTY_QUERY_INPUT, param);
            return null;
        }
        NE parameter = getModelAdapter().getTransferAttributeParameterType((TA) queryAttribute).orElseThrow(() -> new IllegalStateException("Query input type cannot be null"));
        Optional<TypeName> operationTypeName = scriptBuilder.getScriptModelAdapter().getExpressionModelAdapter().buildTypeName(parameter);
        ScriptExpressionReference assignable = scriptBuilder.createAssignable(param.getParam(), context, operationTypeName);
        return createPrimitiveQueryCallParameter(assignable, queryAttribute);
    }

    @Override
    protected JqlFeatureTransformResult<C> transformExtendedFeature(Feature jqlFeature, ExpressionBuildingVariableResolver context, Expression baseExpression, C navigationBase) {
        JclFeature jclFeature = (JclFeature) jqlFeature;
        JclScriptBuildingContext<OP> jclContext = (JclScriptBuildingContext<OP>) context;
        if (jclFeature.getCall() != null) {
            if (navigationBase == null) {
                jclContext.addError(UNKNOWN_NAVIGATION_BASE, jqlFeature);
                return null;
            }
            TypeName subjectTypeName = getModelAdapter().buildTypeName(navigationBase).orElseThrow(() -> new IllegalArgumentException("Subject type name cannot be null"));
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
                resultNavigationBase = null;
                resultBaseExpression = getPrimitiveQueryExpression(baseExpression, jclFeature, subjectTypeName, jclContext, primitiveQueryOpt.get());
            } else if (complexQueryOpt.isPresent()) {
                RTE complexQuery = complexQueryOpt.get();
                resultNavigationBase = getModelAdapter().getTarget(complexQuery);
                resultBaseExpression = getComplexQueryExpression(baseExpression, jclFeature, subjectTypeName, jclContext, resultNavigationBase, complexQuery);
            } else {
                jclContext.addError(String.format(UNKNOWN_CALLABLE_FEATURE_FORMAT,
                                                  getModelAdapter().getFqName(navigationBase),
                                                  jclFeatureName),
                                    jclFeature);
                return null;
            }
            return new JqlFeatureTransformResult<>(resultNavigationBase, resultBaseExpression);
        } else {
            return super.transformExtendedFeature(jqlFeature, context, baseExpression, navigationBase);
        }
    }

    private ComplexQueryCall getComplexQueryExpression(Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, JclScriptBuildingContext<OP> jclContext, C resultNavigationBase, RTE complexQuery) {
        return newComplexQueryCallBuilder()
                .withName(subjectTypeName.getName())
                .withNamespace(subjectTypeName.getNamespace())
                .withQueryName(jclFeature.getName())
                .withInput(createComplexQueryParam(jclFeature.getCall(), jclContext, complexQuery))
                .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                .withTypeName(getModelAdapter().buildTypeName(resultNavigationBase).orElseThrow())
                .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                .build();
    }

    private PrimitiveQueryCall getPrimitiveQueryExpression(Expression baseExpression, JclFeature jclFeature, TypeName subjectTypeName, JclScriptBuildingContext<OP> jclContext, PTE primitiveQuery) {
        PrimitiveQueryCall primitiveQueryCall;
        P primitiveQueryCallType = getModelAdapter().getAttributeType(primitiveQuery).orElseThrow();
        if (getModelAdapter().isInteger(primitiveQueryCallType)) {
            primitiveQueryCall = newIntegerQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isDecimal(primitiveQueryCallType)) {
            primitiveQueryCall = newDecimalQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isBoolean(primitiveQueryCallType)) {
            primitiveQueryCall = newLogicalQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isString(primitiveQueryCallType)) {
            primitiveQueryCall = newStringQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isEnumeration(primitiveQueryCallType)) {
            primitiveQueryCall = newEnumerationQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isCustom(primitiveQueryCallType)) {
            primitiveQueryCall = newCustomTypedQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isDate(primitiveQueryCallType)) {
            primitiveQueryCall = newDateQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isTime(primitiveQueryCallType)) {
            primitiveQueryCall = newTimeQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else if (getModelAdapter().isTimestamp(primitiveQueryCallType)) {
            primitiveQueryCall = newTimestampQueryCallBuilder()
                    .withName(subjectTypeName.getName())
                    .withNamespace(subjectTypeName.getNamespace())
                    .withQueryName(jclFeature.getName())
                    .withInput(createPrimitiveQueryParam(jclFeature.getCall(), jclContext, primitiveQuery))
                    .withSubject(newScriptExpressionReferenceBuilder().withExpression(baseExpression).build())
                    .withStaticCall(isStaticCall(baseExpression, jclFeature, jclContext))
                    .build();
        } else {
            throw new UnsupportedOperationException(String.format(UNSUPPORTED_PRIMITIVE_QUERY_CALL_FORMAT,
                                                                  getModelAdapter().getFqName(primitiveQueryCallType)));
        }

        return primitiveQueryCall;
    }

    private boolean isStaticCall(Expression baseExpression, JclFeature jclFeature, JclScriptBuildingContext<OP> jclContext) {
        TypeName typeName = null;
        if (baseExpression instanceof TypeReference) {
            typeName = ((TypeReference) baseExpression).getTypeName();
        } else if (baseExpression instanceof ImmutableCollection) {
            typeName = ((ImmutableCollection) baseExpression).getElementName();
        }
        boolean staticCall = typeName != null;
        if (staticCall && !getModelAdapter().getAllUnmappedTransferObjectTypes().contains(typeName.get(getModelAdapter()))) {
            jclContext.addError(String.format(UNSUPPORTED_STATIC_QUERY_CALL_FORMAT,
                                              getModelAdapter().getFqName(typeName.get(getModelAdapter())),
                                              jclFeature.getName()),
                                jclFeature);
        }
        return staticCall;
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
                                     .buildTypeName(scriptBuilder.getScriptModelAdapter().getOperationParameterType(param).orElseThrow())
                                     .orElseThrow())
                .build();
    }

    private OperationCallParameter createComplexQueryCallParameter(ScriptExpressionReference assignable, RTE query) {
        return newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(1).withUpperBound(1)
                .withName(scriptBuilder.getScriptModelAdapter().getComplexQueryParameterName(query))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter()
                                     .getExpressionModelAdapter()
                                     .buildTypeName(getModelAdapter().getTransferRelationParameterType((TR) query).orElseThrow())
                                     .orElseThrow())
                .build();
    }

    private OperationCallParameter createPrimitiveQueryCallParameter(ScriptExpressionReference assignable, PTE query) {
        return newOperationCallParameterBuilder()
                .withValue(assignable)
                .withLowerBound(1).withUpperBound(1)
                .withName(scriptBuilder.getScriptModelAdapter().getPrimitiveQueryParameterName(query))
                .withTypeName(
                        scriptBuilder.getScriptModelAdapter()
                                     .getExpressionModelAdapter()
                                     .buildTypeName(getModelAdapter().getTransferAttributeParameterType((TA) query).orElseThrow())
                                     .orElseThrow())
                .build();
    }
}
