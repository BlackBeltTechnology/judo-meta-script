package hu.blackbelt.judo.meta.script.runtime;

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

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonMap;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collection;

import org.eclipse.epsilon.common.util.UriUtil;

import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;

public class ScriptEpsilonValidator {

    public static void validateScript(Log log,
                                   ScriptModel scriptModel,
                                   URI scriptRoot) throws ScriptExecutionException, URISyntaxException {
        validateScript(log, scriptModel, scriptRoot, emptyList(), emptyList());
    }

    public static void validateScript(Log log,
                                   ScriptModel scriptModel,
                                   URI scriptRoot,
                                   Collection<String> expectedErrors,
                                   Collection<String> expectedWarnings) throws ScriptExecutionException, URISyntaxException {

        ExecutionContext executionContext = executionContextBuilder()
                .log(log)
                .resourceSet(scriptModel.getResourceSet())
                .metaModels(emptyList())
                .modelContexts(Arrays.asList(
                        wrappedEmfModelContextBuilder()
                                .log(log)
                                .name("SCRIPT")
                                .validateModel(false)
                                .resource(scriptModel.getResource())
                                .build()))
                .injectContexts(singletonMap("scriptUtils", new ScriptUtils()))
                .build();

        try {
            // run the model / metadata loading
            executionContext.load();

            // Transformation script
            executionContext.executeProgram(
                    evlExecutionContextBuilder()
                            .source(UriUtil.resolve("script.evl", scriptRoot))
                            .expectedErrors(expectedErrors)
                            .expectedWarnings(expectedWarnings)
                            .build());

        } finally {
            executionContext.commit();
            try {
                executionContext.close();
            } catch (Exception e) {
            }
        }
    }

    public static URI calculateScriptValidationScriptURI() throws URISyntaxException {
        URI scriptRoot = ScriptModel.class.getProtectionDomain().getCodeSource().getLocation().toURI();
        if (scriptRoot.toString().endsWith(".jar")) {
            scriptRoot = new URI("jar:" + scriptRoot.toString() + "!/validations/");
        } else if (scriptRoot.toString().startsWith("jar:bundle:")) {
            // bundle://37.0:0/validations/
            // jar:bundle://37.0:0/!/validations/measure.evl
            scriptRoot = new URI(scriptRoot.toString().substring(4, scriptRoot.toString().indexOf("!")) + "validations/");
        } else {
            scriptRoot = new URI(scriptRoot.toString() + "/validations/");
        }
        return scriptRoot;
    }
}
