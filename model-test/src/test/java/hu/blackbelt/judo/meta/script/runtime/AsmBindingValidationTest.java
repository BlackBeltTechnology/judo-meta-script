package hu.blackbelt.judo.meta.script.runtime;

/*-
 * #%L
 * JUDO :: Script :: Model :: Test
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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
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
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildException;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.*;

import java.io.File;
import java.util.Collection;
import java.util.Collections;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newBooleanConstantBuilder;
import static hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders.newOperationBindingBuilder;
import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

@Slf4j
public class AsmBindingValidationTest {

    private JqlExpressionBuilder<EClassifier, EDataType, EEnum, EClass, EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit> expressionBuilder;

    private Resource asmResource;
    private Resource measureResource;
    private ScriptModelResourceSupport scriptModelResourceSupport;
    private AsmScriptExpressionModelAdapter exprAdapter;
    private AsmScriptModelAdapter scriptAdapter;
    private AsmUtils asmUtils;

    private JclScriptBuilder scriptBuilder;

    private final String createdSourceModelName = "urn:Script.model";
    private ExecutionContext executionContext;

    private ScriptUtils scriptUtils;
    private static final String TARGET_TEST_CLASSES = "target/test-classes";
    public static final String OPERATION_SEPARATOR = "#";

    @BeforeEach
    public void setup() {
        initResources(null);
    }

    private void initResources(EObject model) {
        try {
            AsmModelResourceSupport asmModelResourceSupport = AsmModelResourceSupport
                    .loadAsm(AsmModelResourceSupport.LoadArguments.asmLoadArgumentsBuilder()
                            .file(new File("src/test/model/asm.model")).uri(URI.createURI("urn:test.judo-meta-asm"))
                            .build());
            asmResource = asmModelResourceSupport.getResource();
            if (model != null) {
                asmResource.getContents().add(model);
            }
            MeasureModelResourceSupport measureModelResourceSupport = MeasureModelResourceSupport
                    .loadMeasure(MeasureModelResourceSupport.LoadArguments.measureLoadArgumentsBuilder()
                            .file(new File("src/test/model/measure.model"))
                            .uri(URI.createURI("urn:test.judo-meta-measure")).build());
            measureResource = measureModelResourceSupport.getResource();

            scriptModelResourceSupport = scriptModelResourceSupportBuilder()
                    .uri(URI.createFileURI("urn:test.judo-meta-script")).build();

            exprAdapter = new AsmScriptExpressionModelAdapter(asmModelResourceSupport.getResourceSet(),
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

    private void runEpsilon(Collection<String> expectedErrors, Collection<String> expectedWarnings ) throws Exception {

        // Execution context
        try (Log bufferedLog = new BufferedSlf4jLogger(log)) {
            executionContext = executionContextBuilder().log(bufferedLog).resourceSet(scriptModelResourceSupport.getResourceSet())
                    .metaModels(Collections.emptyList())
                    .modelContexts(ImmutableList.of(
                            wrappedEmfModelContextBuilder().log(bufferedLog).name("NORTHWIND").validateModel(false)
                                    .aliases(ImmutableList.of("ASM")).resource(asmResource).build(),
                            wrappedEmfModelContextBuilder().log(bufferedLog).name("NORTHWIND_MEASURES").validateModel(false)
                                    .aliases(ImmutableList.of("MEASURES")).resource(measureResource).build(),
                            wrappedEmfModelContextBuilder().log(bufferedLog).name("SCRIPT").validateModel(false)
                                    .aliases(ImmutableList.of("SCRIPT"))
                                    .resource(scriptModelResourceSupport.getResource()).build()))
                    .injectContexts(ImmutableMap.of("exprAdapter", exprAdapter,
                                                "scriptUtils",scriptUtils,
                                                "scriptAdapter", scriptAdapter)).build();
        }

        // run the model / metadata loading
        executionContext.load();

        // Transformation script
        executionContext.executeProgram(evlExecutionContextBuilder()
                .source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
                .expectedErrors(expectedErrors).expectedWarnings(expectedWarnings).build());

        executionContext.commit();
        executionContext.close();
    }

    @AfterEach
    void tearDown(final TestInfo testInfo) throws Exception {
        asmResource = null;
        measureResource = null;
        exprAdapter = null;
        scriptUtils = null;
        scriptModelResourceSupport = null;
    }

    private EClass findBase(String entityName) {
        return asmUtils.all(EClass.class).filter(c -> entityName.equals(c.getName())).findAny().orElseThrow(IllegalArgumentException::new);
    }

    private class ScriptBinder {
        private final EOperation operation;
        private final TypeName typeName;

        private ScriptBinder(String container, String operationName) {
            EClass tester = findBase(container);
            String operationFqName =  AsmUtils.getClassifierFQName(tester) + OPERATION_SEPARATOR + operationName;
            operation = asmUtils.resolveOperation(operationFqName).get();
            typeName = exprAdapter.buildTypeName(operation.getEContainingClass()).orElseThrow(() -> new IllegalStateException("Illegal type name"));
        }

        public Script bindScript(String scriptBody) {
            Script script = scriptBuilder.createScript(scriptBody, typeName, operation.getName());
            bindScript(script);
            return script;
        }

        public Script bindScript(Script script) {
            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(script);
            OperationBinding binding =
                    newOperationBindingBuilder()
                            .withScript(script)
                            .withTypeName(EcoreUtil.copy(typeName))
                            .withOperationName(operation.getName()).build();
            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(binding);
            return script;
        }
    }

    private Script createScript(String container, String operationName, Script script) {
        return new ScriptBinder(container, operationName).bindScript(script);
    }

    private Script createScript(String container, String operationName, String scriptBody) {
        try {
            return new ScriptBinder(container, operationName).bindScript(scriptBody);
        } catch (JclScriptBuildException e) {
            e.getErrors().stream().forEach(error ->
                    System.out.println(error.getDescription()));
            throw e;
        }
    }

    @Test
    void testReturnValidType() throws Exception {
        Script script = createScript("Tester","testReturnTypes",
                 "if (true) { "
                    + "return new northwind::services::Tester()"
                    + "} else if (true) {"
                        + "if (true) { "
                        + "return new northwind::services::Tester() }"
                    + "}");

        scriptModelResourceSupport.addContent(script);

        runEpsilon(Collections.emptyList(),Collections.emptyList());
    }

    @Test
    void testReturnValidTypeInvalidCardinality() throws Exception {
        Script script = newScriptBuilder().withBlocks(newScriptBlockBuilder().withStatements(
                                newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewStatementBuilder().withNamespace("northwind::services").withName("Tester").build()).build()).build()
        )).withOutput(newScriptInputBuilder().withUpperBound(-1))
                .build();
        createScript("Tester", "testReturnTypesCollection", script);
        scriptModelResourceSupport.addContent(script);
        runEpsilon(ImmutableList.of("ScriptReturnStatementCardinalityIsValidCollection|One or more return statement don't match the output cardinality of operation 'testReturnTypesCollection'"),
                Collections.emptyList());
    }

    @Test
    void testReturnValidTypeMoreReturnStatementsIf() throws Exception {
        Script script = newScriptBuilder().withBlocks(newScriptBlockBuilder().withStatements(
                newScriptIfStatementBuilder()
                        .withCondition(newScriptExpressionReferenceBuilder().withExpression(newBooleanConstantBuilder().withValue(true).build()))
                        .withIfBranch(
                            newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewStatementBuilder().withNamespace("northwind::services").withName("Tester").build()).build()).build())
                        .withElseBranch(
                            newScriptIfStatementBuilder()
                                    .withCondition(newScriptExpressionReferenceBuilder().withExpression(newBooleanConstantBuilder().withValue(true).build()))
                                    .withIfBranch(newScriptBlockBuilder().withStatements(
                                        newScriptIfStatementBuilder()
                                                .withCondition(newScriptExpressionReferenceBuilder().withExpression(newBooleanConstantBuilder().withValue(true).build()))
                                                .withIfBranch(
                                                        newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                                                newNewStatementBuilder().withNamespace("northwind::services").withName("OrderInfo").build()).build()).build())
                                                .build()).build())
                                    .build())
                        .build())
        ).withOutput(newScriptInputBuilder().withUpperBound(-1)).build();
        createScript("Tester", "testReturnTypes", script);
        scriptModelResourceSupport.addContent(script);
        runEpsilon(ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @Test
    @Disabled("JNG-1302 Test script must be simplified and rewritten without JCL")
    void testReturnValidTypeMoreReturnStatementsMixed() throws Exception {
        Script script = createScript("Tester","testReturnTypes",
                "var northwind::services::CategoryInfo[] cats\n" +
                        "for (product in cats.products) { "
                        + "var northwind::types::Integer i = 0"
                        + "while (i < 5) {"
                            + " i = i+1"
                            + " if (i == 4) {"
                            + "return product"
                            + "} else if (true) {"
                            + "return new northwind::services::OrderInfo()"
                            + "} else {"
                            + "return new northwind::services::Tester()"
                            + "}"
                            + "}"
                        + "}");

        scriptModelResourceSupport.addContent(script);
        runEpsilon(ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @Test
    void testReturnCardinalityMoreReturnStatementsMixed() throws Exception {
        Script script = newScriptBuilder().withBlocks(newScriptBlockBuilder()
                .withStatements(
                        newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewStatementBuilder().withNamespace("northwind::services").withName("OrderInfo").build()).build()).build())
                .withStatements(
                        newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewCollectionBuilder().withNamespace("northwind::services").withName("CategoryInfo").build()).build()).build())
        )
                .withOutput(newScriptInputBuilder().withUpperBound(-1))
                .build();
        createScript("Tester", "testReturnTypes", script);

        scriptModelResourceSupport.addContent(script);
        runEpsilon(ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'",
                "ScriptReturnStatementCardinalityIsValid|One or more return statement don't match the output cardinality of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @Test
    void testReturnCardinalityMoreReturnStatementsValidType() throws Exception {
        Script script = newScriptBuilder().withBlocks(newScriptBlockBuilder()
                .withStatements(
                        newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewStatementBuilder().withNamespace("northwind::services").withName("Tester").build()).build()).build())
                .withStatements(
                        newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                                newNewCollectionBuilder().withNamespace("northwind::services").withName("Tester").build()).build()).build())
        )
                .withOutput(newScriptInputBuilder().withUpperBound(-1))
                .build();
        createScript("Tester", "testReturnTypes", script);
        runEpsilon(ImmutableList.of(
                "ScriptReturnStatementCardinalityIsValid|One or more return statement don't match the output cardinality of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

}
