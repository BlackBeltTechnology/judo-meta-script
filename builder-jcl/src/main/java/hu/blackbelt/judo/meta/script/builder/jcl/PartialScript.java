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

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildingContext.JclContextGraphNode;

public class PartialScript<OP> {

    private final Script script;
    private final JclScriptBuildingContext<OP> context;
    private ExpressionBuildingVariableResolver scopedContext;

    public PartialScript(Script script, JclScriptBuildingContext<OP> context) {
        this.script = script;
        this.context = context;
        if (context.getLastBuiltPart() != null) {
            EObject contextCreatorCandidate = context.getLastBuiltPart();
            scopedContext = context.findContextForCreator(contextCreatorCandidate);
        }
    }

    public Script getScript() {
        return script;
    }

    public JclScriptBuildingContext<OP> getContext() {
        return context;
    }

    public ExpressionBuildingVariableResolver getScopedContext() {
        return scopedContext != null ? scopedContext : context;
    }

}
