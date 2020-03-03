package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.*;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.collection.CollectionNavigationFromObjectExpression;
import hu.blackbelt.judo.meta.expression.collection.CollectionVariableReference;
import hu.blackbelt.judo.meta.expression.numeric.IntegerVariableReference;
import hu.blackbelt.judo.meta.expression.object.ObjectNavigationExpression;
import hu.blackbelt.judo.meta.expression.object.ObjectVariableReference;
import hu.blackbelt.judo.meta.expression.string.StringVariableReference;
import hu.blackbelt.judo.meta.expression.util.builder.TypeNameBuilder;
import hu.blackbelt.judo.meta.expression.variable.*;
import hu.blackbelt.judo.meta.jcl.jcldsl.*;
import hu.blackbelt.judo.meta.jcl.runtime.JclParser;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.script.*;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.util.builder.*;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.collection.util.builder.CollectionBuilders.newCollectionVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.custom.util.builder.CustomBuilders.newCustomVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.enumeration.util.builder.EnumerationBuilders.newEnumerationVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.logical.util.builder.LogicalBuilders.newBooleanVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.numeric.util.builder.NumericBuilders.newDecimalVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.numeric.util.builder.NumericBuilders.newIntegerVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.string.util.builder.StringBuilders.newStringVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.temporal.util.builder.TemporalBuilders.newDateVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.temporal.util.builder.TemporalBuilders.newTimestampVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.*;
import static hu.blackbelt.judo.meta.script.operation.util.builder.OperationBuilders.*;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

public class JclScriptBuilder<NE, P extends NE, PTE, E extends P, C extends NE, AP extends NE, RTE, S, M, U, OP, OPP> {

    private final ScriptModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> scriptModelAdapter;
    private final JqlExpressionBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U> jqlExpressionBuilder;

    private final JclParser jclParser = new JclParser();

    public JclScriptBuilder(JqlExpressionBuilder<NE, P, PTE, E, C, AP, RTE, S, M, U> jqlExpressionBuilder,
                            ScriptModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U, OP, OPP> scriptModelAdapter) {
        this.jqlExpressionBuilder = jqlExpressionBuilder;
        this.scriptModelAdapter = scriptModelAdapter;
    }

    public Script createScript(String operationBody, TypeName typeName, String operationName) {
        return createScript(jclParser.parseString(operationBody), typeName, operationName);
    }

    public Script createScript(JclAction jclAction, TypeName typeName, String operationName) {
        ScriptBuilder builder = newScriptBuilder();
        JclScriptBuildingContext<OP> context = new JclScriptBuildingContext<>();

        if (typeName != null) {
            NE type = scriptModelAdapter.getType(typeName, false).orElseThrow(() -> new IllegalStateException("Typename not found: " + typeName));
            OP operation = scriptModelAdapter.getOperation(type, operationName).orElseThrow(() -> new IllegalStateException("Operation not found: " + operationName));
            context.setOperation(operation);
            List<OPP> operationParameters = scriptModelAdapter.getOperationParameters(operation);

            if (scriptModelAdapter.getOperationReturnType(operation).isPresent()) {
                NE returnType = scriptModelAdapter.getOperationReturnType(operation).get();
                String name = scriptModelAdapter.getOperationReturnName(operation).get();
                builder.withOutput(newScriptInputBuilder()
                        .withTypeName(getExpressionModelAdapter().getTypeName(returnType).get())
                        .withLowerBound(scriptModelAdapter.getLowerBound(operation))
                        .withUpperBound(scriptModelAdapter.getUpperBound(operation))
                        .withName(name));
            }

            for (OPP parameter : operationParameters) {
                NE parameterType = scriptModelAdapter.getOperationParameterType(parameter).get();
                String parameterName = scriptModelAdapter.getOperationParameterName(parameter);
                boolean isMany = scriptModelAdapter.isManyParameter(parameter);
                TypeName parameterTypeName = getExpressionModelAdapter().getTypeName(parameterType)
                        .get();
                ScriptInput input = newScriptInputBuilder().withTypeName(parameterTypeName).withName(parameterName)
                        .withMulti(isMany).build();
                builder.withInputs(input);
                if (isMany) {
                    context.pushVariable(newTypedCollectionVariableBuilder()
                            .withTypeName(EcoreUtil.copy(parameterTypeName)).withName(parameterName).build());
                } else {
                    context.pushVariable(newTypedObjectVariableBuilder().withTypeName(EcoreUtil.copy(parameterTypeName))
                            .withName(parameterName).build());
                }
            }
            Optional<C> thisType = scriptModelAdapter.getOperationThisType(operation);
            if (scriptModelAdapter.isBounded(operation) && thisType.isPresent()) {
                TypeName thisTypeName = jqlExpressionBuilder.getTypeName(thisType.get()).get();
                TypedObjectVariable objectVariable = newTypedObjectVariableBuilder().withTypeName(thisTypeName).withName("this").build();
                context.pushVariable(objectVariable);
                ScriptInput thisInstance = newScriptInputBuilder().withTypeName(EcoreUtil.copy(thisTypeName)).withName("this").build();
                builder.withThisInstance(thisInstance);
            }
        }

        List<ScriptStatement> statements = new ArrayList<>();
        for (Statement statement : jclAction.getStatements()) {
            try {
                statements.addAll(transformStatement(statement, context));
            } catch (JclScriptBuildException e) {
                context.addError(e.getMessage(), e.getJclObject());
            } catch (Exception e) {
                e.printStackTrace();
                context.addError("Error building model from statement. Cause: " + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage()), statement);
            }
        }

        ScriptBlock block = newScriptBlockBuilder().withStatements(statements).withName(operationName).build();
        Script script = builder.withBlocks(block).build();
        if (!context.getErrors().isEmpty()) {
            throw new JclScriptBuildException(script, context.getErrors());
        } else {
            return script;
        }
    }

    private ScriptBlock transformBlock(Block block, JclScriptBuildingContext context,
                                       List<ScriptStatement> result) {
        List<ScriptStatement> blockStatements = new ArrayList<>();
        ScriptBlockBuilder builder = newScriptBlockBuilder().withName(block.getTitle());
        context.pushContext();
        for (Statement statement : block.getAction().getStatements()) {
            blockStatements.addAll(transformStatement(statement, context));
        }
        context.popContext();
        builder.withStatements(blockStatements);
        ScriptBlock scriptBlock = builder.build();
        result.add(scriptBlock);

        return scriptBlock;
    }

    private TypeName createTypeName(QualifiedName qName) {
        String namespace = !qName.getNamespaceElements().isEmpty() ? String.join("::", qName.getNamespaceElements())
                : null;
        String name = qName.getName();
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        if (namespace != null) {
            typeNameBuilder = typeNameBuilder.withNamespace(namespace);
        }
        return scriptModelAdapter.getExpressionModelAdapter().getTypeName(scriptModelAdapter.getExpressionModelAdapter().get(typeNameBuilder.withName(name).build()).get()).get();
    }

    private Assignable createAssignable(EObject jclObject, JclScriptBuildingContext context) {
        if (jclObject instanceof JclExpression) {
            JqlExpression jqlExpression = ((JclExpression) jclObject).getExpression();
            if (jqlExpression instanceof JclNavigationExpression) {
                JclNavigationExpression jclNavigation = (JclNavigationExpression) jqlExpression;
                if (jclNavigation.getBaseCall() != null) {
                    OperationCall operationCall = createOperationCall(jclNavigation.getBase());
                    if (operationCall instanceof Assignable) {
                        return (Assignable) operationCall;
                    } else
                        throw new JclScriptBuildException("Void operation assignment: " + operationCall, operationCall);
                } else {
                    Expression exp = jqlExpressionBuilder.createExpression(jclNavigation, context);
                    Assignable assignable = newScriptExpressionBuilder().withExpression(exp).build();
                    return assignable;
                }
            } else {
                Assignable assignable = newScriptExpressionBuilder()
                        .withExpression(jqlExpressionBuilder.createExpression(jqlExpression, context)).build();
                return assignable;
            }
        } else if (jclObject instanceof CreateStatement) {
            return createNewStatement(context, (CreateStatement) jclObject).build();
        } else if (jclObject instanceof MultiCreate) {
            return createNewCollectionStatement((MultiCreate) jclObject, context).build();
        } else {
            throw new JclScriptBuildException("Not supported object type for assignment: " + (jclObject == null ? "null" : jclObject.getClass()),
                    jclObject);
        }
    }

    private NewCollectionBuilder createNewCollectionStatement(MultiCreate jclObject, JclScriptBuildingContext context) {
        MultiCreate multiCreate = jclObject;
        TypeName typeName = createTypeName(multiCreate.getType());
        NewCollectionBuilder newCollectionBuilder = newNewCollectionBuilder().withName(typeName.getName())
                .withNamespace(typeName.getNamespace());
        for (JclAssignable assignable : multiCreate.getCreates()) {
            newCollectionBuilder.withElements(createAssignable(assignable, context));
        }
        return newCollectionBuilder;
    }

    private List<ScriptStatement> transformStatement(Statement statement, JclScriptBuildingContext context) {
        List<ScriptStatement> result = new ArrayList<>();
        if (statement instanceof Block) {
            transformBlock((Block) statement, context, result);
        } else if (statement instanceof Declaration) {
            transformDeclaration((Declaration) statement, context, result);
        } else if (statement instanceof ExtendedCall) {
            transformExtendedCall((ExtendedCall) statement, context, result);
        } else if (statement instanceof ReturnStatement) {
            transformReturn((ReturnStatement) statement, context, result);
        } else if (statement instanceof DeleteStatement) {
            transformDelete((DeleteStatement) statement, context, result);
        } else if (statement instanceof UnsetStatement) {
            transformUnset((UnsetStatement) statement, context, result);
        } else if (statement instanceof CreateStatement) {
            transformCreate((CreateStatement) statement, context, result);
        } else if (statement instanceof ForStatement) {
            transformFor((ForStatement) statement, context, result);
        } else if (statement instanceof IfStatement) {
            transformIf((IfStatement)statement, context, result);
        } else if (statement instanceof WhileStatement) {
            transformWhile((WhileStatement)statement, context, result);
        }
        else {
            throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
        }
        return result;
    }

    private void transformWhile(WhileStatement statement, JclScriptBuildingContext context, List<ScriptStatement> result) {
        JclAssignable jclCondition = statement.getExpression();
        ScriptWhileStatementBuilder builder = newScriptWhileStatementBuilder().withCondition((ScriptExpression) createAssignable(jclCondition, context));
        context.pushContext();
        List<ScriptStatement> statements = transformStatement(statement.getStatement(), context);
        context.popContext();
        ScriptWhileStatement whileStatement = builder.withStatement(statements.size() == 1 ? statements.get(0) : newScriptBlockBuilder().withStatements(statements).build()).build();
        result.add(whileStatement);
    }

    private void transformIf(IfStatement statement, JclScriptBuildingContext context, List<ScriptStatement> result) {
        JclAssignable jclCondition = statement.getIf();
        ScriptIfStatementBuilder builder = newScriptIfStatementBuilder().withCondition((ScriptExpression) createAssignable(jclCondition, context));
        context.pushContext();
        List<ScriptStatement> thenStatements = transformStatement(statement.getThen(), context);
        context.popContext();
        builder.withIfBranch(
        		thenStatements.size() == 1 ? thenStatements.get(0) : newScriptBlockBuilder().withStatements(thenStatements).build());
        if (statement.getElse() != null) {
            context.pushContext();
            List<ScriptStatement> elseStatements = transformStatement(statement.getElse(), context);
            context.popContext();
            builder.withElseBranch(elseStatements.size() == 1 ? elseStatements.get(0) : newScriptBlockBuilder().withStatements(elseStatements).build());
        }
        result.add(builder.build());
    }

    private void transformFor(ForStatement jclFor, JclScriptBuildingContext context, List<ScriptStatement> result) {
        ReferenceExpression collectionExpression = (ReferenceExpression) jqlExpressionBuilder.createExpression(jclFor.getReferences(), context);
        NE objectType = (NE) collectionExpression.getObjectType(getExpressionModelAdapter());
        TypeName typeName = getExpressionModelAdapter().getTypeName(objectType).get();
        ScriptExpressionReference collectionExpressionReference = createExpressionReference(collectionExpression);
        ScriptForStatementBuilder builder = newScriptForStatementBuilder().withReferences(collectionExpressionReference);
        Variable variable = createVariable(jclFor.getVariable(), EcoreUtil.copy(typeName), false, jclFor);
        context.pushContext();
        context.pushVariable(variable);
        List<ScriptStatement> statements = transformStatement(jclFor.getStatement(), context);
        context.popContext();
        builder.withStatement(statements.size() == 1 ? statements.get(0) : newScriptBlockBuilder().withStatements(statements).build());
        builder.withVariable(variable);
        result.add(builder.build());
    }

    private void transformCreate(CreateStatement statement, JclScriptBuildingContext context,
                                 List<ScriptStatement> result) {
        result.add((NewStatement) createAssignable(statement, context));
    }

    private void transformUnset(UnsetStatement statement, JclScriptBuildingContext context,
                                List<ScriptStatement> result) {
        Expression exp = jqlExpressionBuilder.createExpression(statement.getExpression(), context);
        ScriptExpressionReference scriptExpressionReference = createExpressionReference(exp);
        result.add(
                newScriptUnsetStatementBuilder()
                        .withReference(scriptExpressionReference)
                        .withEmbedded(isContainment(scriptExpressionReference))
                        .build());
    }

    private void transformDelete(DeleteStatement statement, JclScriptBuildingContext context,
                                 List<ScriptStatement> result) {
        Expression exp = jqlExpressionBuilder.createExpression(statement.getRight(), context);
        ScriptDeleteStatement deleteStatement = newScriptDeleteStatementBuilder()
                .withReference(createExpressionReference(exp))
                .build();
        result.add(deleteStatement);
    }

    private void transformReturn(ReturnStatement statement, JclScriptBuildingContext<OP> context,
                                 List<ScriptStatement> result) {
        Assignable assignable = createAssignable(statement.getExpression(), context);
        OP operation = context.getOperation();
        ScriptReturnStatement scriptReturn = newScriptReturnStatementBuilder()
                .withValue(assignable).build();
        result.add(scriptReturn);
    }

    private void transformExtendedCall(ExtendedCall statement, JclScriptBuildingContext context,
                                       List<ScriptStatement> result) {
        ExtendedCall call = statement;
        if (call.getOperator() != null) {
            JclNavigationExpression jclNavigation = statement.getReference();
            if (jclNavigation.getBaseCall() != null) {
                throw new JclScriptBuildException("Operation call is not yet supported" + jclNavigation, jclNavigation);
            }
            Expression leftExpression = jqlExpressionBuilder.createExpression(call.getReference(), context);
            switch (call.getOperator()) {
                case ":=": {
                    ScriptExpressionReference reference = createExpressionReference(leftExpression);
                    Assignable assignable = createAssignable(call.getRight(), context);
                    createAssignment(reference, assignable, context, result, call.getRight());
                    break;
                }
                case "+=": {
                    ScriptExpressionReference left = createExpressionReference(leftExpression);
                    Assignable right;
                    if (call.getRight() instanceof JclExpression) {
                        Expression expression = jqlExpressionBuilder
                                .createExpression(((JclExpression) call.getRight()).getExpression(), context);
                        right = newScriptExpressionBuilder().withExpression(expression).build();
                    } else if (call.getRight() instanceof CreateStatement) {
                        NewStatementBuilder newStatementBuilder = createNewStatement(context,
                                (CreateStatement) call.getRight());
                        right = newStatementBuilder.build();
                    } else if (call.getRight() instanceof MultiCreate) {
                        right = createNewCollectionStatement((MultiCreate) call.getRight(), context).build();
                    } else {
                        throw new JclScriptBuildException("Invalid addition", statement);
                    }
                    validateCollectionChange(left, right, call);
                    result.add(newAddStatementBuilder()
                            .withReference(left)
                            .withEmbedded(isContainment(left))
                            .withValue(right).build());

                    break;
                }
                case "-=": {
                    if (call.getRight() instanceof JclExpression) {
                        Expression expression = jqlExpressionBuilder
                                .createExpression(((JclExpression) call.getRight()).getExpression(), context);
                        ScriptExpressionReference scriptExpressionReference = createExpressionReference(leftExpression);
                        result.add(newRemoveStatementBuilder()
                                .withReference(scriptExpressionReference)
                                .withEmbedded(isContainment(scriptExpressionReference))
                                .withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
                    }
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

    private void transformDeclaration(Declaration declaration, JclScriptBuildingContext context,
                                      List<ScriptStatement> result) {
        ScriptVariableReference variableReference = createDeclaredVariableReference(declaration, context, result);
        if (declaration.getRight() != null) {
            Assignable assignable = createAssignable(declaration.getRight(), context);
            createAssignment(variableReference, assignable, context, result, declaration);
        }
    }

    private boolean isContainment(ScriptReference scriptReference) {
        boolean result = false;
        if (scriptReference instanceof ScriptExpressionReference) {
            Expression expression = ((ScriptExpressionReference)scriptReference).getExpression().getExpression();
            RTE reference = null;
            if (expression instanceof ObjectNavigationExpression) {
                reference = (RTE) ((ObjectNavigationExpression) expression).getReference(getExpressionModelAdapter());
            } else if (expression instanceof CollectionNavigationFromObjectExpression) {
                reference = (RTE) ((CollectionNavigationFromObjectExpression) expression).getReference(getExpressionModelAdapter());
            }
            result = reference != null && scriptModelAdapter.isContainment(reference);
        }
        return result;
    }

    private void createAssignment(ScriptReference left, Assignable right, JclScriptBuildingContext context, List<ScriptStatement> result, EObject jclObject) {
        validateAssignmentType(left, right, jclObject);
        result.add(newAssignStatementBuilder().withValue(right)
                .withReference(left)
                .withEmbedded(isContainment(left))
                .build());
    }

    private ScriptExpressionReference createExpressionReference(Expression expression) {
        return newScriptExpressionReferenceBuilder()
                .withExpression(newScriptExpressionBuilder().withExpression(expression).build()).build();
    }

    private Variable createVariable(String name, TypeName typeName, boolean multi, EObject jclObject) {
        NE type = getExpressionModelAdapter().get(typeName).orElseThrow(
                () -> new JclScriptBuildException("Unkown type in model: " + typeName, jclObject));
        if (!getExpressionModelAdapter().isObjectType(type)) {
            P primitiveType = (P) type;
            if (getExpressionModelAdapter().isInteger(primitiveType)) {
                return newIntegerVariableBuilder().withTypeName(typeName)
                        .withName(name).build();
            } else if (getExpressionModelAdapter().isString(primitiveType)) {
                return newStringVariableBuilder().withTypeName(typeName)
                        .withName(name).build();
            } else if (getExpressionModelAdapter().isEnumeration(primitiveType)) {
                return newEnumerationVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isDecimal(primitiveType)) {
                return newDecimalVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isDate(primitiveType)) {
                return newDateVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isTimestamp(primitiveType)) {
                return newTimestampVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isBoolean(primitiveType)) {
                return newBooleanVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isCustom(primitiveType)) {
                return newCustomVariableBuilder().withTypeName(typeName).withName(name).build();
            } else {
                throw new UnsupportedOperationException("Unsupported type in expression: " + primitiveType);
            }
        } else {
            if (multi) {
                return newTypedCollectionVariableBuilder()
                        .withTypeName(typeName).withName(name).build();
            } else {
                return newTypedObjectVariableBuilder().withTypeName(typeName)
                        .withName(name).build();
            }
        }

    }

    private ModelAdapter<NE, P, PTE, E, C, AP, RTE, S, M, U> getExpressionModelAdapter() {
        return scriptModelAdapter.getExpressionModelAdapter();
    }

    private ScriptVariableReference createDeclaredVariableReference(String declaredVariableName, TypeName declarationTypeName, boolean multi, JclScriptBuildingContext context, List<ScriptStatement> result, EObject jclObject) {
        Variable variable = createVariable(declaredVariableName, declarationTypeName, multi, jclObject);
        context.pushVariable(variable);
        result.add(newScriptDeclarationBuilder().withVariable(variable).build());
        VariableReference variableReference = createVariableReference(variable);
        return newScriptVariableReferenceBuilder().withVariable(variableReference).build();
    }

    private VariableReference createVariableReference(Variable variable) {
        if (variable instanceof IntegerVariable) {
            return newIntegerVariableReferenceBuilder().withVariable((IntegerVariable) variable).build();
        } else if (variable instanceof EnumerationVariable) {
            return newEnumerationVariableReferenceBuilder().withVariable((EnumerationVariable) variable).build();
        } else if (variable instanceof DecimalVariable) {
            return newDecimalVariableReferenceBuilder().withVariable((DecimalVariable) variable).build();
        } else if (variable instanceof DateVariable) {
            return newDateVariableReferenceBuilder().withVariable((DateVariable) variable).build();
        } else if (variable instanceof TimestampVariable) {
            return newTimestampVariableReferenceBuilder().withVariable((TimestampVariable) variable).build();
        } else if (variable instanceof CustomVariable) {
            return newCustomVariableReferenceBuilder().withVariable((CustomVariable) variable).build();
        } else if (variable instanceof BooleanVariable) {
            return newBooleanVariableReferenceBuilder().withVariable((BooleanVariable) variable).build();
        } else if (variable instanceof StringVariable) {
            return newStringVariableReferenceBuilder().withVariable((StringVariable) variable).build();
        } else if (variable instanceof CollectionVariable) {
            return newCollectionVariableReferenceBuilder().withVariable((CollectionVariable) variable).build();
        } else if (variable instanceof ObjectVariable) {
            return newObjectVariableReferenceBuilder().withVariable((ObjectVariable) variable).build();
        } else {
            throw new UnsupportedOperationException("Unsupported type in expression: " + variable.getClass());
        }
    }

    private ScriptVariableReference createDeclaredVariableReference(Declaration declaration, JclScriptBuildingContext context, List<ScriptStatement> result) {
        if (declaration.getType() == null) {
            throw new JclScriptBuildException("No type in statement", declaration);
        }
        TypeName declarationTypeName = createTypeName(declaration.getType());

        return createDeclaredVariableReference(declaration.getName(), declarationTypeName, declaration.isMulti(), context, result, declaration);
    }

    private void validateAssignmentType(ScriptReference left, Assignable right, EObject jclObject) {
        String error = null;
        if (left instanceof IntegerVariableReference) {
            if (!(right instanceof ScriptExpression
                    && ((ScriptExpression) right).getExpression() instanceof IntegerExpression)) {
                error = "Expected integer value";
            }
        } else if (left instanceof StringVariableReference) {
            if (!(right instanceof ScriptExpression
                    && ((ScriptExpression) right).getExpression() instanceof StringExpression)) {
                error = "Expected string value";
            }
        } else if (left instanceof ScriptVariableReference) {
            error = validateScriptVariableAssignment(((ScriptVariableReference) left).getVariable(), right);

        }
        if (error != null) {
            throw new JclScriptBuildException(error, jclObject);
        }
    }

    private void validateCollectionChange(ScriptReference left, Assignable right, EObject jclObject) {
        String error = null;
        if (left instanceof ScriptVariableReference) {
            VariableReference variable = ((ScriptVariableReference) left).getVariable();
            if (!(variable instanceof CollectionVariableReference)) {
                error = "Collection expected";
            }
        } else if (left instanceof ScriptExpressionReference) {
            Expression expression = ((ScriptExpressionReference) left).getExpression().getExpression();
            if (!(expression instanceof CollectionExpression)) {
                error = "Collection expected";
            }
        }
        if (error != null) {
            throw new JclScriptBuildException(error, jclObject);
        }
    }

    private String validateScriptVariableAssignment(VariableReference variable, Assignable right) {
        String result = null;
        if (variable instanceof ObjectVariableReference) {
            boolean valid = (right instanceof NewStatement ||
                    right instanceof ScriptExpression && ((ScriptExpression) right).getExpression() instanceof ObjectExpression);
            if (!valid) {
                result = "Object expected";
            }
        } else if (variable instanceof CollectionVariableReference) {
            boolean valid = (right instanceof NewCollection ||
                    right instanceof ScriptExpression && ((ScriptExpression) right).getExpression() instanceof CollectionExpression);
            if (!valid) {
                result = "Collection expected";
            }
        }
        return result;
    }

    private OperationCall createOperationCall(QualifiedName operationQName) {
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        StringBuilder typeStringBuilder = new StringBuilder();
        for (int i = 0; i < operationQName.getNamespaceElements().size() - 2; i++) {
            typeStringBuilder.append(operationQName.getNamespaceElements().get(i));
            if (i < operationQName.getNamespaceElements().size() - 2) {
                typeStringBuilder.append("::");
            }
        }
        EList<String> operationNamespaceElements = operationQName.getNamespaceElements();
        
        TypeName operationContainerTypeName = typeNameBuilder
                .withName(operationNamespaceElements.size() < 1 ? "" : operationNamespaceElements.get(operationQName.getNamespaceElements().size() - 1))
                .withNamespace(typeStringBuilder.toString()).build();
        String operationName = operationQName.getName();
        OP operation = scriptModelAdapter
                .getOperation(getExpressionModelAdapter().get(operationContainerTypeName).get(),
                        operationName)
                .get();
        NE returnType = scriptModelAdapter.getOperationReturnType(operation).get();
        List<OPP> operationParameters = scriptModelAdapter.getOperationParameters(operation);
        Optional<? extends NE> parameterType;
        if (!operationParameters.isEmpty()) {
            parameterType = scriptModelAdapter.getOperationParameterType(operationParameters.get(0));
        } else {
            parameterType = Optional.empty();
        }
        OperationCall operationCall = null;
        if (!scriptModelAdapter.getOperationReturnType(operation).isPresent()) {
            operationCall = newUnboundVoidOperationCallBuilder().withName(operationName)
                    .withNamespace(operationContainerTypeName.getNamespace()).build();
        } else if (isMany(operation)) {
            operationCall = newUnboundCollectionOperationCallBuilder().withName(operationName)
                    .withNamespace(operationContainerTypeName.getNamespace()).build();
        } else if (getExpressionModelAdapter().isObjectType(returnType)) {
            operationCall = newUnboundObjectOperationCallBuilder().withName(operationName)
                    .withNamespace(operationContainerTypeName.getNamespace()).build();
        }
        if (operationCall != null) {
            return operationCall;
        } else
            throw new JclScriptBuildException(
                    String.format("Operation call cannot be built: %s", operationContainerTypeName), operationCall);
    }

    private boolean isMany(OP operation) {
        int upperBound = scriptModelAdapter.getUpperBound(operation);
        return upperBound == -1 || upperBound > 1;
    }

    private NewStatementBuilder createNewStatement(JclScriptBuildingContext context,
                                                   CreateStatement createStatement) {
        TypeName newTypeName = createTypeName(createStatement.getType());
        NE createdType = getExpressionModelAdapter().get(newTypeName).orElseThrow(
                () -> new JclScriptBuildException("Unknown type to create: " + newTypeName, createStatement));
        NewStatementBuilder newStatementBuilder = newNewStatementBuilder().withName(newTypeName.getName())
                .withNamespace(newTypeName.getNamespace());
        if (createStatement.getValue() != null) {
            String defaultConstructorParam =
                    scriptModelAdapter.getDefaultConstructorAttribute((C) createdType)
                        .orElseGet(() -> scriptModelAdapter.getDefaultConstructorReference((C) createdType)
                            .orElseThrow(() -> new JclScriptBuildException("No single parameter constructor is possible", createStatement)));
            addCreateParameter(context, createStatement, newTypeName, (C) createdType, newStatementBuilder, defaultConstructorParam, createStatement.getValue());
        } else if (!createStatement.getAssignments().isEmpty()) {
            for (CreateParameter assignment : createStatement.getAssignments()) {
                String attributeName = assignment.getName();
                JclAssignable jclAssignable = assignment.getRight();
                addCreateParameter(context, createStatement, newTypeName, (C) createdType, newStatementBuilder, attributeName, jclAssignable);
            }
        }
        return newStatementBuilder;
    }

    private void addCreateParameter(JclScriptBuildingContext context, CreateStatement createStatement, TypeName newTypeName, C createdType, NewStatementBuilder newStatementBuilder, String attributeName, JclAssignable jclAssignable) {
        Optional<? extends RTE> optionalReference = getExpressionModelAdapter()
                .getReference(createdType, attributeName);
        if (optionalReference.isPresent()) {
            RTE reference = optionalReference.get();
            C referenceType = getExpressionModelAdapter().getTarget(reference);
            Assignable assignable = createAssignable(jclAssignable, context);
            NewStatementParameter newStatementParameter = newNewStatementParameterBuilder()
                    .withName(attributeName).withValue(assignable)
                    .withEmbedded(scriptModelAdapter.isContainment(reference)).build();
            newStatementBuilder.withParameters(newStatementParameter);
        } else {
            PTE attribute = getExpressionModelAdapter()
                    .getAttribute(createdType, attributeName)
                    .orElseThrow(() -> new JclScriptBuildException(String
                            .format("Unknown parameter '%s' for type '%s'", attributeName, newTypeName),
                            createStatement));
            P attributeType = getExpressionModelAdapter().getAttributeType(attribute)
                    .orElseThrow(() -> new JclScriptBuildException(
                            String.format("Unknown attribute type for %s", attribute), createStatement));
            Assignable assignable = createAssignable(jclAssignable, context);
            NewStatementParameter newStatementParameter = newNewStatementParameterBuilder()
                    .withName(attributeName).withValue(assignable).build();
            newStatementBuilder.withParameters(newStatementParameter);
        }
    }

}
