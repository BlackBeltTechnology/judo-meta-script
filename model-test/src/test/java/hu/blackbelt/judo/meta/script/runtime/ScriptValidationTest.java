package hu.blackbelt.judo.meta.script.runtime;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.impl.BufferedSlf4jLogger;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Collection;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;

@Slf4j
public class ScriptValidationTest {

    private final String createdSourceModelName = "urn:Script.model";
    private ExecutionContext executionContext;
    ScriptModelResourceSupport scriptModelSupport;

    private ScriptUtils scriptUtils;

    @BeforeEach
    void setUp() throws Exception {

        scriptModelSupport = scriptModelResourceSupportBuilder()
            .uri(URI.createFileURI(createdSourceModelName))
            .build();

        scriptUtils = new ScriptUtils(scriptModelSupport.getResourceSet(), false);

        // Execution context
        try (Log bufferedLog = new BufferedSlf4jLogger(log)) {
            executionContext = executionContextBuilder()
                    .log(bufferedLog)
                    .resourceSet(scriptModelSupport.getResourceSet())
                    .metaModels(ImmutableList.of())
                    .modelContexts(ImmutableList.of(
                            wrappedEmfModelContextBuilder()
                                    .log(bufferedLog)
                                    .name("SCRIPT")
                                    .resource(scriptModelSupport.getResource())
                                    .build()))
                    .injectContexts(ImmutableMap.of("scriptUtils", scriptUtils))
                    .build();
        }
    }

    @Test
    public void test() throws Exception {
        runEpsilon(ImmutableList.of(), null);
    }

    private void runEpsilon(Collection<String> expectedErrors, Collection<String> expectedWarnings) throws Exception {
        // run the model / metadata loading
        executionContext.load();

        // Transformation script
        executionContext.executeProgram(
                evlExecutionContextBuilder()
                        .source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
                        .expectedErrors(expectedErrors)
                        .expectedWarnings(expectedWarnings)
                        .build());

        executionContext.commit();
        executionContext.close();
    }
}
