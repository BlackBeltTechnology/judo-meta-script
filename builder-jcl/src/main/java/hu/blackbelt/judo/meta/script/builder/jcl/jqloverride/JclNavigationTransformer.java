package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer.JqlFeatureTransformResult;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.NavigationExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.UnaryOperation;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;

public class JclNavigationTransformer<NE, P extends NE, PTE, E extends P, C extends NE, AP extends NE, RTE, S, M, U, OP, OPP> extends JqlNavigationTransformer<NE, P, PTE, E, C, AP, RTE, S, M, U> {

    private final JclNavigationFeatureTransformer<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> featureTransformer;

    public JclNavigationTransformer(JclScriptBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> jclScriptBuilder, JqlTransformers<NE, P, PTE, E, C, AP, RTE, S, M, U> jqlTransformers) {
        super(jqlTransformers);
        featureTransformer = new JclNavigationFeatureTransformer<>(jqlTransformers, jclScriptBuilder);
    }

    @Override
    protected JqlFeatureTransformResult<C> findBase(JqlExpression navigation, ExpressionBuildingVariableResolver context) {
        JqlFeatureTransformResult<C> result;
        if (navigation instanceof UnaryOperation) {
            JqlFeatureTransformResult<C> defaultResult = super.findBase(((UnaryOperation) navigation).getOperand(), context);
            Expression newBase = JclUnaryOperationTransformer.wrapExpression((UnaryOperation) navigation, defaultResult.baseExpression);
            result = new JqlFeatureTransformResult<>(defaultResult.navigationBase, newBase);
        } else {
            result = super.findBase(navigation, context);
        }
        return result;
    }

    @Override
    protected JqlNavigationFeatureTransformer<NE, P, PTE, E, C, AP, RTE, S, M, U> getFeatureTransformer() {
        return featureTransformer;
    }
}
