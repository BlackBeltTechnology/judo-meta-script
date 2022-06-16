package hu.blackbelt.judo.meta.script.osgi.itest;

import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.impl.BufferedSlf4jLogger;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.osgi.utils.osgi.api.BundleTrackerManager;
import lombok.extern.slf4j.Slf4j;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerClass;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;

import javax.inject.Inject;
import java.io.*;
import java.net.MalformedURLException;

import static hu.blackbelt.judo.meta.script.osgi.itest.KarafFeatureProvider.karafConfig;
import static hu.blackbelt.judo.meta.script.osgi.itest.KarafFeatureProvider.testTargetDir;
import static hu.blackbelt.judo.meta.script.runtime.ScriptEpsilonValidator.calculateScriptValidationScriptURI;
import static hu.blackbelt.judo.meta.script.runtime.ScriptEpsilonValidator.validateScript;
import static org.ops4j.pax.exam.CoreOptions.*;
import static org.ops4j.pax.exam.OptionUtils.combine;
import static org.ops4j.pax.tinybundles.core.TinyBundles.bundle;
import static org.ops4j.pax.tinybundles.core.TinyBundles.withBnd;

@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
@Slf4j
public class ScriptModelLoadITest {

    private static final String DEMO = "northwind-script";

    @Inject
    protected BundleTrackerManager bundleTrackerManager;

    @Inject
    BundleContext bundleContext;

    @Inject
    ScriptModel scriptModel;

    @Configuration
    public Option[] config() throws FileNotFoundException, UnsupportedEncodingException, MalformedURLException {

        return combine(karafConfig(this.getClass()),
                mavenBundle(maven()
                        .groupId("hu.blackbelt.judo.meta")
                        .artifactId("hu.blackbelt.judo.meta.script.osgi")
                        .versionAsInProject()),
                mavenBundle(maven()
                        .groupId("hu.blackbelt.judo.meta")
                        .artifactId("hu.blackbelt.judo.meta.expression.osgi")
                        .versionAsInProject()),
                getProvisonModelBundle());
    }

    public Option getProvisonModelBundle() throws FileNotFoundException, UnsupportedEncodingException {
        return provision(
                getScriptModelBundle()
        );
    }

    private InputStream getScriptModelBundle() throws FileNotFoundException, UnsupportedEncodingException {
        return bundle()
                .add( "model/" + DEMO + ".model",
                    new FileInputStream(new File(testTargetDir(getClass()).getAbsolutePath(),  "northwind-script.model")))
                .set( Constants.BUNDLE_MANIFESTVERSION, "2")
                .set( Constants.BUNDLE_SYMBOLICNAME, DEMO )
                //set( Constants.IMPORT_PACKAGE, "meta/psm;version=\"" + getConfiguration(META_PSM_IMPORT_RANGE) +"\"")
                .set( "Script-Models", "file=model/" + DEMO + ".model;version=1.0.0;name=" + DEMO + ";checksum=notset;meta-version-range=\"[1.0.0,2)\"")
                .build( withBnd());
    }

    @Test
    public void testModelValidation() throws Exception {
        try (Log bufferedLog = new BufferedSlf4jLogger(log)) {
            validateScript(bufferedLog, scriptModel, calculateScriptValidationScriptURI());
        }
    }
}