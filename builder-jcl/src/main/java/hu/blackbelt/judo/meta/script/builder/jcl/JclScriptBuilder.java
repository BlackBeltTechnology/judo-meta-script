package hu.blackbelt.judo.meta.script.builder.jcl;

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
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newBooleanVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newCustomVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newDateVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newDecimalVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newEnumerationVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newIntegerVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newStringVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newTimestampVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newTypedCollectionVariableBuilder;
import static hu.blackbelt.judo.meta.expression.variable.util.builder.VariableBuilders.newTypedObjectVariableBuilder;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclObjectSelectorFunctionTransformer.ObjectSelector.HEAD;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclObjectSelectorFunctionTransformer.ObjectSelector.HEADS;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclObjectSelectorFunctionTransformer.ObjectSelector.TAIL;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclObjectSelectorFunctionTransformer.ObjectSelector.TAILS;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareCollectionVariableBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectVariableBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newAddStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newAssignStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newCallStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newNewCollectionBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newNewStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newNewStatementParameterBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newRemoveStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptBlockBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptDeclarationBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptDeleteStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptExpressionReferenceBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptForStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptIfStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptInputBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptReturnStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptUnsetStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newScriptWhileStatementBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.newSpawnExpressionBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import hu.blackbelt.judo.meta.expression.AttributeSelector;
import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.CustomExpression;
import hu.blackbelt.judo.meta.expression.DateExpression;
import hu.blackbelt.judo.meta.expression.DecimalExpression;
import hu.blackbelt.judo.meta.expression.EnumerationExpression;
import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.IntegerExpression;
import hu.blackbelt.judo.meta.expression.LogicalExpression;
import hu.blackbelt.judo.meta.expression.NumericExpression;
import hu.blackbelt.judo.meta.expression.ObjectExpression;
import hu.blackbelt.judo.meta.expression.ReferenceExpression;
import hu.blackbelt.judo.meta.expression.ReferenceSelector;
import hu.blackbelt.judo.meta.expression.StringExpression;
import hu.blackbelt.judo.meta.expression.TimestampExpression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildException;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder.MappedTransferObjectCompatibility;
import hu.blackbelt.judo.meta.expression.builder.jql.function.JqlFunctionTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.function.JqlParameterizedFunctionTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.function.variable.GetVariableFunctionTransformer;
import hu.blackbelt.judo.meta.expression.collection.CollectionNavigationFromCollectionExpression;
import hu.blackbelt.judo.meta.expression.collection.CollectionNavigationFromObjectExpression;
import hu.blackbelt.judo.meta.expression.collection.CollectionVariableReference;
import hu.blackbelt.judo.meta.expression.collection.ObjectNavigationFromCollectionExpression;
import hu.blackbelt.judo.meta.expression.numeric.DecimalVariableReference;
import hu.blackbelt.judo.meta.expression.numeric.IntegerVariableReference;
import hu.blackbelt.judo.meta.expression.object.ObjectNavigationExpression;
import hu.blackbelt.judo.meta.expression.object.ObjectVariableReference;
import hu.blackbelt.judo.meta.expression.util.builder.TypeNameBuilder;
import hu.blackbelt.judo.meta.expression.variable.BooleanVariable;
import hu.blackbelt.judo.meta.expression.variable.CollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.CustomVariable;
import hu.blackbelt.judo.meta.expression.variable.DateVariable;
import hu.blackbelt.judo.meta.expression.variable.DecimalVariable;
import hu.blackbelt.judo.meta.expression.variable.EnumerationVariable;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.expression.variable.ObjectVariable;
import hu.blackbelt.judo.meta.expression.variable.StringVariable;
import hu.blackbelt.judo.meta.expression.variable.TimestampVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.expression.variable.Variable;
import hu.blackbelt.judo.meta.jcl.jcldsl.Block;
import hu.blackbelt.judo.meta.jcl.jcldsl.CreateParameter;
import hu.blackbelt.judo.meta.jcl.jcldsl.CreateStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.Declaration;
import hu.blackbelt.judo.meta.jcl.jcldsl.DeleteStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.ExtendedCall;
import hu.blackbelt.judo.meta.jcl.jcldsl.ForStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.IfStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclAction;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclAssignable;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclExpression;
import hu.blackbelt.judo.meta.jcl.jcldsl.MultiCreate;
import hu.blackbelt.judo.meta.jcl.jcldsl.ReturnStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.Statement;
import hu.blackbelt.judo.meta.jcl.jcldsl.UnsetStatement;
import hu.blackbelt.judo.meta.jcl.jcldsl.WhileStatement;
import hu.blackbelt.judo.meta.jcl.runtime.JclParser;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlFunction;
import hu.blackbelt.judo.meta.jql.jqldsl.NavigationExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.jql.jqldsl.SpawnOperation;
import hu.blackbelt.judo.meta.jql.jqldsl.UnaryOperation;
import hu.blackbelt.judo.meta.script.ActorReference;
import hu.blackbelt.judo.meta.script.AssignStatement;
import hu.blackbelt.judo.meta.script.IsAssignableExpression;
import hu.blackbelt.judo.meta.script.NewCollection;
import hu.blackbelt.judo.meta.script.NewStatement;
import hu.blackbelt.judo.meta.script.NewStatementParameter;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.ScriptBlock;
import hu.blackbelt.judo.meta.script.ScriptDeleteStatement;
import hu.blackbelt.judo.meta.script.ScriptExpressionReference;
import hu.blackbelt.judo.meta.script.ScriptInput;
import hu.blackbelt.judo.meta.script.ScriptReturnStatement;
import hu.blackbelt.judo.meta.script.ScriptStatement;
import hu.blackbelt.judo.meta.script.ScriptWhileStatement;
import hu.blackbelt.judo.meta.script.adapters.ScriptModelAdapter;
import hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclNavigationTransformer;
import hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclObjectSelectorFunctionTransformer;
import hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclSpawnOperationTransformer;
import hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclUnaryOperationTransformer;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAware;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareCollectionVariable;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareObjectVariable;
import hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders;
import hu.blackbelt.judo.meta.script.operation.ScriptOperationCall;
import hu.blackbelt.judo.meta.script.util.builder.IsAssignableExpressionBuilder;
import hu.blackbelt.judo.meta.script.util.builder.IsCurrentActorExpressionBuilder;
import hu.blackbelt.judo.meta.script.util.builder.NewCollectionBuilder;
import hu.blackbelt.judo.meta.script.util.builder.NewStatementBuilder;
import hu.blackbelt.judo.meta.script.util.builder.PrincipalExpressionBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptBlockBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptForStatementBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptIfStatementBuilder;
import hu.blackbelt.judo.meta.script.util.builder.ScriptWhileStatementBuilder;

public class JclScriptBuilder<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> {

    private static final String INPUT = "input";

    private static final String OUTPUT = "output";

    private final Logger log = LoggerFactory.getLogger(JclScriptBuilder.class);

    private final ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptModelAdapter;
    private final JqlExpressionBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlExpressionBuilder;

    private final JclParser jclParser = new JclParser();

    public static final String[] unsupportedFunctions = new String[] { "TYPEOF", "KINDOF", "ASTYPE", "ASCOLLECTION",
            "CONTAINER" };

    public JclScriptBuilder(JqlExpressionBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlExpressionBuilder, ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> scriptModelAdapter) {
        this.jqlExpressionBuilder = jqlExpressionBuilder;
        this.jqlExpressionBuilder.overrideTransformer(NavigationExpression.class,
                (jqlTransformers -> new JclNavigationTransformer<>(this, jqlTransformers)));
        this.jqlExpressionBuilder.overrideTransformer(UnaryOperation.class, (JclUnaryOperationTransformer::new));
        this.jqlExpressionBuilder.overrideTransformer(SpawnOperation.class, (JclSpawnOperationTransformer::new));
        this.jqlExpressionBuilder.overrideTransformer(SpawnOperation.class, (JclSpawnOperationTransformer::new));
        this.jqlExpressionBuilder.addFunctionTransformer("head",
                jqlTransformers -> new JclObjectSelectorFunctionTransformer(jqlTransformers, HEAD));
        this.jqlExpressionBuilder.addFunctionTransformer("tail",
                jqlTransformers -> new JclObjectSelectorFunctionTransformer(jqlTransformers, TAIL));
        this.jqlExpressionBuilder.addFunctionTransformer("heads",
                jqlTransformers -> new JclObjectSelectorFunctionTransformer(jqlTransformers, HEADS));
        this.jqlExpressionBuilder.addFunctionTransformer("tails",
                jqlTransformers -> new JclObjectSelectorFunctionTransformer(jqlTransformers, TAILS));

        this.jqlExpressionBuilder.addFunctionTransformer("getvariable",
                jqlTransformers -> new GetVariableFunctionTransformer<>(jqlTransformers, false));

        this.jqlExpressionBuilder.addFunctionTransformer("isassignable",
                (jqlTransformers -> new JqlParameterizedFunctionTransformer<ObjectExpression, QualifiedName, IsAssignableExpression>(
                        jqlTransformers, (expression, qName) -> {
                            TypeName typeNameFromResource = jqlExpressionBuilder.getTypeNameFromResource(qName);
                            if (typeNameFromResource == null) {
                                throw new IllegalArgumentException("Type not found: " + qName);
                            }
                            return IsAssignableExpressionBuilder.create().withObjectExpression(expression)
                                    .withElementName(typeNameFromResource).build();
                        }, parameter -> ((NavigationExpression) parameter).getQName())));
        this.jqlExpressionBuilder.addFunctionTransformer("principal",
                (jqlTransformers -> new JqlFunctionTransformer<ActorReference>() {
                    @Override
                    public Expression apply(ActorReference argument, JqlFunction functionCall, ExpressionBuildingVariableResolver context) {
                        TypeName typeName = argument.getTypeName();
                        if (typeName == null) {
                            throw new IllegalArgumentException("Type not found: " + typeName);
                        }
                        return PrincipalExpressionBuilder.create().withTypeName(typeName).build();
                    }
                }));
        this.jqlExpressionBuilder.addFunctionTransformer("iscurrentactor",
                (jqlTransformers -> new JqlFunctionTransformer<ActorReference>() {
                    @Override
                    public Expression apply(ActorReference argument, JqlFunction functionCall, ExpressionBuildingVariableResolver context) {
                        TypeName typeName = argument.getTypeName();
                        if (typeName == null) {
                            throw new IllegalArgumentException("Type not found: " + typeName);
                        }
                        return IsCurrentActorExpressionBuilder.create().withTypeName(typeName).build();
                    }
                }));

        for (String unsupportedFunction : unsupportedFunctions) {
            this.jqlExpressionBuilder.addFunctionTransformer(unsupportedFunction.toLowerCase(),
                    jqlTransformers -> new JqlFunctionTransformer<Expression>() {

                        @Override
                        public Expression apply(Expression argument, JqlFunction functionCall, ExpressionBuildingVariableResolver context) {
                            throw new UnsupportedOperationException(
                                    functionCall.getName() + " is not supported in scripts.");
                        }
                    });
        }
        this.scriptModelAdapter = scriptModelAdapter;
    }

    public Script createScript(String operationBody, TypeName typeName, String operationName) {
        return createScript(jclParser.parseString(operationBody), typeName, operationName);
    }

    private Script createScript(JclAction jclAction, TypeName typeName, String operationName, JclScriptBuildingContext<OP> context) {
        ScriptBuilder builder = newScriptBuilder();
        if (typeName != null) {
            NE type = scriptModelAdapter.getType(typeName, false)
                    .orElseThrow(() -> new IllegalStateException("Typename not found: " + typeName));
            OP operation = scriptModelAdapter.getOperation(type, operationName)
                    .orElseThrow(() -> new IllegalStateException("Operation not found: " + operationName));
            context.setOperation(operation);
            List<OPP> operationParameters = scriptModelAdapter.getOperationParameters(operation);

            if (scriptModelAdapter.getOperationReturnType(operation).isPresent()) {
                NE returnType = scriptModelAdapter.getOperationReturnType(operation).get();
                String name = scriptModelAdapter.getOperationReturnName(operation).orElse(OUTPUT);
                builder.withOutput(newScriptInputBuilder()
                        .withTypeName(getExpressionModelAdapter().buildTypeName(returnType).get())
                        .withLowerBound(scriptModelAdapter.getLowerBound(operation))
                        .withUpperBound(scriptModelAdapter.getUpperBound(operation)).withName(name));
            }

            for (OPP parameter : operationParameters) {
                NE parameterType = scriptModelAdapter.getOperationParameterType(parameter).get();
                String parameterName = scriptModelAdapter.getOperationParameterName(parameter);
                if (parameterName == null) {
                    parameterName = INPUT;
                }
                boolean isMany = isMany(scriptModelAdapter.getParameterUpperBound(parameter));
                TypeName parameterTypeName = getExpressionModelAdapter().buildTypeName(parameterType).get();
                ScriptInput input = newScriptInputBuilder().withTypeName(parameterTypeName).withName(parameterName)
                        .withLowerBound(scriptModelAdapter.getParameterLowerBound(parameter))
                        .withUpperBound(scriptModelAdapter.getParameterUpperBound(parameter))
                        .withImmutable(scriptModelAdapter.isImmutableParameter(parameter)).build();
                builder.withInputs(input);
                Variable variable;
                if (isMany) {
                    variable = input.isImmutable()
                            ? newImmutableAwareCollectionVariableBuilder()
                                    .withTypeName(EcoreUtil.copy(parameterTypeName)).withName(parameterName)
                                    .withImmutable(true).build()
                            : newTypedCollectionVariableBuilder().withTypeName(EcoreUtil.copy(parameterTypeName))
                                    .withName(parameterName).build();
                } else {
                    variable = input.isImmutable()
                            ? newImmutableAwareObjectVariableBuilder().withTypeName(EcoreUtil.copy(parameterTypeName))
                                    .withName(parameterName).withImmutable(true).build()
                            : newTypedObjectVariableBuilder().withTypeName(EcoreUtil.copy(parameterTypeName))
                                    .withName(parameterName).build();

                }
                storeObject(variable);
                context.pushVariable(variable);
            }
            Optional<C> thisType = scriptModelAdapter.getOperationThisType(operation);
            if (scriptModelAdapter.isBound(operation) && thisType.isPresent()) {
                TypeName thisTypeName = jqlExpressionBuilder.buildTypeName(thisType.get()).get();
                TypedObjectVariable objectVariable = newTypedObjectVariableBuilder().withTypeName(thisTypeName)
                        .withName("this").build();
                storeObject(objectVariable);
                context.pushVariable(objectVariable);
                ScriptInput thisInstance = newScriptInputBuilder().withTypeName(EcoreUtil.copy(thisTypeName))
                        .withName("this").build();
                builder.withThisInstance(thisInstance);
            }
        }

        List<ScriptStatement> statements = new ArrayList<>();
        if (!jclAction.equals(context.getLastBuiltPart())) {
            for (Statement statement : jclAction.getStatements()) {
                try {
                    statements.addAll(transformStatement(statement, context));
                } catch (JclScriptBuildException e) {
                    context.addError(e.getMessage(), e.getJclObject());
                    log.debug(e.getMessage(), e);
                } catch (Exception e) {
                    context.addError("Error building model from statement. Cause: "
                            + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage()), statement);
                    log.debug(e.getMessage(), e);
                } finally {
                    if (context.getLastBuiltPart() != null) {
                        Set<EObject> objects = new HashSet<>();
                        EObject obj = context.getLastBuiltPart();
                        while (obj != null) {
                            objects.add(obj);
                            obj = obj.eContainer();
                        }
                        if (objects.contains(statement)) {
                            break;
                        }
                    }
                }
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

    private void addError(String message, EObject jclObject, JclScriptBuildingContext<OP> context) {
        context.addError(message, jclObject);
    }

    private boolean storeObject(Variable variable) {
        return jqlExpressionBuilder.getExpressionResource().getContents().add(variable);
    }

    public Script createScript(JclAction jclAction, TypeName typeName, String operationName) {
        return createScript(jclAction, typeName, operationName, new JclScriptBuildingContext<>());
    }

    public PartialScript<OP> createPartialScript(EObject jclPart, TypeName typeName, String operationName) {
        Script script = null;
        JclScriptBuildingContext<OP> context = new JclScriptBuildingContext<>();
        context.setLastBuiltPart(jclPart);
        JclAction jclAction = (JclAction) EcoreUtil.getRootContainer(jclPart);
        try {
            script = createScript(jclAction, typeName, operationName, context);
        } catch (JclScriptBuildException exception) {
            script = exception.getPartialScript();
        }
        return new PartialScript<OP>(script, context);
    }

    public PartialScript<OP> createPartialScript(String operationBody, TypeName typeName, String operationName) {
        return createPartialScript(jclParser.parseString(operationBody), typeName, operationName);
    }

    private void transformBlock(Block block, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        List<ScriptStatement> blockStatements = new ArrayList<>();
        ScriptBlockBuilder builder = newScriptBlockBuilder().withName(block.getTitle());
        if (block.equals(context.getLastBuiltPart())) {
            return;
        }
        context.pushContext(block);
        for (Statement statement : block.getAction().getStatements()) {
            blockStatements.addAll(transformStatement(statement, context));
            if (context.getLastBuiltPart() != null) {
                Set<EObject> objects = new HashSet<>();
                EObject obj = context.getLastBuiltPart();
                while (obj != null) {
                    objects.add(obj);
                    obj = obj.eContainer();
                }
                if (objects.contains(statement)) {
                    break;
                }
            }

        }
        context.popContext();
        builder.withStatements(blockStatements);
        ScriptBlock scriptBlock = builder.build();
        result.add(scriptBlock);
    }

    private TypeName createTypeName(QualifiedName qName) {
        String namespace = !qName.getNamespaceElements().isEmpty() ? String.join("::", qName.getNamespaceElements())
                : null;
        String name = qName.getName();
        TypeNameBuilder typeNameBuilder = newTypeNameBuilder();
        if (namespace != null) {
            typeNameBuilder = typeNameBuilder.withNamespace(namespace);
        }
        // let the expression model adapter resolve to default transfer object before
        // returning the type name
        return scriptModelAdapter.getExpressionModelAdapter().buildTypeName(
                scriptModelAdapter.getExpressionModelAdapter().get(typeNameBuilder.withName(name).build()).get()).get();
    }

    private Expression spawnObjectIfNeeded(Expression source, Optional<TypeName> targetTypeName, EObject jclObject, JclScriptBuildingContext<OP> context) {
        Expression result = source;
        if (source instanceof ObjectExpression && targetTypeName.isPresent()) {
            ObjectExpression sourceObject = (ObjectExpression) source;
            NE sourceType = (NE) sourceObject.getObjectType(getExpressionModelAdapter());
            NE targetType = getExpressionModelAdapter().get(targetTypeName.get()).get();
            if (!sourceType.equals(targetType)) {
                if (JclScriptBuilder.isImmutable(sourceObject)) {
                    throw new IllegalArgumentException("Cannot spawn immutable objects");
                }
                MappedTransferObjectCompatibility compatibility = jqlExpressionBuilder
                        .getMappedTransferObjectTypeCompatibility((TO) sourceType, (TO) targetType);
                if (compatibility == MappedTransferObjectCompatibility.NONE) {
                    addError(String.format("Types are not compatible, source: %s, target: %s",
                            getExpressionModelAdapter().getName(sourceType).orElse(null),
                            getExpressionModelAdapter().getName(targetType).orElse(null)), jclObject, context);
                } else if (compatibility == MappedTransferObjectCompatibility.SUPERTYPE) {
                    addError(String.format("%s is not assignable to %s",
                            getExpressionModelAdapter().getName(sourceType).orElse(null),
                            getExpressionModelAdapter().getName(targetType).orElse(null)), jclObject, context);
                } else {
                    result = newSpawnExpressionBuilder().withTypeName(targetTypeName.get())
                            .withObjectExpression(sourceObject).build();
                }
            }
        }
        return result;
    }

    public ScriptExpressionReference createAssignable(EObject jclObject, JclScriptBuildingContext<OP> context, Optional<TypeName> targetType) {
        if (jclObject instanceof JclExpression) {
            JqlExpression jqlExpression = ((JclExpression) jclObject).getExpression();
            try {
                if (jqlExpression instanceof NavigationExpression) {
                    Expression exp = spawnObjectIfNeeded(createExpression(jqlExpression, jclObject, context),
                            targetType, jclObject, context);
                    ScriptExpressionReference assignable = newScriptExpressionReferenceBuilder().withExpression(exp)
                            .build();
                    return assignable;
                } else {
                    ScriptExpressionReference assignable = newScriptExpressionReferenceBuilder()
                            .withExpression(spawnObjectIfNeeded(createExpression(jqlExpression, jclObject, context),
                                    targetType, jclObject, context))
                            .build();
                    return assignable;
                }
            } catch (JqlExpressionBuildException e) {
                addError(e.getMessage(), jclObject, context);
                return null;
            }
        } else if (jclObject instanceof CreateStatement) {
            NewStatement newStatement = createNewStatement(context, (CreateStatement) jclObject).build();
            return newScriptExpressionReferenceBuilder()
                    .withExpression(spawnObjectIfNeeded(newStatement, targetType, jclObject, context)).build();
        } else if (jclObject instanceof MultiCreate) {
            NewCollection newCollection = createNewCollectionStatement((MultiCreate) jclObject, context).build();
            return newScriptExpressionReferenceBuilder().withExpression(newCollection).build();
        } else {
            addError("Not supported object type for assignment: " + (jclObject == null ? "null" : jclObject.getClass()),
                    jclObject, context);
            return null;
        }
    }

    private NewCollectionBuilder createNewCollectionStatement(MultiCreate multiCreate, JclScriptBuildingContext<OP> context) {
        TypeName typeName = createTypeName(multiCreate.getType());
        NewCollectionBuilder newCollectionBuilder = newNewCollectionBuilder().withName(typeName.getName())
                .withNamespace(typeName.getNamespace()).withImmutable(multiCreate.isImmutable());
        for (JclAssignable assignable : multiCreate.getCreates()) {
            ScriptExpressionReference element = createAssignable(assignable, context,
                    Optional.of(jqlExpressionBuilder.getTypeNameFromResource(multiCreate.getType())));
            if (multiCreate.isImmutable()) {
                if (!isImmutable(element)) {
                    addError("Mutable element added to immutable collection", multiCreate, context);
                }
            } else {
                if (isImmutable(element)) {
                    addError("Immutable element added to mutable collection", multiCreate, context);
                }
            }
            newCollectionBuilder.withElements(element);
        }
        return newCollectionBuilder;
    }

    public static boolean isImmutable(Object element) {
        Object validationBase = getValidationBase(element);
        return validationBase instanceof ImmutableAware && ((ImmutableAware) validationBase).isImmutable();
    }

    private List<ScriptStatement> transformStatement(Statement statement, JclScriptBuildingContext<OP> context) {
        List<ScriptStatement> result = new ArrayList<>();
        try {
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
                transformIf((IfStatement) statement, context, result);
            } else if (statement instanceof WhileStatement) {
                transformWhile((WhileStatement) statement, context, result);
            } else {
                throw new IllegalStateException("Unsupported statement type: " + statement.getClass());
            }
        } catch (Exception e) {
            addError(e.getMessage(), statement, context);
        }
        return result;
    }

    private void transformWhile(WhileStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        JclAssignable jclCondition = statement.getExpression();
        ScriptWhileStatementBuilder builder = newScriptWhileStatementBuilder()
                .withCondition((ScriptExpressionReference) createAssignable(jclCondition, context, Optional.empty()));
        context.pushContext(statement);
        List<ScriptStatement> statements = transformStatement(statement.getStatement(), context);
        context.popContext();
        ScriptWhileStatement whileStatement = builder.withStatement(
                statements.size() == 1 ? statements.get(0) : newScriptBlockBuilder().withStatements(statements).build())
                .build();
        result.add(whileStatement);
    }

    private void transformIf(IfStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        JclAssignable jclCondition = statement.getIf();
        ScriptIfStatementBuilder builder = newScriptIfStatementBuilder()
                .withCondition((ScriptExpressionReference) createAssignable(jclCondition, context, Optional.empty()));
        context.pushContext(statement);
        List<ScriptStatement> thenStatements = transformStatement(statement.getThen(), context);
        context.popContext();
        builder.withIfBranch(thenStatements.size() == 1 ? thenStatements.get(0)
                : newScriptBlockBuilder().withStatements(thenStatements).build());
        if (statement.getElse() != null) {
            context.pushContext(statement);
            List<ScriptStatement> elseStatements = transformStatement(statement.getElse(), context);
            context.popContext();
            builder.withElseBranch(elseStatements.size() == 1 ? elseStatements.get(0)
                    : newScriptBlockBuilder().withStatements(elseStatements).build());
        }
        result.add(builder.build());
    }

    private void transformFor(ForStatement jclFor, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        ReferenceExpression collectionExpression = (ReferenceExpression) createExpression(jclFor.getReferences(),
                jclFor, context);
        NE objectType = (NE) collectionExpression.getObjectType(getExpressionModelAdapter());
        TypeName typeName = getExpressionModelAdapter().buildTypeName(objectType).get();
        ScriptExpressionReference collectionExpressionReference = createExpressionReference(collectionExpression);
        ScriptForStatementBuilder builder = newScriptForStatementBuilder().withReference(collectionExpressionReference);
        Variable variable = createVariable(jclFor.getVariable(), EcoreUtil.copy(typeName), false,
                isImmutable(collectionExpression), jclFor, context);
        context.pushContext(jclFor);
        context.pushVariable(variable);
        List<ScriptStatement> statements = transformStatement(jclFor.getStatement(), context);
        context.popContext();
        builder.withStatement(statements.size() == 1 ? statements.get(0)
                : newScriptBlockBuilder().withStatements(statements).build());
        builder.withVariable(variable);
        result.add(builder.build());
    }

    private void transformCreate(CreateStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        Optional<TypeName> typeName = Optional.of(jqlExpressionBuilder.buildTypeName(statement.getType()));
        ScriptExpressionReference assignable = createAssignable(statement, context, typeName);
        result.add((NewStatement) assignable.getExpression());
    }

    private void transformUnset(UnsetStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        Expression exp = createExpression(statement.getExpression(), statement, context);
        ScriptExpressionReference scriptExpressionReference = createExpressionReference(exp);
        result.add(newScriptUnsetStatementBuilder().withReference(scriptExpressionReference)
                .withEmbedded(isContainment(scriptExpressionReference)).build());
    }

    private void transformDelete(DeleteStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        Expression exp = createExpression(statement.getRight(), statement, context);
        ScriptDeleteStatement deleteStatement = newScriptDeleteStatementBuilder()
                .withReference(createExpressionReference(exp)).build();
        result.add(deleteStatement);
    }

    private void transformReturn(ReturnStatement statement, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        OP operation = context.getOperation();
        Optional<? extends NE> optionalReturnType = scriptModelAdapter.getOperationReturnType(operation);
        if (optionalReturnType.isPresent()) {
            if (statement.getExpression() == null) {
                if (scriptModelAdapter.getLowerBound(operation) == 0) {
                    result.add(newScriptReturnStatementBuilder().build());
                } else {
                    addError("Operation must return with value", statement, context);
                }
            } else {
                NE scriptOutputObjectType = scriptModelAdapter.getOperationReturnType(operation).get();
                ScriptExpressionReference assignable = createAssignable(statement.getExpression(), context,
                        getExpressionModelAdapter().buildTypeName(scriptOutputObjectType));
                Expression outputExpression;
                if (isMany(scriptModelAdapter.getUpperBound(operation))) {
                    // output is effectively a CollectionVariableReference
                    outputExpression = newCollectionVariableReferenceBuilder()
                            .withVariable(newTypedCollectionVariableBuilder()
                                    .withTypeName(
                                            getExpressionModelAdapter().buildTypeName(scriptOutputObjectType).get())
                                    .build())
                            .build();
                } else {
                    // or an ObjectVariableReference
                    outputExpression = newObjectVariableReferenceBuilder().withVariable(newTypedObjectVariableBuilder()
                            .withTypeName(getExpressionModelAdapter().buildTypeName(scriptOutputObjectType).get())
                            .build()).build();
                }
                validateTypeCompatibility(outputExpression, assignable.getExpression(), statement);
                if (!isImmutable(assignable.getExpression())) {
                    ScriptReturnStatement scriptReturn = newScriptReturnStatementBuilder().withValue(assignable)
                            .build();
                    result.add(scriptReturn);
                } else {
                    addError("Cannot return with immutable object.", statement, context);
                }
            }
        } else {
            if (statement.getExpression() != null) {
                addError("Operation must not return any value", statement, context);
            } else {
                result.add(newScriptReturnStatementBuilder().build());
            }
        }
    }

    private void transformExtendedCall(ExtendedCall call, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        if (call.getOperator() != null) {
            Expression leftExpression = createExpression(call.getReference(), call, context);
            switch (call.getOperator()) {
                case "=": {
                    ScriptExpressionReference reference = createExpressionReference(leftExpression);
                    Optional<TypeName> targetType = Optional.of(reference.getExpression())
                            .filter(e -> e instanceof ObjectExpression).map(e -> (ObjectExpression) e)
                            .map(e -> e.getObjectType(getExpressionModelAdapter()))
                            .flatMap(o -> getExpressionModelAdapter().buildTypeName((NE) o));
                    ScriptExpressionReference assignable = createAssignable(call.getRight(), context, targetType);
                    createAssignment(reference, assignable, context, result, call.getRight());
                    break;
                }
                case "+=": {
                    Expression expression;
                    if (call.getRight() instanceof JclExpression) {
                        expression = createExpression(((JclExpression) call.getRight()).getExpression(), call, context);
                    } else if (call.getRight() instanceof CreateStatement) {
                        expression = createNewStatement(context, (CreateStatement) call.getRight()).build();
                    } else if (call.getRight() instanceof MultiCreate) {
                        expression = createNewCollectionStatement((MultiCreate) call.getRight(), context).build();
                    } else {
                        addError("Invalid addition", call, context);
                        break;
                    }
                    ScriptExpressionReference left = createExpressionReference(leftExpression);
                    ScriptExpressionReference right = newScriptExpressionReferenceBuilder().withExpression(expression).build();
                    if (validateModelTypeCompatibility(left, right, call, context) && validateCollectionChange(left, right, call, context)) {
                        result.add(newAddStatementBuilder()
                                           .withReference(left)
                                           .withEmbedded(isContainment(left))
                                           .withValue(right)
                                           .build());
                    }
                    break;
                }
                case "-=": {
                    if (call.getRight() instanceof JclExpression) {
                        Expression expression = createExpression(((JclExpression) call.getRight()).getExpression(), call, context);
                        ScriptExpressionReference left = createExpressionReference(leftExpression);
                        ScriptExpressionReference right = newScriptExpressionReferenceBuilder().withExpression(expression).build();
                        if (validateModelTypeCompatibility(left, right, call, context) && validateCollectionChange(left, right, call, context)) {
                            result.add(newRemoveStatementBuilder()
                                               .withReference(left)
                                               .withEmbedded(isContainment(left))
                                               .withValue(right)
                                               .build());
                        }
                    } else {
                        addError("Invalid subtraction", call, context);
                    }
                    break;
                }
            }
        } else {
            // without an operator this must be an operation call
            Expression expression = createExpression(call.getReference(), call, context);
            if (expression instanceof ScriptOperationCall) {
                result.add(newCallStatementBuilder().withCall((ScriptOperationCall) expression).build());
            } else {
                addError("Invalid expression", call, context);
            }
        }
    }

    private Expression createExpression(JqlExpression jql, EObject jclObject, JclScriptBuildingContext<OP> context) {
        try {
            return jqlExpressionBuilder.createExpression(jql, context);
        } catch (Exception e) {
            addError(e.getMessage(), jclObject, context);
            return null;
        }
    }

    private void transformDeclaration(Declaration declaration, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        // if right side is present, create declaration only if the right side is
        // correct
        if (declaration.getRight() != null) {
            ScriptExpressionReference assignable = createAssignable(declaration.getRight(), context,
                    Optional.of(jqlExpressionBuilder.buildTypeName(declaration.getType().getQName())));
            if (assignable != null) {
                ScriptExpressionReference variableReference = createDeclaredVariableReference(declaration, context,
                        result);
                createAssignment(variableReference, assignable, context, result, declaration);
            }
        } else {
            ScriptExpressionReference variableReference = createDeclaredVariableReference(declaration, context, result);
            if (declaration.isMulti()) {
                // multi declaration without right side will create a collection implicitly
                TypeName typeName = createTypeName(declaration.getType().getQName());
                NewCollectionBuilder newCollectionBuilder = newNewCollectionBuilder().withName(typeName.getName())
                        .withNamespace(typeName.getNamespace());

                createAssignment(variableReference,
                        newScriptExpressionReferenceBuilder().withExpression(newCollectionBuilder.build()).build(),
                        context, result, declaration);
            }
        }
    }

    private boolean isContainment(ScriptExpressionReference scriptReference) {
        boolean result = false;
        Expression expression = scriptReference.getExpression();
        RTE reference = null;
        if (expression instanceof ObjectNavigationExpression) {
            reference = (RTE) ((ObjectNavigationExpression) expression).getReference(getExpressionModelAdapter());
        } else if (expression instanceof CollectionNavigationFromObjectExpression) {
            reference = (RTE) ((CollectionNavigationFromObjectExpression) expression)
                    .getReference(getExpressionModelAdapter());
        }
        result = reference != null && scriptModelAdapter.isContainment(reference);
        return result;
    }

    private void createAssignment(ScriptExpressionReference left, ScriptExpressionReference right, JclScriptBuildingContext<OP> context, List<ScriptStatement> result, EObject jclObject) {
        validateAssignmentType(left, right, jclObject, context);
        AssignStatement assignment = newAssignStatementBuilder().withValue(right).withReference(left)
                .withEmbedded(isContainment(left)).build();
        if (left.getExpression() instanceof NumericExpression) {
            P type = resolvePrimitiveType((NumericExpression) left.getExpression());
            assignment.setIntegerType(getExpressionModelAdapter().isInteger(type));
            if (type != null && getExpressionModelAdapter().isMeasuredType(type)) {
                U unit = getExpressionModelAdapter().getUnitOfType(type).get();
                ModelAdapter.UnitFraction unitRates = getExpressionModelAdapter().getUnitRates(unit);
                assignment.setUnitDividend(unitRates.getDividend());
                assignment.setUnitDivisor(unitRates.getDivisor());
            }
        }
        result.add(assignment);
    }

    private P resolvePrimitiveType(NumericExpression expression) {
        P result;
        if (expression instanceof DecimalVariableReference) {
            result = (P) ((DecimalVariableReference) expression).getVariable()
                    .getObjectType(getExpressionModelAdapter());
        } else if (expression instanceof IntegerVariableReference) {
            result = (P) ((IntegerVariableReference) expression).getVariable()
                    .getObjectType(getExpressionModelAdapter());
        } else if (expression instanceof AttributeSelector) {
            result = ((Optional<P>) ((AttributeSelector) expression).getAttributeType(getExpressionModelAdapter()))
                    .orElse(null);
        } else {
            result = null;
        }
        return result;
    }

    private ScriptExpressionReference createExpressionReference(Expression expression) {
        return newScriptExpressionReferenceBuilder().withExpression(expression).build();
    }

    private Variable createVariable(String name, TypeName typeName, boolean multi, boolean immutable, EObject jclObject, JclScriptBuildingContext<OP> context) {
        Variable variable;
        NE type = getExpressionModelAdapter().get(typeName).orElse(null);
        if (type == null) {
            addError("Unkown type in model: " + typeName, jclObject, context);
            return null;
        }

        if (!getExpressionModelAdapter().isObjectType(type)) {
            P primitiveType = (P) type;
            if (getExpressionModelAdapter().isInteger(primitiveType)) {
                if (getExpressionModelAdapter().isMeasuredType(primitiveType)) {
                    variable = newDecimalVariableBuilder().withTypeName(typeName).withName(name).build();
                } else {
                    variable = newIntegerVariableBuilder().withTypeName(typeName).withName(name).build();
                }
            } else if (getExpressionModelAdapter().isString(primitiveType)) {
                variable = newStringVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isEnumeration(primitiveType)) {
                variable = newEnumerationVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isDecimal(primitiveType)) {
                variable = newDecimalVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isDate(primitiveType)) {
                variable = newDateVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isTimestamp(primitiveType)) {
                variable = newTimestampVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isBoolean(primitiveType)) {
                variable = newBooleanVariableBuilder().withTypeName(typeName).withName(name).build();
            } else if (getExpressionModelAdapter().isCustom(primitiveType)) {
                variable = newCustomVariableBuilder().withTypeName(typeName).withName(name).build();
            } else {
                throw new UnsupportedOperationException("Unsupported type in expression: " + primitiveType);
            }
        } else {
            if (multi) {
                variable = newImmutableAwareCollectionVariableBuilder().withTypeName(typeName).withName(name)
                        .withImmutable(immutable).build();
            } else {
                variable = newImmutableAwareObjectVariableBuilder().withTypeName(typeName).withName(name)
                        .withImmutable(immutable).build();
            }
        }
        storeObject(variable);
        return variable;
    }

    private ModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getExpressionModelAdapter() {
        return scriptModelAdapter.getExpressionModelAdapter();
    }

    private ScriptExpressionReference createDeclaredVariableReference(Declaration declaration, JclScriptBuildingContext<OP> context, List<ScriptStatement> result, EObject jclObject) {
        TypeName declarationTypeName = createTypeName(declaration.getType().getQName());
        Variable variable = createVariable(declaration.getName(), declarationTypeName, declaration.isMulti(),
                declaration.isImmutable(), jclObject, context);
        context.pushVariable(variable);
        result.add(newScriptDeclarationBuilder().withVariable(variable).build());
        Expression variableReference = createVariableReference(variable);
        return newScriptExpressionReferenceBuilder().withExpression(variableReference).build();
    }

    private Expression createVariableReference(Variable variable) {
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
            if (variable instanceof ImmutableAwareCollectionVariable) {
                return ImmutableBuilders.newImmutableAwareCollectionVariableReferenceBuilder()
                        .withVariable((CollectionVariable) variable)
                        .withImmutable(((ImmutableAwareCollectionVariable) variable).isImmutable())
                        .build();
            } else {
                return newCollectionVariableReferenceBuilder().withVariable((CollectionVariable) variable).build();
            }
        } else if (variable instanceof ObjectVariable) {
            if (variable instanceof ImmutableAwareObjectVariable) {
                return newImmutableAwareObjectVariableReferenceBuilder()
                        .withVariable((ObjectVariable) variable)
                        .withImmutable(((ImmutableAwareObjectVariable) variable).isImmutable())
                        .build();
            } else {
                return newObjectVariableReferenceBuilder().withVariable((ObjectVariable) variable).build();
            }
        } else {
            throw new UnsupportedOperationException("Unsupported type in expression: " + variable.getClass());
        }
    }

    private ScriptExpressionReference createDeclaredVariableReference(Declaration declaration, JclScriptBuildingContext<OP> context, List<ScriptStatement> result) {
        if (declaration.getType() == null || declaration.getType().getQName() == null) {
            addError("No type in statement", declaration, context);
            return null;
        }
        return createDeclaredVariableReference(declaration, context, result, declaration);
    }

    private boolean validateModelTypeCompatibility(ScriptExpressionReference left, ScriptExpressionReference right, ExtendedCall jclObject, JclScriptBuildingContext<OP> context) {
        C leftObjectType = (C) left.getObjectType(getExpressionModelAdapter());
        C rightObjectType = (C) right.getObjectType(getExpressionModelAdapter());
        if (leftObjectType == null || rightObjectType == null) {
            addError("Invalid expression", jclObject, context);
            return false;
        }
        if (!(leftObjectType.equals(rightObjectType) ||
                getExpressionModelAdapter().getSuperTypes(rightObjectType).contains(leftObjectType))) {
            String leftName = getExpressionModelAdapter().getName(leftObjectType).orElse(leftObjectType.toString());
            String rightName = getExpressionModelAdapter().getName(rightObjectType).orElse(rightObjectType.toString());
            addError(leftName + " and " + rightName + " are incompatible types", jclObject, context);
            return false;
        }
        return true;
    }

    private void validateTypeCompatibility(Expression leftExpression, Expression rightExpression, EObject jclObject) {
        String error = null;
        if (leftExpression == null || rightExpression == null) {
            return;
        }
        List<Class<? extends Expression>> validatedTypes = Arrays.asList(LogicalExpression.class,
                EnumerationExpression.class, CustomExpression.class, DateExpression.class, DecimalExpression.class,
                IntegerExpression.class, StringExpression.class, TimestampExpression.class, ObjectExpression.class,
                CollectionExpression.class);
        for (Iterator<Class<? extends Expression>> iterator = validatedTypes.iterator(); iterator.hasNext()
                && error == null;) {
            Class<? extends Expression> type = iterator.next();
            if (type.isAssignableFrom(leftExpression.getClass())) {
                if (!areCompatibleTypes(type, rightExpression.getClass())) {
                    error = String.format("Expected %s, got %s", type.getSimpleName(),
                            rightExpression.getClass().getSimpleName());
                } else if (!areCompatibleObjectTypes(leftExpression, rightExpression)) {
                    Function<Expression, String> detailFunction = (e) -> {
                        if (e instanceof ObjectExpression) {
                            NE objectType = (NE) ((ObjectExpression) e).getObjectType(getExpressionModelAdapter());
                            return " of " + getExpressionModelAdapter().buildTypeName(objectType).get();
                        } else if (e instanceof CollectionExpression) {
                            NE objectType = (NE) ((CollectionExpression) e).getObjectType(getExpressionModelAdapter());
                            return " of " + getExpressionModelAdapter().buildTypeName(objectType).get();
                        } else {
                            return "";
                        }
                    };
                    error = String.format("Expected %s%s, got %s%s", type.getSimpleName(),
                            detailFunction.apply(leftExpression), rightExpression.getClass().getSimpleName(),
                            detailFunction.apply(rightExpression));
                }
            }
        }
        if (error != null) {
            throw new JclScriptBuildException(error, jclObject);
        }
    }

    private void validateAssignmentType(ScriptExpressionReference left, ScriptExpressionReference right, EObject jclObject, JclScriptBuildingContext<OP> context) {
        String error = null;
        validateTypeCompatibility(left.getExpression(), right.getExpression(), jclObject);
        Expression validatedLeft = left.getExpression();
        if (!validateImmutable(validatedLeft, right.getExpression())) {
            error = String.format("Invalid operation with immutable object (%s, %s)", left, right);
        }
        if (error != null) {
            addError(error, jclObject, context);
        }
    }

    private boolean validateImmutable(Object left, Expression right) {
        Object validatedLeft = getValidationBase(left);
        boolean leftImmutable = validatedLeft instanceof ImmutableAware
                && ((ImmutableAware) validatedLeft).isImmutable();
        boolean rightImmutable = right instanceof ImmutableAware && ((ImmutableAware) right).isImmutable();
        boolean bothImmutable = leftImmutable && rightImmutable;
        boolean valid = bothImmutable || (!leftImmutable && !rightImmutable);
        valid = valid && validateImmutableSelector(validatedLeft);
        return valid;
    }

    private static Object getValidationBase(Object left) {
        Object validatedLeft;
        if (left instanceof ScriptExpressionReference) {
            return getValidationBase(((ScriptExpressionReference) left).getExpression());
        } else if (left instanceof ObjectVariableReference) {
            validatedLeft = ((ObjectVariableReference) left).getVariable();
        } else if (left instanceof CollectionVariableReference) {
            validatedLeft = ((CollectionVariableReference) left).getVariable();
        } else if (left instanceof AttributeSelector) {
            validatedLeft = getValidationBase(((AttributeSelector) left).getObjectExpression());
        } else if (left instanceof ObjectNavigationExpression) {
            validatedLeft = getValidationBase(((ObjectNavigationExpression) left).getObjectExpression());
        } else if (left instanceof ObjectNavigationFromCollectionExpression) {
            validatedLeft = getValidationBase(
                    ((ObjectNavigationFromCollectionExpression) left).getCollectionExpression());
        } else if (left instanceof CollectionNavigationFromObjectExpression) {
            validatedLeft = getValidationBase(((CollectionNavigationFromObjectExpression) left).getObjectExpression());
        } else if (left instanceof CollectionNavigationFromCollectionExpression) {
            validatedLeft = getValidationBase(
                    ((CollectionNavigationFromCollectionExpression) left).getCollectionExpression());
        } else {
            validatedLeft = left;
        }
        return validatedLeft;
    }

    private boolean validateImmutableSelector(Object left) {
        boolean valid = true;
        if (left instanceof AttributeSelector || left instanceof ReferenceSelector) {
            Object validatedLeft = getValidationBase(left);
            valid = !(validatedLeft instanceof ImmutableAware && ((ImmutableAware) validatedLeft).isImmutable());
        }
        return valid;
    }

    private boolean areCompatibleTypes(Class<? extends Expression> left, Class<? extends Expression> right) {
        return left.isAssignableFrom(right)
                || (DecimalExpression.class.isAssignableFrom(left) && IntegerExpression.class.isAssignableFrom(right));
    }

    private boolean areCompatibleObjectTypes(Expression left, Expression right) {
        if (left instanceof ObjectExpression) {
            C leftObjectType = (C) ((ObjectExpression) left).getObjectType(getExpressionModelAdapter());
            C rightObjectType = (C) ((ObjectExpression) right).getObjectType(getExpressionModelAdapter());
            return leftObjectType.equals(rightObjectType)
                    || getExpressionModelAdapter().getSuperTypes(rightObjectType).contains(leftObjectType)
                    || mappedToSameEntityType(leftObjectType, rightObjectType);
        } else if (left instanceof CollectionExpression) {
            C leftObjectType = (C) ((CollectionExpression) left).getObjectType(getExpressionModelAdapter());
            C rightObjectType = (C) ((CollectionExpression) right).getObjectType(getExpressionModelAdapter());
            return leftObjectType.equals(rightObjectType)
                    || getExpressionModelAdapter().getSuperTypes(rightObjectType).contains(leftObjectType);
        }
        return true;
    }

    private boolean mappedToSameEntityType(C leftObjectType, C rightObjectType) {
        boolean result = false;
        EList<TO> allMappedTransferObjectTypes = getExpressionModelAdapter().getAllMappedTransferObjectTypes();
        if (allMappedTransferObjectTypes.contains(leftObjectType)
                && allMappedTransferObjectTypes.contains(rightObjectType)) {
            TO leftTo = (TO) leftObjectType;
            TO rightTo = (TO) rightObjectType;
            result = getExpressionModelAdapter().getMappedEntityType(leftTo)
                    .equals(getExpressionModelAdapter().getMappedEntityType(rightTo));
        }
        return result;
    }

    private boolean validateCollectionChange(ScriptExpressionReference left, ScriptExpressionReference right, EObject jclObject, JclScriptBuildingContext<OP> context) {
        String error = null;
        Expression leftExpression = left.getExpression();
        if (!(leftExpression instanceof CollectionExpression)) {
            error = "Collection expected";
        } else {
            if (!validateImmutableSelector(leftExpression)) {
                error = "Immutable selector";
            }
        }
        if (error != null) {
            addError(error, jclObject, context);
            return false;
        }
        return true;
    }

    private boolean isMany(int upperBound) {
        return upperBound == -1 || upperBound > 1;
    }

    private NewStatementBuilder createNewStatement(JclScriptBuildingContext<OP> context, CreateStatement createStatement) {
        // this will be a transfer object's type name
        TypeName newTypeName = createTypeName(createStatement.getType());
        TO createdType = (TO) getExpressionModelAdapter().get(newTypeName).orElseThrow(
                () -> new JclScriptBuildException("Unknown type to create: " + newTypeName, createStatement));
        NewStatementBuilder newStatementBuilder = newNewStatementBuilder().withName(newTypeName.getName())
                .withNamespace(newTypeName.getNamespace()).withImmutable(createStatement.isImmutable());
        Collection<String> requiredParams = new HashSet<>();
        requiredParams.addAll(getExpressionModelAdapter().getTransferAttributes(createdType).stream()
                .filter(ta -> getScriptModelAdapter().isRequiredTransferAttribute(ta))
                .map(ta -> getExpressionModelAdapter().getName(ta).get()).collect(Collectors.toSet()));
        ;
        requiredParams.addAll(getExpressionModelAdapter().getTransferRelations(createdType).stream()
                .filter(tr -> getScriptModelAdapter().isRequiredTransferRelation(tr))
                .map(tr -> getExpressionModelAdapter().getName(tr).get()).collect(Collectors.toSet()));
        if (createStatement.getValue() != null) {
            String defaultConstructorParam = scriptModelAdapter.getDefaultConstructorAttribute(createdType)
                    .orElseGet(() -> scriptModelAdapter.getDefaultConstructorReference(createdType).orElseThrow(
                            () -> new JclScriptBuildException("No single parameter constructor is possible",
                                    createStatement)));
            addCreateParameter(context, createStatement, newTypeName, createdType, newStatementBuilder,
                    defaultConstructorParam, createStatement.getValue());
            requiredParams.remove(defaultConstructorParam);
        } else if (!createStatement.getAssignments().isEmpty()) {
            for (CreateParameter assignment : createStatement.getAssignments()) {
                String attributeName = assignment.getName();
                JclAssignable jclAssignable = assignment.getRight();
                addCreateParameter(context, createStatement, newTypeName, createdType, newStatementBuilder,
                        attributeName, jclAssignable);
                requiredParams.remove(attributeName);
            }
        }
        if (!requiredParams.isEmpty()) {
            addError("Required parameters not defined: " + String.join(", ", requiredParams), createStatement, context);
        }
        return newStatementBuilder;
    }

    private void addCreateParameter(JclScriptBuildingContext<OP> context, CreateStatement createStatement, TypeName newTypeName, TO createdType, NewStatementBuilder newStatementBuilder, String attributeName, JclAssignable jclAssignable) {

        Optional<? extends TR> optionalReference = getExpressionModelAdapter().getTransferRelation(createdType,
                attributeName);
        if (optionalReference.isPresent()) {
            // TODO validate reference type
            TR reference = optionalReference.get();
            TO referenceType = getExpressionModelAdapter().getTransferRelationTarget(reference);
            ScriptExpressionReference assignable = createAssignable(jclAssignable, context,
                    getExpressionModelAdapter().buildTypeName(referenceType));
            NewStatementParameter newStatementParameter = newNewStatementParameterBuilder().withName(attributeName)
                    .withValue(assignable).build();
            newStatementBuilder.withParameters(newStatementParameter);
        } else {
            EObject jclObject;
            if (createStatement.getValue() != null) {
                jclObject = createStatement.getValue();
            } else {
                jclObject = createStatement.getAssignments().stream().filter(p -> p.getName().equals(attributeName))
                        .findAny().get();
            }
            TA attribute = getExpressionModelAdapter().getTransferAttribute(createdType, attributeName).orElse(null);
            if (attribute == null) {
                addError(String.format("Unknown attribute '%s' for type '%s'", attributeName, newTypeName), jclObject,
                        context);
            } else {
                P attributeType = getExpressionModelAdapter().getTransferAttributeType(attribute);
                if (attributeType == null) {
                    addError(String.format("Unknown attribute type for %s", attribute), jclObject, context);
                    // TODO validate attribute type
                } else {
                    ScriptExpressionReference assignable = createAssignable(jclAssignable, context, Optional.empty());
                    NewStatementParameter newStatementParameter = newNewStatementParameterBuilder()
                            .withName(attributeName).withValue(assignable).build();
                    newStatementParameter.setIntegerType(getExpressionModelAdapter().isInteger(attributeType));
                    if (getExpressionModelAdapter().isMeasuredType(attributeType)) {
                        U unit = getExpressionModelAdapter().getUnitOfType(attributeType).get();
                        ModelAdapter.UnitFraction unitRates = getExpressionModelAdapter().getUnitRates(unit);
                        newStatementParameter.setUnitDividend(unitRates.getDividend());
                        newStatementParameter.setUnitDivisor(unitRates.getDivisor());
                    }
                    newStatementBuilder.withParameters(newStatementParameter);
                }
            }
        }
    }

    public ScriptModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> getScriptModelAdapter() {
        return scriptModelAdapter;
    }

}
