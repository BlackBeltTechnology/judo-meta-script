package hu.blackbelt.judo.meta.script.runtime;

import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;

class ScriptExecutionContextTest {

    @Test
    @DisplayName("Create Script model with builder pattern")
    void testScriptReflectiveCreated() throws Exception {


        String createdSourceModelName = "urn:script.judo-meta-script";

        ScriptModelResourceSupport scriptModelSupport = scriptModelResourceSupportBuilder()
            .uri(URI.createFileURI(createdSourceModelName))
            .build();

        // Build model here
    }
}