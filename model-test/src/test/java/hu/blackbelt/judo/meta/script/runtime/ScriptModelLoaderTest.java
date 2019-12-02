package hu.blackbelt.judo.meta.script.runtime;

import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;

import static hu.blackbelt.judo.meta.script.runtime.ScriptModel.LoadArguments.scriptLoadArgumentsBuilder;

public class ScriptModelLoaderTest {

    static Logger log = LoggerFactory.getLogger(ScriptModelLoaderTest.class);
	
    @Test
    @DisplayName("Load Script Model")
    void loadScriptModel() throws IOException, ScriptModel.ScriptValidationException {
        ResourceSet scriptResourceSet = ScriptModelResourceSupport.createScriptResourceSet();

        ScriptModel scriptModel = ScriptModel.loadScriptModel(scriptLoadArgumentsBuilder()
                .resourceSet(scriptResourceSet)
                .uri(URI.createFileURI(new File("src/test/model/test.script").getAbsolutePath()))
                .name("test")
                .build());

        for (Iterator<EObject> i = scriptModel.getResourceSet().getResource(scriptModel.getUri(), false).getAllContents(); i.hasNext(); ) {
            log.info(i.next().toString());
        }
    }
}