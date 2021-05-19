package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.DataExpression;
import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.function.AbstractJqlFunctionTransformer;
import hu.blackbelt.judo.meta.expression.collection.OrderByItem;
import hu.blackbelt.judo.meta.expression.collection.SortExpression;
import hu.blackbelt.judo.meta.expression.constant.BooleanConstant;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlFunction;
import hu.blackbelt.judo.meta.script.ScriptObjectSelector;

import java.util.ArrayList;
import java.util.Collection;

import static hu.blackbelt.judo.meta.expression.collection.util.builder.CollectionBuilders.newOrderByItemBuilder;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newBooleanConstantBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptObjectSelectorExpressionBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptObjectsSelectorExpressionBuilder;

public class JclObjectSelectorFunctionTransformer extends AbstractJqlFunctionTransformer<CollectionExpression> {

    public enum ObjectSelector {
        HEAD, TAIL, HEADS, TAILS;
    }

    private ObjectSelector selector;

    public JclObjectSelectorFunctionTransformer(ExpressionTransformer jqlTransformers, ObjectSelector selector) {
        super(jqlTransformers);
        this.selector = selector;
    }

    @Override
    public Expression apply(CollectionExpression argument, JqlFunction functionCall, ExpressionBuildingVariableResolver context) {
        Expression result;
        if ((functionCall.getParameters() == null || functionCall.getParameters().isEmpty()) && argument instanceof SortExpression) {
            result = createDefaultResult((SortExpression) argument);
        } else {
            Collection<OrderByItem> orderByItems = new ArrayList<>();
            functionCall.getParameters().forEach((param) -> {
                        DataExpression orderByItemExpression = (DataExpression) expressionTransformer.transform(param.getExpression(), context);
                        BooleanConstant orderByItemDesc = newBooleanConstantBuilder().withValue(isDescending(param.getParameterExtension())).build();
                        orderByItems.add(newOrderByItemBuilder().withExpression(orderByItemExpression).withDescending(orderByItemDesc.isValue()).build());
                    }
            );
            if (single()) {
                result = newScriptObjectSelectorExpressionBuilder()
                        .withCollectionExpression(argument)
                        .withOrderBy(orderByItems)
                        .withSelector(scriptObjectSelector())
                        .build();    
            } else {
                result = newScriptObjectsSelectorExpressionBuilder()
                        .withCollectionExpression(argument)
                        .withOrderBy(orderByItems)
                        .withSelector(scriptObjectSelector())
                        .build();
            }
        }
        return result;
    }

    private Expression createDefaultResult(SortExpression argument) {
        SortExpression sortExpression = argument;
        if (single()) {
            return newScriptObjectSelectorExpressionBuilder()
                    .withCollectionExpression(sortExpression)
                    .withSelector(scriptObjectSelector())
                    .build();            
        } else {
            return newScriptObjectsSelectorExpressionBuilder()
                    .withCollectionExpression(sortExpression)
                    .withSelector(scriptObjectSelector())
                    .build();            
        }
    }

    private boolean single() {
        return selector == ObjectSelector.TAIL || selector == ObjectSelector.HEAD;
    }

    private ScriptObjectSelector scriptObjectSelector() {
        return (selector == ObjectSelector.TAIL || selector == ObjectSelector.TAILS) ? ScriptObjectSelector.TAIL : ScriptObjectSelector.HEAD;
    }

    public static boolean isDescending(String parameterExtension) {
        if (parameterExtension == null || parameterExtension.equalsIgnoreCase("asc")) {
            return false;
        } else if (parameterExtension.equalsIgnoreCase("desc")) {
            return true;
        } else {
            throw new IllegalArgumentException(("Invalid sorting direction " + parameterExtension));
        }
    }
}
