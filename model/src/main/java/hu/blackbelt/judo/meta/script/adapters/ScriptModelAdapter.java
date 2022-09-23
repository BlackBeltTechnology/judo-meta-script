package hu.blackbelt.judo.meta.script.adapters;

/*-
 * #%L
 * JUDO :: Script :: Model :: Eclipse plugin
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

import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;

import java.util.List;
import java.util.Optional;

public interface ScriptModelAdapter<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U, OP, OPP> {

    ModelAdapter<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> getExpressionModelAdapter();

    Optional<? extends OP> getOperation(NE clazz, String operationName);

    Optional<? extends NE> getOperationReturnType(OP operation);

    List<OPP> getOperationParameters(OP operation);

    Optional<? extends NE> getOperationParameterType(OPP operationParameter);

    String getOperationParameterName(OPP operationParameter);

    int getParameterLowerBound(OPP parameter);

    int getParameterUpperBound(OPP parameter);

    boolean isImmutableParameter(OPP parameter);

    boolean isContainment(RTE reference);

    int getLowerBound(OP operation);

    int getUpperBound(OP operation);

    boolean isBound(OP operation);

    Optional<C> getOperationThisType(OP operation);

    Optional<String> getDefaultConstructorReference(TO clazz);

    Optional<String> getDefaultConstructorAttribute(TO clazz);

    Optional<? extends NE> getType(TypeName elementName, boolean resolveDefaultTransferObject);

    Optional<String> getOperationReturnName(OP operation);

    boolean isRequiredTransferAttribute(TA attribute);

    boolean isRequiredTransferRelation(TR relation);

    Optional<? extends PTE> getPrimitiveQuery(NE clazz, String queryName);

    Optional<? extends RTE> getComplexQuery(NE clazz, String queryName);

    String getPrimitiveQueryParameterName(PTE operationParameter);

    String getComplexQueryParameterName(RTE operationParameter);

}
