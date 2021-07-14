package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.ObjectExpression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.operation.JqlUnaryOperationTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.UnaryOperation;

import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareCollectionExpressionBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectExpressionBuilder;

public class JclUnaryOperationTransformer<ME, NE extends ME, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S extends ME, M, U> extends JqlUnaryOperationTransformer<ME, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    public static final String IMMUTABLE = "immutable";
    public static final String MUTABLE = "mutable";

    public JclUnaryOperationTransformer(JqlTransformers jqlTransformers) {
        super(jqlTransformers);
    }

    @Override
    protected Expression doTransform(UnaryOperation unaryOperation, ExpressionBuildingVariableResolver context) {
        if (unaryOperation.getOperator().equals(IMMUTABLE) || unaryOperation.getOperator().equals(MUTABLE)) {
            Expression transformed = jqlTransformers.transform(unaryOperation.getOperand(), context);
            return wrapExpression(unaryOperation, transformed);
        } else {
            return super.doTransform(unaryOperation, context);
        }
    }

    public static Expression wrapExpression(UnaryOperation unaryOperation, Expression transformed) {
        if (transformed instanceof CollectionExpression) {
            return newImmutableAwareCollectionExpressionBuilder()
                    .withExpression((CollectionExpression)transformed)
                    .withImmutable(unaryOperation.getOperator().equals(IMMUTABLE))
                    .build();
        } else if (transformed instanceof ObjectExpression) {
            return newImmutableAwareObjectExpressionBuilder()
                    .withExpression((ObjectExpression)transformed)
                    .withImmutable(unaryOperation.getOperator().equals(IMMUTABLE))
                    .build();
        } else {
            throw new IllegalArgumentException("Immutable/mutable is not valid for " + transformed);
        }
    }
}
