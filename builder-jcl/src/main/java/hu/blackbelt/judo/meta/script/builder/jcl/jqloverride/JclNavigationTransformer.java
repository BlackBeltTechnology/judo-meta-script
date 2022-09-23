package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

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
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer.JqlFeatureTransformResult;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationTransformer;
import hu.blackbelt.judo.meta.expression.variable.*;
import hu.blackbelt.judo.meta.jql.jqldsl.*;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareCollectionVariable;
import hu.blackbelt.judo.meta.script.immutable.ImmutableAwareObjectVariable;
import hu.blackbelt.judo.meta.script.util.builder.ActorReferenceBuilder;
import hu.blackbelt.judo.meta.script.util.builder.TypeReferenceBuilder;

import java.util.NoSuchElementException;

import static hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder.getTypeNameOf;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclUnaryOperationTransformer.wrapExpression;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareCollectionVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectVariableReferenceBuilder;

public class JclNavigationTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP>
        extends JqlNavigationTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {
    private final JclNavigationFeatureTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> featureTransformer;

    public JclNavigationTransformer(JclScriptBuilder<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U, OP, OPP> jclScriptBuilder, JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlTransformers) {
        super(jqlTransformers);
        featureTransformer = new JclNavigationFeatureTransformer<>(jqlTransformers, jclScriptBuilder);
    }

    @Override
    protected JqlFeatureTransformResult<C> findBase(JqlExpression jqlExpression, ExpressionBuildingVariableResolver context) {
        JqlFeatureTransformResult<C> result = null;
        if (jqlExpression instanceof UnaryOperation) {
            UnaryOperation operation = (UnaryOperation) jqlExpression;
            JqlFeatureTransformResult<C> defaultResult = findBase(operation.getOperand(), context);
            Expression newBase = wrapExpression(operation, defaultResult.baseExpression);
            result = new JqlFeatureTransformResult<>(defaultResult.navigationBase, newBase);
        } else if (jqlExpression instanceof SpawnOperation) {
            SpawnOperation spawn = (SpawnOperation) jqlExpression;
            QualifiedName qualifiedName = spawn.getType();
            TypeName typeName = getTypeNameOf(
                    qualifiedName,
                    () -> jqlTransformers.getTypeNameFromResource(context.getContextNamespace().get(), qualifiedName.getName()),
                    () -> jqlTransformers.getTypeNameFromResource(qualifiedName));
            NE type = getModelAdapter().get(typeName)
                    .orElseThrow(() -> new NoSuchElementException("No such element: " + typeName));
            result = new JqlFeatureTransformResult<>((C) type, jqlTransformers.transform(spawn, context));
        } else if (jqlExpression instanceof NavigationExpression) {
            NavigationExpression navigation = (NavigationExpression) jqlExpression;
            if (navigation.getBase() == null) {
                QualifiedName qualifiedName = navigation.getQName();
                TypeName typeName = null;
                try {
                    typeName = getTypeNameOf(
                            qualifiedName,
                            () -> jqlTransformers.getTypeNameFromResource(context.getContextNamespace().get(), qualifiedName.getName()),
                            () -> jqlTransformers.getTypeNameFromResource(qualifiedName));
                } catch (Exception ignored) { } // probably can be found with jql findBase
                if (typeName != null) {
                    final TypeName usedTypeName = typeName;
                    NE type = getModelAdapter().get(typeName)
                            .orElseThrow(() -> new NoSuchElementException("No such element: " + usedTypeName));
                    if (getModelAdapter().getAllActorTypes().contains(type)) {
                        result = new JqlFeatureTransformResult<>((C) type,
                                ActorReferenceBuilder.create().withTypeName(typeName).build());
                        result = getFeatureTransformer().transform(navigation.getFeatures(), result.baseExpression,
                                result.navigationBase, context);
                    } else if (getModelAdapter().getAllUnmappedTransferObjectTypes().contains(type)) {
                        result = new JqlFeatureTransformResult<>((C) type,
                                TypeReferenceBuilder.create().withTypeName(typeName).build());
                        result = getFeatureTransformer().transform(navigation.getFeatures(), result.baseExpression,
                                result.navigationBase, context);
                    }
                }
            }
        }
        if (result == null) {
            result = super.findBase(jqlExpression, context);
        }
        return result;
    }

    @Override
    protected JqlFeatureTransformResult<C> createVariableReference(Variable baseVariable, Expression defaultBaseExpression) {
        JqlFeatureTransformResult<C> result = super.createVariableReference(baseVariable, defaultBaseExpression);
        if (baseVariable instanceof ImmutableAwareObjectVariable) {
            result.baseExpression = newImmutableAwareObjectVariableReferenceBuilder()
                    .withVariable((ObjectVariable) baseVariable)
                    .withImmutable(((ImmutableAwareObjectVariable) baseVariable).isImmutable())
                    .build();
        } else if (baseVariable instanceof ImmutableAwareCollectionVariable) {
            result.baseExpression = newImmutableAwareCollectionVariableReferenceBuilder()
                    .withVariable((CollectionVariable) baseVariable)
                    .withImmutable(((ImmutableAwareCollectionVariable) baseVariable).isImmutable())
                    .build();
        }
        return result;
    }

    @Override
    public JqlNavigationFeatureTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getFeatureTransformer() {
        return featureTransformer;
    }
}
