package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.IntegerExpression;
import hu.blackbelt.judo.meta.expression.StringExpression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.VariableReference;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.numeric.IntegerVariableReference;
import hu.blackbelt.judo.meta.expression.string.StringVariableReference;
import hu.blackbelt.judo.meta.expression.util.builder.TypeNameBuilder;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.expression.variable.StringVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedCollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.jcl.jcldsl.*;
import hu.blackbelt.judo.meta.jcl.runtime.JclParser;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.script.*;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.util.builder.*;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EParameter;
import org.eclipse.emf.ecore.util.EcoreUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.collection.util.builder.CollectionBuilders.newCollectionVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.numeric.util.builder.NumericBuilders.newIntegerVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.string.util.builder.StringBuilders.newStringVariableReferenceBuilder;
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
		JclScriptBuildingContext context = new JclScriptBuildingContext();

        if (typeName != null) {
            NE type = scriptModelAdapter.getExpressionModelAdapter().get(typeName).get();
            OP operation = scriptModelAdapter.getOperation(type, operationName).get();
            List<OPP> operationParameters = scriptModelAdapter.getOperationParameters(operation);

            for (OPP parameter : operationParameters) {
                NE parameterType = scriptModelAdapter.getOperationParameterType(parameter).get();
                String parameterName = scriptModelAdapter.getOperationParameterName(parameter);
                boolean isMany = scriptModelAdapter.isManyParameter(parameter);
				TypeName parameterTypeName = scriptModelAdapter.getExpressionModelAdapter().getTypeName(parameterType)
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
            Optional<C> thisTypeName = scriptModelAdapter.getOperationThisType(operation);
            if (scriptModelAdapter.isBounded(operation) && thisTypeName.isPresent()) {
                TypedObjectVariable objectVariable = newTypedObjectVariableBuilder().withTypeName(jqlExpressionBuilder.getTypeName(thisTypeName.get()).get()).withName("this").build();
                context.pushVariable(objectVariable);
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
        ScriptBlockBuilder builder = newScriptBlockBuilder().withName(block.getTitle());
        for (Statement statement : block.getAction().getStatements()) {
            result.addAll(transformStatement(statement, context));
        }
        builder.withStatements(result);
        return builder.build();
    }

    private TypeName createTypeName(QualifiedName qName) {
		String namespace = !qName.getNamespaceElements().isEmpty() ? String.join("::", qName.getNamespaceElements())
				: null;
        String name = qName.getName();
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        if (namespace != null) {
            typeNameBuilder = typeNameBuilder.withNamespace(namespace);
        }
        return typeNameBuilder.withName(name).build();
    }

	private Assignable createAssignable(EObject jclObject, JclScriptBuildingContext context) {
        if (jclObject instanceof JclExpression) {
			return newScriptExpressionBuilder()
					.withExpression(
							jqlExpressionBuilder.createExpression(((JclExpression) jclObject).getExpression(), context))
					.build();
        } else if (jclObject instanceof CreateStatement) {
            return createNewStatement(context, (CreateStatement) jclObject).build();
        } else if (jclObject instanceof MultiCreate) {
            MultiCreate multiCreate = (MultiCreate) jclObject;
            TypeName typeName = createTypeName(multiCreate.getType());
			NewCollectionBuilder newCollectionBuilder = newNewCollectionBuilder().withName(typeName.getName())
					.withNamespace(typeName.getNamespace());
            for (JclAssignable assignable : multiCreate.getCreates()) {
                newCollectionBuilder.withElements(createAssignable(assignable, context));
            }
            return newCollectionBuilder.build();
        } else {
			throw new JclScriptBuildException("Not supported object type for assignment: " + jclObject.getClass(),
					jclObject);
        }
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
        } else {
                throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
            }
        return result;
    }

	private void transformCreate(CreateStatement statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
        result.add((NewStatement)createAssignable(statement, context));
    }

	private void transformUnset(UnsetStatement statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
        Expression exp = jqlExpressionBuilder.createExpression(statement.getExpression(), context);
		result.add(
				newScriptUnsetStatementBuilder()
						.withReference(newScriptExpressionReferenceBuilder()
								.withExpression(newScriptExpressionBuilder().withExpression(exp).build()).build())
						.build());
    }

	private void transformDelete(DeleteStatement statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
        Expression exp = jqlExpressionBuilder.createExpression(statement.getRight(), context);
		ScriptDeleteStatement deleteStatement = newScriptDeleteStatementBuilder()
				.withReference(newScriptExpressionReferenceBuilder()
						.withExpression(newScriptExpressionBuilder().withExpression(exp).build()).build())
				.build();
        result.add(deleteStatement);
    }

	private void transformReturn(ReturnStatement statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
		ScriptReturnStatement scriptReturn = newScriptReturnStatementBuilder()
				.withValue(createAssignable(statement.getExpression(), context)).build();
        result.add(scriptReturn);
    }

	private void transformExtendedCall(ExtendedCall statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
        ExtendedCall call = statement;
        if (call.getOperator() != null) {
            JclNavigationExpression left = statement.getReference();
            if (left.getBaseCall() != null) {
				throw new JclScriptBuildException("Operation call is not yet supported" + left, left);
            }
			Expression leftExpression = jqlExpressionBuilder.createExpression(call.getReference(), context);
            switch (call.getOperator()) {
                case ":=": {
                    if (call.getRight() instanceof JclExpression) {
                        Assignable assignable = createAssignable(call.getRight(), context);
					validateAssignmentType((VariableReference) leftExpression, assignable, call.getRight());

					result.add(newAssignStatementBuilder().withReference(newScriptExpressionReferenceBuilder()
							.withExpression(newScriptExpressionBuilder().withExpression(leftExpression).build())
							.build()).withValue(assignable).build());
                    } else if (call.getRight() instanceof CreateStatement) {
					ScriptExpressionReference reference = newScriptExpressionReferenceBuilder()
							.withExpression(newScriptExpressionBuilder().withExpression(leftExpression).build())
							.build();
					result.add(newAssignStatementBuilder().withReference(reference)
							.withValue(createAssignable(call.getRight(), context)).build());
                    } else {
					throw new UnsupportedOperationException(
							"Assignment is not supported for type: " + call.getRight().getClass());
                    }
                    break;
                }
                case "+=": {
                    if (call.getRight() instanceof JclExpression) {
					Expression expression = jqlExpressionBuilder
							.createExpression(((JclExpression) call.getRight()).getExpression(), context);
					result.add(newAddStatementBuilder()
							.withReference(newScriptExpressionReferenceBuilder().withExpression(
									newScriptExpressionBuilder().withExpression(leftExpression).build()))
                                .withValue(newScriptExpressionBuilder().withExpression(expression).build()).build());
                    } else if (call.getRight() instanceof CreateStatement) {
					NewStatementBuilder newStatementBuilder = createNewStatement(context,
							(CreateStatement) call.getRight());
					result.add(newAddStatementBuilder()
							.withReference(newScriptExpressionReferenceBuilder().withExpression(
									newScriptExpressionBuilder().withExpression(leftExpression).build()))
							.withValue(newStatementBuilder.build()).build());
                    }
                    break;
                }
                case "-=": {
                    if (call.getRight() instanceof JclExpression) {
					Expression expression = jqlExpressionBuilder
							.createExpression(((JclExpression) call.getRight()).getExpression(), context);
					result.add(newRemoveStatementBuilder()
							.withReference(newScriptExpressionReferenceBuilder().withExpression(
									newScriptExpressionBuilder().withExpression(leftExpression).build()))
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

	private void transformDeclaration(Declaration statement, JclScriptBuildingContext context,
			List<ScriptStatement> result) {
        Declaration declaration = statement;
        String declaredVariableName = declaration.getName();
        if (declaration.getType() == null) {
			throw new JclScriptBuildException("No type in statement", declaration);
        }
        TypeName declarationTypeName = createTypeName(declaration.getType());
		NE type = scriptModelAdapter.getExpressionModelAdapter().get(declarationTypeName).orElseThrow(
				() -> new JclScriptBuildException("Unkown type in model: " + declarationTypeName, declaration));
        VariableReference variableReference = null;
        if (!scriptModelAdapter.getExpressionModelAdapter().isObjectType(type)) {
            P primitiveType = (P) type;
            if (scriptModelAdapter.getExpressionModelAdapter().isInteger(primitiveType)) {
				IntegerVariable integerVariable = newIntegerVariableBuilder().withTypeName(declarationTypeName)
						.withName(declaredVariableName).build();
                context.pushVariable(integerVariable);
                result.add(newScriptDeclarationBuilder().withVariable(integerVariable).build());
                variableReference = newIntegerVariableReferenceBuilder().withVariable(integerVariable).build();
            } else if (scriptModelAdapter.getExpressionModelAdapter().isString(primitiveType)) {
				StringVariable variable = newStringVariableBuilder().withTypeName(declarationTypeName)
						.withName(declaredVariableName).build();
                context.pushVariable(variable);
                result.add(newScriptDeclarationBuilder().withVariable(variable).build());
                variableReference = newStringVariableReferenceBuilder().withVariable(variable).build();
			} else
				throw new UnsupportedOperationException("Unsupported type in expression: " + primitiveType);
        } else {
            if (declaration.isMulti()) {
				TypedCollectionVariable collectionVariable = newTypedCollectionVariableBuilder()
						.withTypeName(declarationTypeName).withName(declaredVariableName).build();
                context.pushVariable(collectionVariable);
                result.add(newScriptDeclarationBuilder().withVariable(collectionVariable).build());
                variableReference = newCollectionVariableReferenceBuilder().withVariable(collectionVariable).build();
            } else {
				TypedObjectVariable objectVariable = newTypedObjectVariableBuilder().withTypeName(declarationTypeName)
						.withName(declaredVariableName).build();
                context.pushVariable(objectVariable);
                result.add(newScriptDeclarationBuilder().withVariable(objectVariable).build());
                variableReference = newObjectVariableReferenceBuilder().withVariable(objectVariable).build();
            }
        }
        if (declaration.getRight() instanceof JclExpression) {
            JqlExpression jqlExpression = ((JclExpression)declaration.getRight()).getExpression();
            if (jqlExpression instanceof JclNavigationExpression) {
                JclNavigationExpression jclNavigation = (JclNavigationExpression) jqlExpression;
                if (jclNavigation.getBaseCall() != null) {
                    OperationCall operationCall = createOperationCall(jclNavigation.getBase());
                    if (operationCall instanceof Assignable) {
						result.add(newAssignStatementBuilder().withValue((Assignable) operationCall)
								.withReference(
										newScriptVariableReferenceBuilder().withVariable(variableReference).build())
								.build());
					} else
						throw new JclScriptBuildException("Void operation assignment: " + operationCall, operationCall);
                } else {
                    Expression exp = jqlExpressionBuilder.createExpression(jclNavigation, context);
					Assignable assignable = newScriptExpressionBuilder().withExpression(exp).build();
					validateAssignmentType(variableReference, assignable, declaration.getRight());
                    result.add(newAssignStatementBuilder()
                            .withReference(newScriptVariableReferenceBuilder().withVariable(variableReference))
                            .withValue(newScriptExpressionBuilder().withExpression(exp).build()).build());
                }
            } else {
				Assignable assignable = newScriptExpressionBuilder()
						.withExpression(jqlExpressionBuilder.createExpression(jqlExpression, context)).build();
				validateAssignmentType(variableReference, assignable, declaration.getRight());
                result.add(newAssignStatementBuilder()
                        .withReference(newScriptVariableReferenceBuilder().withVariable(variableReference).build())
						.withValue(assignable).build());
            }
        } else if (declaration.getRight() instanceof CreateStatement) {
			NewStatementBuilder newStatementBuilder = createNewStatement(context,
					(CreateStatement) declaration.getRight());
			result.add(newAssignStatementBuilder()
					.withReference(newScriptVariableReferenceBuilder().withVariable(variableReference).build())
					.withValue(newStatementBuilder.build()).build());
        } else if (declaration.getRight() != null) {
			throw new JclScriptBuildException("Unsupported type for assignment: " + declaration.getRight().getClass(),
					declaration);
		}
	}

	private void validateAssignmentType(VariableReference left, Assignable right, EObject jclObject) {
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
		}
		if (error != null) {
			throw new JclScriptBuildException(error, jclObject);
        }
    }

    private OperationCall createOperationCall(QualifiedName operationQName) {
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        StringBuilder typeStringBuilder = new StringBuilder();
        for (int i = 0; i< operationQName.getNamespaceElements().size() - 2; i++) {
            typeStringBuilder.append(operationQName.getNamespaceElements().get(i));
            if (i < operationQName.getNamespaceElements().size() - 2) {
                typeStringBuilder.append("::");
            }
        }
		TypeName operationContainerTypeName = typeNameBuilder
				.withName(operationQName.getNamespaceElements().get(operationQName.getNamespaceElements().size() - 1))
				.withNamespace(typeStringBuilder.toString()).build();
        String operationName = operationQName.getName();
		OP operation = scriptModelAdapter
				.getOperation(scriptModelAdapter.getExpressionModelAdapter().get(operationContainerTypeName).get(),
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
        } else if (scriptModelAdapter.isMany(operation)) {
			operationCall = newUnboundCollectionOperationCallBuilder().withName(operationName)
					.withNamespace(operationContainerTypeName.getNamespace()).build();
        } else if (scriptModelAdapter.getExpressionModelAdapter().isObjectType(returnType)) {
			operationCall = newUnboundObjectOperationCallBuilder().withName(operationName)
					.withNamespace(operationContainerTypeName.getNamespace()).build();
        }
        if (operationCall != null) {
            return operationCall;
		} else
			throw new JclScriptBuildException(
					String.format("Operation call cannot be built: %s", operationContainerTypeName), operationCall);
    }

	private NewStatementBuilder createNewStatement(JclScriptBuildingContext context,
			CreateStatement createStatement) {
        TypeName newTypeName = createTypeName(createStatement.getType());
		NE createdType = scriptModelAdapter.getExpressionModelAdapter().get(newTypeName).orElseThrow(
				() -> new JclScriptBuildException("Unknown type to create: " + newTypeName, createStatement));
		NewStatementBuilder newStatementBuilder = newNewStatementBuilder().withName(newTypeName.getName())
				.withNamespace(newTypeName.getNamespace());
        if (!createStatement.getAssignments().isEmpty()) {
            for (CreateParameter assignment : createStatement.getAssignments()) {
                String attributeName = assignment.getName();
				Optional<? extends RTE> optionalReference = scriptModelAdapter.getExpressionModelAdapter()
						.getReference((C) createdType, attributeName);
                if (optionalReference.isPresent()) {
                    RTE reference = optionalReference.get();
                    C referenceType = scriptModelAdapter.getExpressionModelAdapter().getTarget(reference);
                    Assignable assignable = createAssignable(assignment.getRight(), context);
                    NewStatementParameter newStatementParameter = newNewStatementParameterBuilder()
							.withName(attributeName).withValue(assignable)
							.withEmbedded(scriptModelAdapter.isContainment(reference)).build();
                    newStatementBuilder.withParameters(newStatementParameter);
                } else {
					PTE attribute = scriptModelAdapter.getExpressionModelAdapter()
							.getAttribute((C) createdType, attributeName)
							.orElseThrow(() -> new JclScriptBuildException(String
									.format("Unknown :( parameter '%s' for type '%s'", attributeName, newTypeName),
									createStatement));
					P attributeType = scriptModelAdapter.getExpressionModelAdapter().getAttributeType(attribute)
							.orElseThrow(() -> new JclScriptBuildException(
									String.format("Unknown attribute type for %s", attribute), createStatement));
                    Assignable assignable = createAssignable(assignment.getRight(), context);
					NewStatementParameter newStatementParameter = newNewStatementParameterBuilder()
							.withName(attributeName).withValue(assignable).build();
                    newStatementBuilder.withParameters(newStatementParameter);
                }
            }
        }
        return newStatementBuilder;
    }

}
