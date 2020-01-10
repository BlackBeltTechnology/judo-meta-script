package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.VariableReference;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;
import hu.blackbelt.judo.meta.expression.util.builder.TypeNameBuilder;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedCollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.jcl.jcldsl.*;
import hu.blackbelt.judo.meta.jcl.runtime.JclParser;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.script.*;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.util.builder.NewStatementBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptBlockBuilder;
import org.eclipse.emf.ecore.EObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.collection.util.builder.CollectionBuilders.newCollectionVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.numeric.util.builder.NumericBuilders.newIntegerVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.*;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

public class JclScriptBuilder<NE, P extends NE, PTE, E extends P, C extends NE, AP extends NE, RTE, S, M, U, OP> {

    private final ScriptModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U, OP> scriptModelAdapter;
    private final JqlExpressionBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U> jqlExpressionBuilder;

    private final JclParser jclParser = new JclParser();

    public JclScriptBuilder(JqlExpressionBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U> jqlExpressionBuilder, ScriptModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U, OP> scriptModelAdapter) {
        this.jqlExpressionBuilder = jqlExpressionBuilder;
        this.scriptModelAdapter = scriptModelAdapter;
    }

    public Script createScript(String operationBody, String typeFqName, String operationName) {
        return createScript(jclParser.parseString(operationBody), typeFqName, operationName);
    }

    public Script createScript(JclAction jclAction, String typeFqName, String operationName) {
        JqlExpressionBuildingContext context = new JqlExpressionBuildingContext();
        List<ScriptStatement> statements = new ArrayList<>();
        for (Statement statement : jclAction.getStatements()) {
            try {
                statements.addAll(transformStatement(statement, context));
            } catch (Exception e) {
                throw new JclScriptBuildException("Error building model from statement: " + statement, e);
            }
        }
        ScriptBlock block = newScriptBlockBuilder().withStatements(statements).withName(operationName).build();
        return newScriptBuilder().withBlocks(block).build();
    }

    private ScriptBlock transformBlock(Block block, JqlExpressionBuildingContext context, List<ScriptStatement> result) {
        ScriptBlockBuilder builder = newScriptBlockBuilder().withName(block.getTitle());
        for (Statement statement : block.getAction().getStatements()) {
            result.addAll(transformStatement(statement, context));
        }
        builder.withStatements(result);
        return builder.build();
    }

    private TypeName createTypeName(QualifiedName qName) {
        String namespace = !qName.getNamespaceElements().isEmpty() ? String.join("::", qName.getNamespaceElements()) : null;
        String name = qName.getName();
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        if (namespace != null) {
            typeNameBuilder = typeNameBuilder.withNamespace(namespace);
        }
        return typeNameBuilder.withName(name).build();
    }

    private Assignable createAssignable(EObject jclObject, JqlExpressionBuildingContext context) {
        if (jclObject instanceof JqlExpression) {
            return newScriptExpressionBuilder().withExpression(jqlExpressionBuilder.createExpression((JqlExpression)jclObject, context)).build();
        } else {
            throw new JclScriptBuildException("Not supported object type for assignment: " + jclObject.getClass());
        }
    }

    private List<ScriptStatement> transformStatement(Statement statement, JqlExpressionBuildingContext context) {
        List<ScriptStatement> result = new ArrayList<>();
        if (statement instanceof Block) {
            transformBlock((Block) statement, context, result);
        } else if (statement instanceof Declaration) {
            transformDeclaration((Declaration) statement, context, result);
        } else if (statement instanceof ExtendedCall) {
            transformExtendedCall((ExtendedCall) statement, context, result);
        } else {
            throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
        }
        return result;
    }

    private void transformExtendedCall(ExtendedCall statement, JqlExpressionBuildingContext context, List<ScriptStatement> result) {
        ExtendedCall call = statement;
        if (call.getOperator() != null) {
            JclNavigationExpression left = statement.getReference();
            if (left.getBaseCall() != null) {
                throw new JclScriptBuildException("Operation call is not yet supported" + left);
            }
            Expression exp = jqlExpressionBuilder.createExpression(call.getReference(), context);
            switch (call.getOperator()) {
                case ":=": {
                    if (call.getRight() instanceof JqlExpression) {
                        Expression expression = jqlExpressionBuilder.createExpression((JqlExpression) call.getRight(), context);
                        result.add(newAssignStatementBuilder()
                                .withReference(newScriptExpressionReferenceBuilder().withExpression(newScriptExpressionBuilder().withExpression(exp).build()))
                                .withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
                    }
                    break;
                }
            }
        } else {
            // without an operator this must be an operation call
            JclNavigationExpression reference = call.getReference();
            QualifiedName operationQName = reference.getBase();
            OperationCall operationCall = createOperationCall(operationQName);
            result.add(newCallStatementBuilder().withCall(operationCall).build());
        }
    }

    private void transformDeclaration(Declaration statement, JqlExpressionBuildingContext context, List<ScriptStatement> result) {
        Declaration declaration = statement;
        String declaredVariableName = declaration.getName();
        if (declaration.getType() == null) {
            throw new JclScriptBuildException("No type in statement");
        }
        TypeName declarationTypeName = createTypeName(declaration.getType());
        NE type = scriptModelAdapter.getExpressionModelAdapter().get(declarationTypeName).orElseThrow(() -> new JclScriptBuildException("Unkown type in model: " + declarationTypeName));
        VariableReference variableReference = null;
        if (!scriptModelAdapter.getExpressionModelAdapter().isObjectType(type)) {
            P primitiveType = (P) type;
            if (scriptModelAdapter.getExpressionModelAdapter().isInteger(primitiveType)) {
                IntegerVariable integerVariable = newIntegerVariableBuilder().withTypeName(declarationTypeName).withName(declaredVariableName).build();
                context.pushVariable(integerVariable);
                result.add(newScriptDeclarationBuilder().withVariable(integerVariable).build());
                variableReference = newIntegerVariableReferenceBuilder().withVariable(integerVariable).build();
            }
        } else {
            if (declaration.isMulti()) {
                TypedCollectionVariable collectionVariable = newTypedCollectionVariableBuilder().withTypeName(declarationTypeName).withName(declaredVariableName).build();
                context.pushVariable(collectionVariable);
                result.add(newScriptDeclarationBuilder().withVariable(collectionVariable).build());
                variableReference = newCollectionVariableReferenceBuilder().withVariable(collectionVariable).build();
            } else {
                TypedObjectVariable objectVariable = newTypedObjectVariableBuilder().withTypeName(declarationTypeName).withName(declaredVariableName).build();
                context.pushVariable(objectVariable);
                result.add(newScriptDeclarationBuilder().withVariable(objectVariable).build());
                variableReference = newObjectVariableReferenceBuilder().withVariable(objectVariable).build();
            }
        }
        if (declaration.getRight() instanceof JclNavigationExpression) {
            JclNavigationExpression jclNavigation = (JclNavigationExpression) declaration.getRight();
            if (jclNavigation.getBaseCall() != null) {
                OperationCall operationCall = createOperationCall(jclNavigation.getBase());
                if (operationCall instanceof Assignable) {
                    result.add(newAssignStatementBuilder()
                            .withValue((Assignable)operationCall)
                            .withReference(newScriptVariableReferenceBuilder().withVariable(variableReference).build()).build());
                } else throw new JclScriptBuildException("Void operation assignment: " + operationCall);
            } else {
                Expression exp = jqlExpressionBuilder.createExpression(jclNavigation, context);
                result.add(newAssignStatementBuilder()
                        .withReference(newScriptVariableReferenceBuilder().withVariable(variableReference))
                        .withValue(newScriptExpressionBuilder().withExpression(exp).build()).build());
            }
        } else if (declaration.getRight() instanceof JqlExpression) {
            Expression expression = jqlExpressionBuilder.createExpression((JqlExpression)declaration.getRight(),context);
            result.add(newAssignStatementBuilder()
                    .withReference(newScriptVariableReferenceBuilder().withVariable(variableReference).build())
                    .withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
        } else if (declaration.getRight() instanceof CreateStatement) {
            NewStatementBuilder newStatementBuilder = createNewStatement(context, declaration);
            result.add(newAssignStatementBuilder().withReference(newScriptVariableReferenceBuilder().withVariable(variableReference).build()).withValue(newStatementBuilder.build()).build());
        } else if (declaration.getRight() != null) {
            throw new JclScriptBuildException("Unsupported type for assignment: " + declaration.getRight().getClass());
        }
    }

    private OperationCall createOperationCall(QualifiedName operationQName) {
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
            return operationCall;
        } else throw new JclScriptBuildException(String.format("Operation call cannot be built: %s", unboundOperationName));
    }

    private NewStatementBuilder createNewStatement(JqlExpressionBuildingContext context, Declaration declaration) {
        CreateStatement createStatement = (CreateStatement) declaration.getRight();
        TypeName newTypeName = createTypeName(createStatement.getType());
        NE createdType = scriptModelAdapter.getExpressionModelAdapter().get(newTypeName).orElseThrow(() -> new JclScriptBuildException("Unknown type to create: " + newTypeName));
        NewStatementBuilder newStatementBuilder = newNewStatementBuilder().withName(newTypeName.getName()).withNamespace(newTypeName.getNamespace());
        if (!createStatement.getAssignments().isEmpty()) {
            for (CreateParameter assignment : createStatement.getAssignments()) {
                String attributeName = assignment.getName();
                Optional<? extends RTE> optionalReference = scriptModelAdapter.getExpressionModelAdapter().getReference((C) createdType, attributeName);
                if (optionalReference.isPresent()) {
                    RTE reference = optionalReference.get();
                    C referenceType = scriptModelAdapter.getExpressionModelAdapter().getTarget(reference);
                    Assignable assignable = createAssignable(assignment.getRight(), context);
                    NewStatementParameter newStatementParameter = newNewStatementParameterBuilder().withName(attributeName).withValue(assignable).build();
                    newStatementBuilder.withParameters(newStatementParameter);
                } else {
                    PTE attribute = scriptModelAdapter.getExpressionModelAdapter().getAttribute((C) createdType, attributeName).orElseThrow(
                            () -> new JclScriptBuildException(String.format("Unknown :( parameter '%s' for type '%s'", attributeName, newTypeName)));
                    P attributeType = scriptModelAdapter.getExpressionModelAdapter().getAttributeType(attribute).orElseThrow(
                            () -> new JclScriptBuildException(String.format("Unknown attribute type for %s", attribute)));
                    Assignable assignable = createAssignable(assignment.getRight(), context);
                    NewStatementParameter newStatementParameter = newNewStatementParameterBuilder().withName(attributeName).withValue(assignable).build();
                    newStatementBuilder.withParameters(newStatementParameter);
                }
            }
        }
        return newStatementBuilder;
    }


}
