package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer.JqlFeatureTransformResult;
import hu.blackbelt.judo.meta.expression.variable.CollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.ObjectVariable;
import hu.blackbelt.judo.meta.expression.variable.Variable;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.NavigationExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.SpawnOperation;
import hu.blackbelt.judo.meta.jql.jqldsl.UnaryOperation;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareCollectionVariable;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareObjectVariable;
import hu.blackbelt.judo.meta.script.util.builder.ActorReferenceBuilder;
import hu.blackbelt.judo.meta.script.util.builder.TypeReferenceBuilder;

import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareCollectionVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectVariableReferenceBuilder;

public class JclNavigationTransformer<ME, NE extends ME, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S extends ME, M, U, OP, OPP>
        extends JqlNavigationTransformer<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {
    private final JclNavigationFeatureTransformer<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> featureTransformer;

    public JclNavigationTransformer(JclScriptBuilder<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> jclScriptBuilder, JqlTransformers<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlTransformers) {
        super(jqlTransformers);
        featureTransformer = new JclNavigationFeatureTransformer<>(jqlTransformers, jclScriptBuilder);
    }

    @Override
    protected JqlFeatureTransformResult<C> findBase(JqlExpression jqlExpression, ExpressionBuildingVariableResolver context) {
        JqlFeatureTransformResult<C> result = null;
        if (jqlExpression instanceof UnaryOperation) {
            JqlFeatureTransformResult<C> defaultResult = findBase(((UnaryOperation) jqlExpression).getOperand(),
                    context);
            Expression newBase = JclUnaryOperationTransformer.wrapExpression((UnaryOperation) jqlExpression,
                    defaultResult.baseExpression);
            result = new JqlFeatureTransformResult<>(defaultResult.navigationBase, newBase);
        } else if (jqlExpression instanceof SpawnOperation) {
            SpawnOperation spawn = (SpawnOperation) jqlExpression;
            TypeName typeName = jqlTransformers.getTypeNameFromResource(spawn.getType());
            NE type = getModelAdapter().get(typeName).get();
            result = new JqlFeatureTransformResult<>((C) type, jqlTransformers.transform(spawn, context));
        } else if (jqlExpression instanceof NavigationExpression) {
            NavigationExpression navigation = (NavigationExpression) jqlExpression;
            if (navigation.getBase() == null) {
                TypeName typeName = this.jqlTransformers.getTypeNameFromResource(navigation.getQName());
                if (typeName != null) {
                    NE type = getModelAdapter().get(typeName).get();
                    if (getModelAdapter().getAllActorTypes().contains(type)) {
                        result = new JqlFeatureTransformResult<>((C) type,
                                ActorReferenceBuilder.create().withTypeName(typeName).build());
                        result = getFeatureTransformer().transform(navigation.getFeatures(), result.baseExpression,
                                result.navigationBase, context);
                    } else if (getModelAdapter().getAllUnmappedTransferObjectTypes().contains(type)) {
                        result = new JqlFeatureTransformResult<>((C) type,
                                TypeReferenceBuilder.create().withTypeName(typeName).build());
                        result = getFeatureTransformer().transform(navigation.getFeatures(), result.baseExpression,
                                result.navigationBase, context);
                    }
                }
            }
        }
        if (result == null) {
            result = super.findBase(jqlExpression, context);
        }
        return result;
    }

    @Override
    protected JqlFeatureTransformResult<C> createVariableReference(Variable baseVariable, Expression defaultBaseExpression) {
        JqlFeatureTransformResult<C> result = super.createVariableReference(baseVariable, defaultBaseExpression);
        if (baseVariable instanceof ImmutableAwareObjectVariable) {
            result.baseExpression = newImmutableAwareObjectVariableReferenceBuilder()
                    .withVariable((ObjectVariable) baseVariable)
                    .withImmutable(((ImmutableAwareObjectVariable) baseVariable).isImmutable())
                    .build();
        } else if (baseVariable instanceof ImmutableAwareCollectionVariable) {
            result.baseExpression = newImmutableAwareCollectionVariableReferenceBuilder()
                    .withVariable((CollectionVariable) baseVariable)
                    .withImmutable(((ImmutableAwareCollectionVariable) baseVariable).isImmutable())
                    .build();
        }
        return result;
    }

    @Override
    public JqlNavigationFeatureTransformer<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getFeatureTransformer() {
        return featureTransformer;
    }
}
