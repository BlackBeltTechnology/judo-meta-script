package hu.blackbelt.judo.meta.script;

/*-
 * #%L
 * JUDO :: Script :: Model :: Test
 * %%
 * Copyright (C) 2018 - 2024 BlackBelt Technology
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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.impl.BufferedSlf4jLogger;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptExpressionModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.binding.OperationBinding;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.runtime.ScriptUtils;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import hu.blackbelt.judo.meta.script.validation.ScriptValidator;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;

import java.io.File;
import java.util.Collection;
import java.util.Collections;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders.newOperationBindingBuilder;
import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;

/**
 * Abstract base class for Script validation tests supporting dual validation (EVL and Java).
 *
 * <p>This class provides infrastructure for running the same test cases against both
 * EVL and Java validators, ensuring validation parity between implementations.</p>
 *
 * <p>Usage:</p>
 * <pre>
 * {@code
 * @ParameterizedTest
 * @EnumSource(ValidatorType.class)
 * void testSomeValidation(ValidatorType validatorType) throws Exception {
 *     // Set up model
 *     runValidation(validatorType, expectedErrors, expectedWarnings);
 * }
 * }
 * </pre>
 */
@Slf4j
public abstract class AbstractScriptValidationTest {

    protected JqlExpressionBuilder<EClassifier, EDataType, EEnum, EClass, EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit> expressionBuilder;

    protected Resource asmResource;
    protected Resource measureResource;
    protected ScriptModelResourceSupport scriptModelResourceSupport;
    protected AsmScriptExpressionModelAdapter exprAdapter;
    protected AsmScriptModelAdapter scriptAdapter;
    protected AsmUtils asmUtils;

    protected JclScriptBuilder scriptBuilder;

    protected final String createdSourceModelName = "urn:Script.model";
    protected ExecutionContext executionContext;

    protected ScriptUtils scriptUtils;
    protected static final String TARGET_TEST_CLASSES = "target/test-classes";
    public static final String OPERATION_SEPARATOR = "#";

    @BeforeEach
    public void setup() {
        initResources(null);
    }

    protected void initResources(EObject model) {
        try {
            AsmModelResourceSupport asmModelResourceSupport = AsmModelResourceSupport
                    .loadAsm(AsmModelResourceSupport.LoadArguments.asmLoadArgumentsBuilder()
                            .file(new File("src/test/model/asm.model"))
                            .uri(URI.createURI("urn:test.judo-meta-asm"))
                            .build());
            asmResource = asmModelResourceSupport.getResource();
            if (model != null) {
                asmResource.getContents().add(model);
            }
            MeasureModelResourceSupport measureModelResourceSupport = MeasureModelResourceSupport
                    .loadMeasure(MeasureModelResourceSupport.LoadArguments.measureLoadArgumentsBuilder()
                            .file(new File("src/test/model/measure.model"))
                            .uri(URI.createURI("urn:test.judo-meta-measure"))
                            .build());
            measureResource = measureModelResourceSupport.getResource();

            scriptModelResourceSupport = scriptModelResourceSupportBuilder()
                    .uri(URI.createFileURI("urn:test.judo-meta-script"))
                    .build();

            exprAdapter = new AsmScriptExpressionModelAdapter(
                    asmModelResourceSupport.getResourceSet(),
                    measureModelResourceSupport.getResourceSet());

            scriptAdapter = new AsmScriptModelAdapter(exprAdapter);

            expressionBuilder = new JqlExpressionBuilder<>(exprAdapter, scriptModelResourceSupport.getResource());
            scriptBuilder = new JclScriptBuilder(expressionBuilder, scriptAdapter);

            scriptUtils = new ScriptUtils(scriptModelResourceSupport.getResourceSet(), false);
            asmUtils = new AsmUtils(asmModelResourceSupport.getResourceSet());

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @AfterEach
    void tearDown(final TestInfo testInfo) {
        asmResource = null;
        measureResource = null;
        exprAdapter = null;
        scriptUtils = null;
        scriptModelResourceSupport = null;
    }

    /**
     * Run validation using the specified validator type.
     *
     * @param validatorType the validator to use (EVL or JAVA)
     * @param expectedErrors expected error constraint names (format: "ConstraintName|message")
     * @param expectedWarnings expected warning constraint names
     * @throws Exception if validation fails unexpectedly
     */
    protected void runValidation(
            ValidatorType validatorType,
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings) throws Exception {
        switch (validatorType) {
            case EVL:
                runEvlValidation(expectedErrors, expectedWarnings);
                break;
            case JAVA:
                runJavaValidation(expectedErrors, expectedWarnings);
                break;
            default:
                throw new IllegalArgumentException("Unknown validator type: " + validatorType);
        }
    }

    /**
     * Run EVL-based validation.
     */
    protected void runEvlValidation(
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings) throws Exception {

        // Execution context
        try (BufferedSlf4jLogger bufferedLog = new BufferedSlf4jLogger(log)) {
            executionContext = executionContextBuilder()
                    .log(bufferedLog)
                    .resourceSet(scriptModelResourceSupport.getResourceSet())
                    .metaModels(Collections.emptyList())
                    .modelContexts(ImmutableList.of(
                            wrappedEmfModelContextBuilder()
                                    .log(bufferedLog)
                                    .name("NORTHWIND")
                                    .validateModel(false)
                                    .aliases(ImmutableList.of("ASM"))
                                    .resource(asmResource)
                                    .build(),
                            wrappedEmfModelContextBuilder()
                                    .log(bufferedLog)
                                    .name("NORTHWIND_MEASURES")
                                    .validateModel(false)
                                    .aliases(ImmutableList.of("MEASURES"))
                                    .resource(measureResource)
                                    .build(),
                            wrappedEmfModelContextBuilder()
                                    .log(bufferedLog)
                                    .name("SCRIPT")
                                    .validateModel(false)
                                    .aliases(ImmutableList.of("SCRIPT"))
                                    .resource(scriptModelResourceSupport.getResource())
                                    .build()))
                    .injectContexts(ImmutableMap.of(
                            "exprAdapter", exprAdapter,
                            "scriptUtils", scriptUtils,
                            "scriptAdapter", scriptAdapter))
                    .build();
        }

        // run the model / metadata loading
        executionContext.load();

        // Transformation script
        executionContext.executeProgram(evlExecutionContextBuilder()
                .source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
                .expectedErrors(expectedErrors)
                .expectedWarnings(expectedWarnings)
                .build());

        executionContext.commit();
        executionContext.close();
    }

    /**
     * Run Java-based validation.
     */
    protected void runJavaValidation(
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings) throws Exception {

        ScriptValidator.validateScript(
                log,
                scriptModelResourceSupport,
                scriptAdapter,
                exprAdapter,
                scriptUtils,
                expectedErrors,
                expectedWarnings,
                false // sequential for test determinism
        );
    }

    // ========================================================================
    // Helper Classes and Methods
    // ========================================================================

    /**
     * Helper class for creating scripts and binding them to operations.
     */
    protected class ScriptBinder {
        private final EOperation operation;
        private final TypeName typeName;

        public ScriptBinder(String container, String operationName) {
            EClass tester = findBase(container);
            String operationFqName = AsmUtils.getClassifierFQName(tester) + OPERATION_SEPARATOR + operationName;
            operation = asmUtils.resolveOperation(operationFqName).get();
            typeName = exprAdapter.buildTypeName(operation.getEContainingClass())
                    .orElseThrow(() -> new IllegalStateException("Illegal type name"));
        }

        public Script bindScript(String scriptBody) {
            Script script = scriptBuilder.createScript(scriptBody, typeName, operation.getName());
            bindScript(script);
            return script;
        }

        public Script bindScript(Script script) {
            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(script);
            OperationBinding binding = newOperationBindingBuilder()
                    .withScript(script)
                    .withTypeName(EcoreUtil.copy(typeName))
                    .withOperationName(operation.getName())
                    .build();
            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(binding);
            return script;
        }
    }

    protected EClass findBase(String entityName) {
        return asmUtils.all(EClass.class)
                .filter(c -> entityName.equals(c.getName()))
                .findAny()
                .orElseThrow(IllegalArgumentException::new);
    }

    protected Script createScript(String container, String operationName, Script script) {
        return new ScriptBinder(container, operationName).bindScript(script);
    }

    protected Script createScript(String container, String operationName, String scriptBody) {
        return new ScriptBinder(container, operationName).bindScript(scriptBody);
    }
}
