package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.NavigationExpression;

public class JclNavigationTransformer extends JqlNavigationTransformer {

    public JclNavigationTransformer(JqlTransformers jqlTransformers) {
        super(jqlTransformers);
    }

    @Override
    public Expression doTransform(NavigationExpression jqlExpression, ExpressionBuildingVariableResolver context) {
        return super.doTransform(jqlExpression, context);
    }
}
