package hu.blackbelt.judo.meta.script.builder.jcl;

/*-
 * #%L
 * JUDO :: Script :: Model :: JCL builder
 * %%
 * Copyright (C) 2018 - 2022 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;
import hu.blackbelt.judo.meta.expression.variable.Variable;
import org.eclipse.emf.ecore.EObject;

import java.util.*;

public class JclScriptBuildingContext<OP> implements ExpressionBuildingVariableResolver {

    private final List<JclScriptBuildingError> errors = new ArrayList<>();
    private OP operation;
    private EObject lastBuiltPart;
    private JclContextGraphNode currentContext;
    private Map<EObject, JclContextGraphNode> contextCreatorMap = new HashMap<>();
    private String contextNamespace;

    public static class JclContextGraphNode extends JqlExpressionBuildingContext {
        private JclContextGraphNode parent;

        public JclContextGraphNode(JclContextGraphNode parent) {
            this.parent = parent;
        }

        public Optional<Variable> resolveVariable(String name) {
            Optional<Variable> optional = super.resolveVariable(name);
            if (!optional.isPresent() && parent != null) {
                optional = parent.resolveVariable(name);
            }
            return optional;
        }

        public Collection<Variable> getVariables() {
            Collection<Variable> result = new ArrayList<>();
            result.addAll(super.getVariables());
            if (parent != null) {
                result.addAll(parent.getVariables());
            }
            return result;
        }

        public JclContextGraphNode getParent() {
            return parent;
        }

        @Override
        public boolean resolveOnlyCurrentLambdaScope() {
            return false;
        }
    }

    public void addError(String description, EObject jclObject) {
        errors.add(new JclScriptBuildingError(description, jclObject));
    }

    public JclScriptBuildingContext() {
        pushContext();
    }

    public List<JclScriptBuildingError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    private void pushContext() {
        this.currentContext = new JclContextGraphNode(currentContext);
    }

    /**
     *
     * @param contextCreator The object which yields in creating the new context.
     */
    public void pushContext(EObject contextCreator) {
        pushContext();
        contextCreatorMap.put(contextCreator, currentContext);
    }

    public JclContextGraphNode findContextForCreator(EObject contextCreator) {
        EObject contextCreatorCandidate = contextCreator;
        JclContextGraphNode scopedContext = null;
        while (contextCreatorCandidate != null && scopedContext == null) {
            scopedContext = contextCreatorMap.get(contextCreatorCandidate);
            contextCreatorCandidate = contextCreatorCandidate.eContainer();
        }
        return scopedContext != null ? scopedContext : currentContext;
    }

    public ExpressionBuildingVariableResolver popContext() {
        ExpressionBuildingVariableResolver currentResolver = currentContext;
        currentContext = currentContext.parent;
        return currentResolver;
    }

    public ExpressionBuildingVariableResolver getCurrentContext() {
        return currentContext;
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
            throw new IllegalStateException(String.format("Variable %s already defined", Optional.ofNullable(variable.getHumanName()).orElse(variable.getName())));
        }
        getCurrentContext().pushVariable(variable);
    }

    @Override
    public Variable popVariable() {
        return getCurrentContext().popVariable();
    }

    @Override
    public Optional<Variable> resolveVariable(String name) {
        return this.currentContext.resolveVariable(name);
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
    public void setInputParameterType(Object inputParameterType) {
        throw new UnsupportedOperationException("Input parameter type should be defined during transformation based on parsed parameters!");
    }

    @Override
    public Object getInputParameterType() {
        throw new UnsupportedOperationException("Input parameter type is defined during transformation based on parsed parameters!");
    }

    @Override
    public Optional<String> getContextNamespace() {
        return Optional.ofNullable(contextNamespace);
    }

    @Override
    public void setContextNamespace(String contextNamespace) {
        this.contextNamespace = contextNamespace;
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
        return currentContext.getVariables();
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

    @Override
    public boolean resolveOnlyCurrentLambdaScope() {
        return false;
    }

    @Override
    public void pushVariableScope() {
        getCurrentContext().pushVariableScope();
    }

    @Override
    public void popVariableScope() {
        getCurrentContext().popVariableScope();
    }


}
