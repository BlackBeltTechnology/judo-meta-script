package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.jcl.jcldsl.Declaration;
import hu.blackbelt.judo.meta.jcl.jcldsl.ExtendedCall;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclAction;
import hu.blackbelt.judo.meta.jcl.jcldsl.Statement;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.ScriptStatement;

import java.util.ArrayList;
import java.util.List;

import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newIntegerVariableBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

public class JclScriptBuilder<NE, P, PTE, E extends NE, C extends NE, RTE, S, M, U, OP> {

    private JqlExpressionBuilder jqlExpressionBuilder;

    public JclScriptBuilder(JqlExpressionBuilder jqlExpressionBuilder) {
        this.jqlExpressionBuilder = jqlExpressionBuilder;
    }

    public Script createScript(JclAction jclAction) {
        List<ScriptStatement> scriptStatements = new ArrayList<>();
        JqlExpressionBuildingContext context = new JqlExpressionBuildingContext();
        for (Statement statement : jclAction.getStatements()) {
            scriptStatements.addAll(transformStatement(statement, context));
        }
        return newScriptBuilder().withStatements(scriptStatements).build();
    }

    private List<ScriptStatement> transformStatement(Statement statement, JqlExpressionBuildingContext context) {
        List<ScriptStatement> result = new ArrayList<>();
        if (statement instanceof Declaration) {
            Declaration declaration = (Declaration) statement;
            String name = declaration.getName();
            if (declaration.getType() == null) {
                throw new JclScriptBuildException("No type in statement");
            }
            if (declaration.getType().getName().equalsIgnoreCase("integer")) {
                IntegerVariable integerVariable = newIntegerVariableBuilder().withName(name).build();
                context.pushVariable(integerVariable);
                result.add(newScriptDeclarationBuilder().withVariable(integerVariable).build());
            }
            if (declaration.getRight() instanceof JqlExpression) {
                Expression expression = jqlExpressionBuilder.createExpression((JqlExpression)declaration.getRight(),context);
                result.add(newAssignStatementBuilder().withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
            }
        } else if (statement instanceof ExtendedCall) {
            ExtendedCall call = (ExtendedCall) statement;
            switch (call.getOperator()) {
                case ":=": {
                    if (call.getRight() instanceof JqlExpression) {
                        Expression expression = jqlExpressionBuilder.createExpression((JqlExpression)call.getRight(),context);
                        result.add(newAssignStatementBuilder().withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
                    }

                    break;
                }
            }
        } else {
            throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
        }
        return result;
    }



}
