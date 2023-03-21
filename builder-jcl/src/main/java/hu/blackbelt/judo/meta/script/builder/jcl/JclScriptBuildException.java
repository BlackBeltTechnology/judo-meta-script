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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.script.Script;

public class JclScriptBuildException extends RuntimeException {

    private final EObject jclObject;
    private final List<JclScriptBuildingError> errors = new ArrayList<>();
    private final Script partialScript;

    public Script getPartialScript() {
        return partialScript;
    }

    public EObject getJclObject() {
        return jclObject;
    }

    public JclScriptBuildException(String message, EObject jclObject) {
        this(message, null, jclObject);
    }

    public JclScriptBuildException(String message, Throwable cause, EObject jclObject) {
        super(message, cause);
        this.jclObject = jclObject;
        this.partialScript = null;
    }

    public JclScriptBuildException(Script partialScript, List<JclScriptBuildingError> errors) {
        super("Errors during building script: " + errors);
        this.jclObject = null;
        this.partialScript = partialScript;
        this.errors.addAll(errors);
    }

    public List<JclScriptBuildingError> getErrors() {
        return errors;
    }

}
