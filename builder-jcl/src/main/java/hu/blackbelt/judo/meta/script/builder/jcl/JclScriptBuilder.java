package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.jcl.jcldsl.*;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.ScriptStatement;
import hu.blackbelt.judo.meta.script.adapters.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.operation.UnboundVoidOperationCall;
import org.eclipse.emf.ecore.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newIntegerVariableBuilder;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

public class JclScriptBuilder<NE, P, PTE, E extends NE, C extends NE, RTE, S, M, U, OP> {

    private final ScriptModelAdapter<NE, P, PTE, E, C, RTE, S, M, U, OP> scriptModelAdapter;
    private final JqlExpressionBuilder<NE, P, PTE, E, C, RTE, S, M, U> jqlExpressionBuilder;

    public JclScriptBuilder(JqlExpressionBuilder<NE, P, PTE, E, C, RTE, S, M, U> jqlExpressionBuilder, ScriptModelAdapter<NE, P, PTE, E, C, RTE, S, M, U, OP> scriptModelAdapter) {
        this.jqlExpressionBuilder = jqlExpressionBuilder;
        this.scriptModelAdapter = scriptModelAdapter;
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
            if (call.getOperator() != null) {
                switch (call.getOperator()) {
                    case ":=": {
                        if (call.getRight() instanceof JqlExpression) {
                            Expression expression = jqlExpressionBuilder.createExpression((JqlExpression) call.getRight(), context);
                            result.add(newAssignStatementBuilder().withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
                        }
                        break;
                    }
                }
            } else {
                // without an operator this must be an operation call
                JclNavigationExpression reference = call.getReference();
                QualifiedName operationQName = reference.getBase();
                String operationName = operationQName.getName();
                TypeName unboundOperationName = newTypeNameBuilder().withNamespace(String.join("::", operationQName.getNamespaceElements())).withName(operationName).build();
                OP operation = scriptModelAdapter.getUnboundOperation(unboundOperationName).get();
                NE returnType = scriptModelAdapter.getOperationReturnType(operation).get();
                Optional<? extends NE> parameterType = scriptModelAdapter.getOperationParameterType(operation);
                OperationCall operationCall = null;
                String operationNamespace = unboundOperationName.getNamespace();
                if (!scriptModelAdapter.getOperationReturnType(operation).isPresent()) {
                    operationCall = newUnboundVoidOperationCallBuilder().withName(operationName).withNamespace(operationNamespace).build();
                } else if (scriptModelAdapter.isMany(operation)) {
                    operationCall = newUnboundCollectionOperationCallBuilder().withName(operationName).withNamespace(operationNamespace).build();
                } else if (scriptModelAdapter.getExpressionModelAdapter().isObjectType(returnType)) {
                    operationCall = newUnboundObjectOperationCallBuilder().withName(operationName).withNamespace(operationNamespace).build();
                }
                if (operationCall != null) {
                    result.add(newCallStatementBuilder().withCall(operationCall).build());
                } else throw new JclScriptBuildException(String.format("Operation call cannot be built: %s", unboundOperationName));
            }
        } else {
            throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
        }
        return result;
    }



}
