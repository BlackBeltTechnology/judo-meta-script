package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;
import hu.blackbelt.judo.meta.expression.variable.Variable;
import org.eclipse.emf.ecore.EObject;

import java.util.*;
import java.util.stream.Collectors;

import static java.lang.Boolean.FALSE;

public class JclScriptBuildingContext<OP> implements ExpressionBuildingVariableResolver {

	private final List<JclScriptBuildingError> errors = new ArrayList<>();
	private final Deque<ExpressionBuildingVariableResolver> expressionBuildingVariableResolvers = new ArrayDeque<>();
	private OP operation;
	private EObject lastBuiltPart;

	public void addError(String description, EObject jclObject) {
		errors.add(new JclScriptBuildingError(description, jclObject));
	}

	public JclScriptBuildingContext() {
		pushContext();
	}

	public List<JclScriptBuildingError> getErrors() {
		return Collections.unmodifiableList(errors);
	}

	public void pushContext() {
		this.expressionBuildingVariableResolvers.push(new JqlExpressionBuildingContext());
	}

	public ExpressionBuildingVariableResolver popContext() {
		return this.expressionBuildingVariableResolvers.pop();
	}

	public ExpressionBuildingVariableResolver getCurrentContext() {
		return this.expressionBuildingVariableResolvers.peek();
	}

	@Override
	public void pushAccessor(Object accessor) {
		getCurrentContext().pushAccessor(accessor);
	}

	@Override
	public void popAccessor() {
		getCurrentContext().popAccessor();
	}

	@Override
	public boolean containsAccessor(Object accessor) {
		return getCurrentContext().containsAccessor(accessor);
	}

	@Override
	public void pushVariable(Variable variable) {
		if (resolveVariable(variable.getName()).isPresent()) {
			throw new IllegalStateException(String.format("Variable %s already defined", variable.getName()));
		}
		getCurrentContext().pushVariable(variable);
	}

	@Override
	public Variable popVariable() {
		return getCurrentContext().popVariable();
	}

	@Override
	public Optional<Variable> resolveVariable(String name) {
		return expressionBuildingVariableResolvers.stream().map(context -> context.resolveVariable(name)).filter(Optional::isPresent).findFirst().orElse(Optional.empty());
	}

	@Override
	public void pushBase(Object base) {
		getCurrentContext().pushBase(base);
	}

	@Override
	public Object popBase() {
		return getCurrentContext().popBase();
	}

	@Override
	public Object peekBase() {
		return getCurrentContext().peekBase();
	}

	@Override
	public void pushBaseExpression(Expression baseExpression) {
		getCurrentContext().pushBaseExpression(baseExpression);
	}

	@Override
	public Expression popBaseExpression() {
		return getCurrentContext().popBaseExpression();
	}

	@Override
	public Expression peekBaseExpression() {
		return getCurrentContext().peekBaseExpression();
	}

	public void setOperation(OP operation) {
		this.operation = operation;
	}

	public OP getOperation() {
		return operation;
	}

	@Override
	public Collection<Variable> getVariables() {
		return expressionBuildingVariableResolvers.stream().flatMap(context -> context.getVariables().stream()).collect(Collectors.toList());

	}

	public void setLastBuiltPart(EObject jclPart) {
		this.lastBuiltPart = jclPart;
	}

	public EObject getLastBuiltPart() {
		return lastBuiltPart;
	}

	@Override
	public void removeVariable(Variable variable) {
		getCurrentContext().removeVariable(variable);
	}
}
