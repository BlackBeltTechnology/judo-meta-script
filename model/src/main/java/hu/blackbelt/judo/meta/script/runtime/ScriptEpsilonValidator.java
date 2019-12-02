package hu.blackbelt.judo.meta.script.runtime;

import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.exceptions.ScriptExecutionException;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import org.eclipse.epsilon.common.util.UriUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collection;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonMap;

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
