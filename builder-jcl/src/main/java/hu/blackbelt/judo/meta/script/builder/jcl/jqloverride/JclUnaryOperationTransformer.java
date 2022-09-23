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

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.ObjectExpression;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.operation.JqlUnaryOperationTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.JqlExpression;
import hu.blackbelt.judo.meta.jql.jqldsl.UnaryOperation;

import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareCollectionExpressionBuilder;
import static hu.blackbelt.judo.meta.script.immutable.util.builder.ImmutableBuilders.newImmutableAwareObjectExpressionBuilder;

public class JclUnaryOperationTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U> extends JqlUnaryOperationTransformer<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    public static final String IMMUTABLE = "immutable";
    public static final String MUTABLE = "mutable";

    public JclUnaryOperationTransformer(JqlTransformers jqlTransformers) {
        super(jqlTransformers);
    }

    @Override
    protected Expression doTransform(UnaryOperation unaryOperation, ExpressionBuildingVariableResolver context) {
        if (unaryOperation.getOperator().equals(IMMUTABLE) || unaryOperation.getOperator().equals(MUTABLE)) {
            Expression transformed = jqlTransformers.transform(unaryOperation.getOperand(), context);
            return wrapExpression(unaryOperation, transformed);
        } else {
            return super.doTransform(unaryOperation, context);
        }
    }

    public static Expression wrapExpression(UnaryOperation unaryOperation, Expression transformed) {
        if (transformed instanceof CollectionExpression) {
            return newImmutableAwareCollectionExpressionBuilder()
                    .withExpression((CollectionExpression)transformed)
                    .withImmutable(unaryOperation.getOperator().equals(IMMUTABLE))
                    .build();
        } else if (transformed instanceof ObjectExpression) {
            return newImmutableAwareObjectExpressionBuilder()
                    .withExpression((ObjectExpression)transformed)
                    .withImmutable(unaryOperation.getOperator().equals(IMMUTABLE))
                    .build();
        } else {
            throw new IllegalArgumentException("Immutable/mutable is not valid for " + transformed);
        }
    }
}
