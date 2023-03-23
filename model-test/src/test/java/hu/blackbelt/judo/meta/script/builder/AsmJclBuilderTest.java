package hu.blackbelt.judo.meta.script.builder;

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
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import hu.blackbelt.judo.meta.script.*;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptExpressionModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildException;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.runtime.ScriptUtils;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.util.*;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.stream.Stream;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport.loadAsm;
import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport.loadMeasure;
import static hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder.INVALID_UNSET_CALL;
import static hu.blackbelt.judo.meta.script.builder.jcl.jqloverride.JclNavigationFeatureTransformer.*;
import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Slf4j
public class AsmJclBuilderTest {

    private JqlExpressionBuilder<EClassifier, EDataType, EEnum, EClass, EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit> expressionBuilder;

    private Resource asmResource;
    private Resource measureResource;
    private ScriptModelResourceSupport scriptModelResourceSupport;
    private AsmScriptExpressionModelAdapter scriptAdapter;
    private AsmModelAdapter exprAdapter;

    private JclScriptBuilder scriptBuilder;

    private ExecutionContext executionContext;

    private ScriptUtils scriptUtils;

    @BeforeEach
    public void defaultInitialization() {
        initResources("asm.model", "measure.model");
    }

    private void initResources(String asmModelPath, String measureModelPath) {
        Function<String, String> getModelPath = path -> !path.contains("src/test/model/") && path.matches("[^/\\\\]+\\.model")
                                                        ? "src/test/model/" + path
                                                        : path;
        String usedAsmModelPath = getModelPath.apply(asmModelPath);
        String usedMeasureModelPath = getModelPath.apply(measureModelPath);
        try {
            AsmModelResourceSupport asmModelResourceSupport =
                    loadAsm(asmLoadArgumentsBuilder()
                                    .file(new File(usedAsmModelPath))
                                    .uri(URI.createURI("urn:test.judo-meta-asm"))
                                    .build());
            asmResource = asmModelResourceSupport.getResource();
            MeasureModelResourceSupport measureModelResourceSupport =
                    loadMeasure(measureLoadArgumentsBuilder()
                                        .file(new File(usedMeasureModelPath))
                                        .uri(URI.createURI("urn:test.judo-meta-measure"))
                                        .build());
            measureResource = measureModelResourceSupport.getResource();

            scriptModelResourceSupport = scriptModelResourceSupportBuilder().uri(URI.createFileURI("urn:test.judo-meta-script")).build();

            scriptAdapter = new AsmScriptExpressionModelAdapter(asmModelResourceSupport.getResourceSet(),
                                                                measureModelResourceSupport.getResourceSet());

            exprAdapter = new AsmModelAdapter(asmModelResourceSupport.getResourceSet(), measureModelResourceSupport.getResourceSet());

            expressionBuilder = new JqlExpressionBuilder<>(scriptAdapter, scriptModelResourceSupport.getResource());
            expressionBuilder.setResolveDerived(false);
            scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(scriptAdapter));

            scriptUtils = new ScriptUtils(scriptModelResourceSupport.getResourceSet(), false);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void runEpsilon() throws Exception {
        // Execution context
        try (Log bufferedLog = new BufferedSlf4jLogger(log)) {
            executionContext = executionContextBuilder()
                    .log(bufferedLog)
                    .resourceSet(scriptModelResourceSupport.getResourceSet())
                    .metaModels(Collections.emptyList())
                    .modelContexts(ImmutableList.of(
                            wrappedEmfModelContextBuilder().log(bufferedLog)
                                                           .name("NORTHWIND")
                                                           .validateModel(false)
                                                           .resource(asmResource)
                                                           .aliases(ImmutableList.of("ASM"))
                                                           .build(),
                            wrappedEmfModelContextBuilder().log(bufferedLog)
                                                           .name("NORTHWIND_MEASURES")
                                                           .validateModel(false)
                                                           .resource(measureResource)
                                                           .aliases(ImmutableList.of("MEASURES"))
                                                           .build(),
                            wrappedEmfModelContextBuilder().log(bufferedLog)
                                                           .name("SCRIPT")
                                                           .validateModel(true)
                                                           .aliases(ImmutableList.of("SCRIPT"))
                                                           .resource(scriptModelResourceSupport.getResource())
                                                           .build()))
                    .injectContexts(ImmutableMap.of("scriptAdapter", scriptAdapter,
                                                    "scriptUtils", scriptUtils,
                                                    "exprAdapter", exprAdapter))
                    .build();
        }

        // run the model / metadata loading
        executionContext.load();

        // Transformation script
        executionContext.executeProgram(evlExecutionContextBuilder()
                                                .source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
                                                .expectedErrors(Collections.emptyList())
                                                .expectedWarnings(Collections.emptyList())
                                                .build());

        executionContext.commit();
        executionContext.close();
    }

    @AfterEach
    void tearDown() {
        asmResource = null;
        measureResource = null;
        scriptAdapter = null;
        scriptUtils = null;
        scriptModelResourceSupport = null;
    }

    private Script createScript(String scriptBody) {
        return createScript(scriptBody, "northwind::services", "Tester");
    }

    @SneakyThrows
    private Script createScript(String scriptBody, String namespace, String name) {
        Script script = scriptBuilder.createScript(scriptBody,
                                                   newTypeNameBuilder()
                                                           .withNamespace(namespace)
                                                           .withName(name)
                                                           .build(),
                                                   "test");
        log.debug(script.toString());
        runEpsilon();
        return script;
    }

    @Test
    void declaration() {
        assertThrows(Exception.class, () -> createScript("var b"));

        ScriptDeclaration declaration = (ScriptDeclaration) createScript("var northwind::types::Integer a")
                .getBlocks().get(0)
                .getStatements().get(0);
        assertThat(declaration.getVariable().getName(), is("a"));
        assertThat(declaration.getVariable(), instanceOf(IntegerVariable.class));

        ScriptDeclaration toDeclaration = (ScriptDeclaration) createScript("var northwind::services::OrderInfo oi")
                .getBlocks().get(0)
                .getStatements().get(0);
    }

    @Test
    void declarationWithShortenedNames() {
        ScriptDeclaration toDeclaration = (ScriptDeclaration) createScript("var OrderInfo oi")
                .getBlocks().get(0)
                .getStatements().get(0);
    }

    @Test
    void redeclare() {
        assertThrows(Exception.class,
                     () -> createScript("var northwind::types::Integer a\n" +
                                        "var northwind::types::Integer a"));
        assertThrows(Exception.class, () -> createScript("var northwind::types::Integer a\n" +
                                                         "{\n" +
                                                         "  var northwind::types::Integer b \n" +
                                                         "  {\n" +
                                                         "    var northwind::types::Integer b\n" +
                                                         "  }\n" +
                                                         "}"));
    }

    @Test
    void assignment() {
        Script script = createScript("var northwind::types::Double a = 1.0\n" +
                                     "var northwind::types::Double b = 2\n" +
                                     "a = b");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutable() {
        Script script = createScript("var northwind::services::ProductInfo product =\n" +
                                     "  new northwind::services::ProductInfo(productName='p')\n" +
                                     "var immutable northwind::services::ProductInfo p = immutable product\n" +
                                     "var immutable northwind::services::CategoryInfo c = immutable (mutable p).category\n" +
                                     "(mutable c).categoryName = '22'");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableWithShortenedNames() {
        Script script = createScript("var ProductInfo product = new ProductInfo(productName='p')\n" +
                                     "var immutable ProductInfo p = immutable product\n" +
                                     "var immutable CategoryInfo c = immutable (mutable p).category\n" +
                                     "(mutable c).categoryName = '22'");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableNavigation() {
        Script script = createScript("var northwind::services::ProductInfo product = new northwind::services::ProductInfo(productName='p')\n" +
                                     "var immutable northwind::services::ProductInfo p = immutable product\n" +
                                     "var immutable northwind::services::CategoryInfo c = p.category\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableNavigationWithShortenedNames() {
        Script script = createScript("var ProductInfo product = new ProductInfo(productName='p')\n" +
                                     "var immutable ProductInfo p = immutable product\n" +
                                     "var immutable CategoryInfo c = p.category\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableReferenceSet() {
        createScript("var immutable northwind::services::CategoryInfo c = new immutable northwind::services::CategoryInfo(categoryName='cat')\n" +
                     "(mutable c).categoryName= 'categoryName'\n" +
                     "var immutable northwind::services::ProductInfo p = new immutable northwind::services::ProductInfo(productName='p')\n" +
                     "(mutable (immutable (mutable p))).category = mutable c");
    }

    @Test
    void immutableReferenceSetWithShortenedNames() {
        createScript("var immutable CategoryInfo c = new immutable CategoryInfo(categoryName='cat')\n" +
                     "(mutable c).categoryName= 'categoryName'\n" +
                     "var immutable ProductInfo p = new immutable ProductInfo(productName='p')\n" +
                     "(mutable (immutable (mutable p))).category = mutable c");
    }

    @Test
    void immutableAssignment() {
        Script script = createScript("var northwind::services::ProductInfo product = \n" +
                                     "  new northwind::services::ProductInfo(productName='prod')\n" +
                                     "var immutable northwind::services::ProductInfo p = immutable product");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableAssignmentWithShortenedNames() {
        Script script = createScript("var ProductInfo product = new ProductInfo(productName='prod')\n" +
                                     "var immutable ProductInfo p = immutable product");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void immutableReturn() {
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var northwind::services::ProductInfo product = new northwind::services::ProductInfo()\n" +
                                        "var immutable northwind::services::ProductInfo p = immutable product\n" +
                                        "return product"));
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var northwind::entities::Order order = new northwind::entities::Order()\n" +
                                        "var immutable northwind::entities::Order io = immutable order\n" +
                                        "return io"));
    }

    @Test
    void immutableReturnWithShortenedNames() {
        assertThrows(JclScriptBuildException.class, () -> createScript("var ProductInfo product = new ProductInfo()\n" +
                                                                       "var immutable ProductInfo p = immutable product\n" +
                                                                       "return product"));
    }

    @Test
    void assignmentMulti() {
        Script script = createScript("var northwind::services::OrderInfo[] allOrders = new northwind::services::OrderInfo[] {\n" +
                                     "  new northwind::services::OrderInfo(),\n" +
                                     "  new northwind::services::OrderInfo()\n" +
                                     "}");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void assignmentMultiWithShortenedNames() {
        Script script = createScript("var OrderInfo[] allOrders = new OrderInfo[] { new OrderInfo(), new OrderInfo() }");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void declarationMulti() {
        Script script = createScript("var northwind::services::OrderInfo[] allOrders");
        assertThat(script.getBlocks().get(0).getStatements().size(), is(2));
        assertThat(script.getBlocks().get(0).getStatements().get(1), instanceOf(AssignStatement.class));

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void declarationMultiWithShortenedNames() {
        Script script = createScript("var OrderInfo[] allOrders");
        assertThat(script.getBlocks().get(0).getStatements().size(), is(2));
        assertThat(script.getBlocks().get(0).getStatements().get(1), instanceOf(AssignStatement.class));

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void assignmentMultiBadType() {
        assertThrows(Exception.class,
                     () -> createScript("var northwind::services::OrderInfo allOrders = new northwind::services::OrderInfo[] {\n" +
                                        "  new northwind::services::OrderInfo()\n" +
                                        "}"));
    }

    @Test
    void assignmentMultiBadTypeWithShortenedNames() {
        assertThrows(Exception.class, () -> createScript("var OrderInfo allOrders = new OrderInfo[] { new OrderInfo() }"));
    }

    @Test
    void assignmentMultiSelect() {
        Script script = createScript("var northwind::services::ProductInfo[] allProducts = northwind::services::ProductInfo");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void assignmentMultiSelectWithShortenedNames() {
        Script script = createScript("var ProductInfo[] allProducts = ProductInfo");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void forLoop() {
        createScript("var northwind::services::CategoryInfo[] cats\n" +
                     "for (product in cats.products) { }");
        assertThrows(Exception.class, () -> createScript("var northwind::services::CategoryInfo[] cats\n" +
                                                         "var northwind::services::ProductInfo product\n" +
                                                         "for (product in cats.products) { }"));
        Script script = createScript("var northwind::services::CategoryInfo[] cats\n" +
                                     "for (product in cats.products) {\n" +
                                     "  product.productName = 'Test'\n" +
                                     "}");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void forLoopWithShortenedNames() {
        createScript("var CategoryInfo[] cats\n" + "for (product in cats.products) { }");
        assertThrows(Exception.class, () -> createScript("var CategoryInfo[] cats\n" +
                                                         "var ProductInfo product\n" +
                                                         "for (product in cats.products) { }"));
        Script script = createScript("var CategoryInfo[] cats\n" +
                                     "for (product in cats.products) {\n" +
                                     "  product.productName = 'Test'\n" +
                                     "}");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void ifStatement() {
        Script script1 = createScript("if (true) {\n" +
                                      "  var northwind::types::Integer i = 0\n" +
                                      "} else {\n" +
                                      "  var northwind::types::Integer i = 1\n" +
                                      "}");
        Script script2 = createScript("var northwind::services::CategoryInfo c;\n" +
                                      "if (c.categoryName!length() > 1) {\n" +
                                      "  var northwind::types::Integer i = c.categoryName!length()\n" +
                                      "}");

        scriptModelResourceSupport.addContent(script1);
        scriptModelResourceSupport.addContent(script2);
    }

    @Test
    void ifStatementWithShortenedNames() {
        Script script = createScript("var CategoryInfo c;\n" +
                                     "if (c.categoryName!length() > 1) {\n" +
                                     "  var northwind::types::Integer i = c.categoryName!length()\n" +
                                     "}");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void whileStatement() {
        Script script = createScript("var northwind::types::Integer i = 100;\n" +
                                     "while (i > 0) {\n" +
                                     "  i = i-1;\n" +
                                     "  var northwind::types::Integer j = i+1\n" +
                                     "}\n" +
                                     "var northwind::types::Integer j = i");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void blockScoping() {
        Script script = createScript("var northwind::services::CategoryInfo var1\n" +
                                     "{ 'My second block' | \n" +
                                     "  var northwind::services::CategoryInfo var2\n" +
                                     "}\n" +
                                     "var northwind::services::ProductInfo var2\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void blockScopingWithShortenedNames() {
        Script script = createScript("var CategoryInfo var1\n" +
                                     "{ 'My second block' | \n" +
                                     "  var CategoryInfo var2\n" +
                                     "}\n" +
                                     "var ProductInfo var2\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void boundOperation() {
        Script script1 = createScript("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()\n" +
                                      "var northwind::services::OrderItem createdItem = oi._createItems()\n" +
                                      "var northwind::services::OrderItem createdItem2 = \n" +
                                      "  oi._createItems(new northwind::services::OrderItem())\n" +
                                      "var northwind::services::OrderItem createdItem3 = oi._createItems(createdItem)\n" +
                                      "oi._createItems()\n" +
                                      "oi._createItems(createdItem2)");
        Script script2 = createScript("var northwind::services::CategoryInfo ci =\n" +
                                      "  new northwind::services::CategoryInfo(categoryName='cat')\n" +
                                      "var northwind::entities::Product[] products = ci._getProducts()");
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var immutable northwind::services::CategoryInfo ci = \n" +
                                        "  new immutable northwind::services::CategoryInfo()\n" +
                                        "var northwind::entities::Product[] products = ci._getProducts()"));

        scriptModelResourceSupport.addContent(script1);
        scriptModelResourceSupport.addContent(script2);
    }

    private static Stream<String> boundOperationWithSpacesInParameters() {
        return Stream.of(
                "createdItem",
                "createdItem ",
                "createdItem  ",
                " createdItem",
                " createdItem ",
                " createdItem  ",
                "  createdItem",
                "  createdItem ",
                "  createdItem  "
        );
    }

    @ParameterizedTest(name = "[{index}] _createItems({0})")
    @MethodSource
    void boundOperationWithSpacesInParameters(String operationParameter) {
        Script script1 = createScript(String.format("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()\n" +
                                                    "var northwind::services::OrderItem createdItem = oi._createItems()\n" +
                                                    "var northwind::services::OrderItem createdItem2 = \n" +
                                                    "  oi._createItems(new northwind::services::OrderItem())\n" +
                                                    "var northwind::services::OrderItem createdItem3 = oi._createItems(%1$s)\n" +
                                                    "oi._createItems()\n" +
                                                    "oi._createItems(createdItem2)", operationParameter));

        scriptModelResourceSupport.addContent(script1);
    }

    @Test
    void boundOperationWithShortenedNames() {
        Script script1 = createScript("var OrderInfo oi = new OrderInfo()\n" +
                                      "var OrderItem createdItem = oi._createItems()\n" +
                                      "var OrderItem createdItem2 = oi._createItems(new OrderItem())\n" +
                                      "var OrderItem createdItem3 = oi._createItems(createdItem)\n" +
                                      "oi._createItems()\n" +
                                      "oi._createItems(createdItem2)");
        Script script2 = createScript("var CategoryInfo ci = new CategoryInfo(categoryName='cat')\n" +
                                      "var northwind::entities::Product[] products = ci._getProducts()");
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var immutable CategoryInfo ci = new immutable CategoryInfo()\n" +
                                        "var northwind::entities::Product[] products = ci._getProducts()"));

        scriptModelResourceSupport.addContent(script1);
        scriptModelResourceSupport.addContent(script2);
    }

    @Test
    void unboundOperation() {
        Script script = createScript("northwind::services::ProductInfo._deleteAllProductsForExternalAP()");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void unboundOperationWithShortenedNames() {
        Script script = createScript("ProductInfo._deleteAllProductsForExternalAP()");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createStatement() {
        Script script = createScript("new northwind::services::OrderInfo()\n" +
                                     "new northwind::services::CategoryInfo(categoryName = 'category')");
        assertThat(((NewStatement) script.getBlocks().get(0).getStatements().get(1)).getParameters().size(), is(1));
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createStatementWithShortenedNames() {
        Script script = createScript("new OrderInfo()\n" +
                                     "new CategoryInfo(categoryName = 'category')");
        assertThat(((NewStatement) script.getBlocks().get(0).getStatements().get(1)).getParameters().size(), is(1));
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createStatementDefaultParam() {
        Script script = createScript("new northwind::services::CategoryInfo('category')");
        scriptModelResourceSupport.addContent(script);
        Script script2 = createScript("var northwind::types::String catName = 'category'\n" +
                                      "new northwind::services::CategoryInfo(catName)");
        scriptModelResourceSupport.addContent(script2);
    }

    @Test
    void createStatementDefaultParamWithShortenedNames() {
        Script script = createScript("new CategoryInfo('category')");
        scriptModelResourceSupport.addContent(script);
        Script script2 = createScript("var northwind::types::String catName = 'category'\n" +
                                      "new CategoryInfo(catName)");
        scriptModelResourceSupport.addContent(script2);
    }

    @Test
    void createStatementDeclaration() {
        Script script = createScript("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()");
        ScriptDeclaration declaration = (ScriptDeclaration) script.getBlocks().get(0).getStatements().get(0);
        AssignStatement assignStatement = (AssignStatement) script.getBlocks().get(0).getStatements().get(1);
        NewStatement newStatement = (NewStatement) assignStatement.getValue().getExpression();
        assertThat(newStatement.getName(), is("OrderInfo"));
        assertThat(((TypedObjectVariable) declaration.getVariable()).getTypeName().getName(), is("OrderInfo"));

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createStatementDeclarationWithShortenedNames() {
        Script script = createScript("var OrderInfo oi = new OrderInfo()");
        ScriptDeclaration declaration = (ScriptDeclaration) script.getBlocks().get(0).getStatements().get(0);
        AssignStatement assignStatement = (AssignStatement) script.getBlocks().get(0).getStatements().get(1);
        NewStatement newStatement = (NewStatement) assignStatement.getValue().getExpression();
        assertThat(newStatement.getName(), is("OrderInfo"));
        assertThat(((TypedObjectVariable) declaration.getVariable()).getTypeName().getName(), is("OrderInfo"));

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createEntity() {
        Script script = createScript("var northwind::entities::Employee employee = new northwind::entities::Employee()\n" +
                                     "var northwind::types::String notes = employee.notes");

        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createStatementAssignment() {
        Script script = createScript("var northwind::services::OrderInfo oi\n" +
                                     "oi = new northwind::services::OrderInfo()");
        scriptModelResourceSupport.addContent(script);
        log.debug(script.toString());
    }

    @Test
    void createStatementAssignmentWithShortenedNames() {
        Script script = createScript("var OrderInfo oi\n" +
                                     "oi = new OrderInfo()");
        scriptModelResourceSupport.addContent(script);
        log.debug(script.toString());
    }

    @Test
    void returnThis() {
        Script script = createScript("return this");
        scriptModelResourceSupport.addContent(script);
        log.debug(script.toString());
    }

    @Test
    void returnNew() {
        Script script = createScript("return new northwind::_default_transferobjecttypes::entities::Order(orderDate='2010-02-03')");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void useInput() {
        Script script = createScript("var immutable northwind::services::Tester holder = input");
        scriptModelResourceSupport.addContent(script);
        log.debug(script.toString());
    }

    @Test
    void useInputWithShortenedNames() {
        Script script = createScript("var immutable Tester holder = input");
        scriptModelResourceSupport.addContent(script);
        log.debug(script.toString());
    }

    @Test
    void testDefinedVariable() {
        Script script = createScript("var immutable northwind::services::Tester holder = input\n" +
                                     "var northwind::types::Boolean b = holder!isDefined()");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testDefinedVariableWithShortenedNames() {
        Script script = createScript("var immutable Tester holder = input\n" +
                                     "var northwind::types::Boolean b = holder!isDefined()");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testMultiCreate() {
        Script script = createScript("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(\n" +
                                     "  categoryName = 'Laptop',\n" +
                                     "  products = new northwind::services::ProductInfo[] {\n" +
                                     "    new northwind::services::ProductInfo(productName = 'product1'),\n" +
                                     "    new northwind::services::ProductInfo(productName = 'product2')\n" +
                                     "  }\n" +
                                     ")\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testMultiCreateWithShortenedNames() {
        Script script = createScript("var CategoryInfo category = new CategoryInfo(\n" +
                                     "  categoryName = 'Laptop',\n" +
                                     "  products = new ProductInfo[] {\n" +
                                     "    new ProductInfo(productName = 'product1'),\n" +
                                     "    new ProductInfo(productName = 'product2')\n" +
                                     "  }\n" +
                                     ")\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void createContainment() {
        Script script = createScript("var northwind::entities::Employee e = new northwind::entities::Employee(\n" +
                                     "  address = new northwind::entities::Address(address = 'addressValue', city='city', postalCode='1000')\n" +
                                     ")");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void setContainment() {
        Script script = createScript("var northwind::entities::Employee e = new northwind::entities::Employee()\n" +
                                     "e.address = new northwind::entities::Address(address = 'addressValue', city='Budapest', postalCode='1111')\n" +
                                     "e.category = new northwind::entities::Category(categoryName = 'categoryName')\n" +
                                     "var northwind::entities::Address address = new northwind::entities::Address(\n" +
                                     "  city='Budapest', postalCode='1111', address = 'address2Value'\n" +
                                     ")\n" +
                                     "e.address = address\n" +
                                     "e.address = e.address\n" +
                                     "unset e.address\n" +
                                     "unset e.category");
        ScriptStatement scriptStatement = script.getBlocks().get(0).getStatements().get(2);

        scriptModelResourceSupport.addContent(script);

        assertTrue(((AssignStatement) scriptStatement).isEmbedded());
        assertFalse(((AssignStatement) script.getBlocks().get(0).getStatements().get(3)).isEmbedded());
        assertTrue(((ScriptUnsetStatement) script.getBlocks().get(0).getStatements().get(8)).isEmbedded());
        assertFalse(((ScriptUnsetStatement) script.getBlocks().get(0).getStatements().get(9)).isEmbedded());
    }

    @Test
    void addContainment() {
        Script script = createScript("var northwind::entities::Order o = new northwind::entities::Order()\n" +
                                     "o.items += new northwind::entities::OrderDetail()\n" +
                                     "var northwind::entities::OrderDetail od = new northwind::entities::OrderDetail()\n" +
                                     "o.items += od\n" +
                                     "o.items -= od");
        scriptModelResourceSupport.addContent(script);
        assertTrue(((AddStatement) script.getBlocks().get(0).getStatements().get(2)).isEmbedded());
        assertTrue(((AddStatement) script.getBlocks().get(0).getStatements().get(5)).isEmbedded());
        assertTrue(((RemoveStatement) script.getBlocks().get(0).getStatements().get(6)).isEmbedded());
    }

    @Test
    void testCollectionAdd() {
        Script script = createScript("var northwind::services::CategoryInfo category =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::services::ProductInfo product1 =\n" +
                                     "  new northwind::services::ProductInfo(productName = 'productName1')\n" +
                                     "category.products += product1\n" +
                                     "category.products += new northwind::services::ProductInfo(productName = 'productName2')\n");
        scriptModelResourceSupport.addContent(script);
        assertThat(script.getBlocks().get(0).getStatements().size(), is(6));
    }

    @Test
    void testCollectionAddWithShortenedNames() {
        Script script = createScript("var CategoryInfo category = new CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var ProductInfo product1 = new ProductInfo(productName = 'productName1')\n" +
                                     "category.products += product1\n" +
                                     "category.products += new ProductInfo(productName = 'productName2')\n");
        scriptModelResourceSupport.addContent(script);
        assertThat(script.getBlocks().get(0).getStatements().size(), is(6));
    }

    @Test
    void testCollectionAddAll() {
        Script script = createScript("var northwind::services::CategoryInfo category =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::services::ProductInfo product1 =\n" +
                                     "  new northwind::services::ProductInfo(productName = 'productName1')\n" +
                                     "var northwind::services::ProductInfo product2 =\n" +
                                     "  new northwind::services::ProductInfo(productName = 'productName2')\n" +
                                     "category.products += new northwind::services::ProductInfo[] { product1, product2 }\n" +
                                     "var northwind::services::ProductInfo[] addedProducts =\n" +
                                     "  new northwind::services::ProductInfo[] { product1, product2 }\n" +
                                     "category.products += addedProducts\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testCollectionAddAllWithShortenedNames() {
        Script script = createScript("var CategoryInfo category = new CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var ProductInfo product1 = new ProductInfo(productName = 'productName1')\n" +
                                     "var ProductInfo product2 = new ProductInfo(productName = 'productName2')\n" +
                                     "category.products += new ProductInfo[] { product1, product2 }\n" +
                                     "var ProductInfo[] addedProducts = new ProductInfo[] { product1, product2 }\n" +
                                     "category.products += addedProducts\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testCollectionAddWrongType() {
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var northwind::services::CategoryInfo category =\n" +
                                        "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                        "var northwind::services::ProductInfo product1 =\n" +
                                        "  new northwind::services::ProductInfo(productName = 'productName1')\n" +
                                        "category += product1"));
    }

    @Test
    void testCollectionAddWrongTypeWithShortenedNames() {
        assertThrows(JclScriptBuildException.class,
                     () -> createScript("var CategoryInfo category = new CategoryInfo(categoryName = 'Laptop')\n" +
                                        "var ProductInfo product1 = new ProductInfo(productName = 'productName1')\n" +
                                        "category += product1"));
    }

    @Test
    void testDelete() {
        Script script = createScript("var northwind::services::CategoryInfo cat1 =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Cat1')\n" +
                                     "var northwind::services::CategoryInfo cat2 =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Cat2')\n" +
                                     "delete cat1");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testDeleteWithShortenedNames() {
        Script script = createScript("var CategoryInfo cat1 = new CategoryInfo(categoryName = 'Cat1')\n" +
                                     "var CategoryInfo cat2 = new CategoryInfo(categoryName = 'Cat2')\n" +
                                     "delete cat1");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void initScenario() {
        Script script = createScript("var northwind::services::CategoryInfo category =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::types::Integer price = 10000\n" +
                                     "var northwind::types::String laptopNamePrefix = 'Laptop'\n" +
                                     "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(\n" +
                                     "  productName = laptopNamePrefix + 'Dell Vostro', unitPrice = price\n" +
                                     ")\n" +
                                     "var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo(\n" +
                                     "  productName = laptopNamePrefix + 'Lenovo Yoga', unitPrice = price * 2, category = category\n" +
                                     ")\n" +
                                     "product.category = category\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void initScenarioWithShortenedNames() {
        Script script = createScript("var CategoryInfo category =\n" +
                                     "  new CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::types::Integer price = 10000\n" +
                                     "var northwind::types::String laptopNamePrefix = 'Laptop'\n" +
                                     "var ProductInfo product = new ProductInfo(\n" +
                                     "  productName = laptopNamePrefix + 'Dell Vostro', unitPrice = price\n" +
                                     ")\n" +
                                     "var ProductInfo product2 = new ProductInfo(\n" +
                                     "  productName = laptopNamePrefix + 'Lenovo Yoga', unitPrice = price * 2, category = category\n" +
                                     ")\n" +
                                     "product.category = category\n");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testSetUnsetReference() {
        Script script = createScript("var northwind::services::CategoryInfo category =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(\n" +
                                     "  productName = 'product1', unitPrice = 100\n" +
                                     ")\n" +
                                     "product.category = category\n" +
                                     "var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo(\n" +
                                     " productName = 'product2', unitPrice = 100 * 2, category = category\n" +
                                     ")\n" +
                                     "unset product2.category");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testSetUnsetReferenceWithShortenedNames() {
        Script script = createScript("var CategoryInfo category = new CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var ProductInfo product = new ProductInfo(productName = 'product1', unitPrice = 100)\n" +
                                     "product.category = category\n" +
                                     "var ProductInfo product2 = new ProductInfo(productName = 'product2', unitPrice = 100 * 2, category = category)\n" +
                                     "unset product2.category");
        scriptModelResourceSupport.addContent(script);
    }

    private static Stream<String> testInvalidUnsetSource() {
        return Stream.of(
                "unset northwind::services::CategoryInfo",
                "unset northwind::services::ProductInfo.category",
                "unset northwind::services::ProductInfo.category.products",
                "unset northwind::services::ProductInfo.category.products.category"
        );
    }

    @ParameterizedTest
    @MethodSource("testInvalidUnsetSource")
    public void testInvalidUnset(String script) {
        JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(script));
        assertThat(exception.getMessage(), containsString(INVALID_UNSET_CALL));
    }

    @Test
    void testUnmappedStaticAttribute() {
        Script script = createScript("var northwind::types::Integer i = northwind::services::Tester.simpleArithmeticResult\n" +
                                     "var northwind::entities::Product p = northwind::services::Tester.p\n" +
                                     "var northwind::entities::Product[] ps = northwind::services::Tester.ps\n" +
                                     "var northwind::types::String productName = northwind::services::Tester.p.productName");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testUnmappedStaticAttributeWithShortenedNames() {
        Script script = createScript("var northwind::types::Integer i = Tester.simpleArithmeticResult\n" +
                                     "var northwind::entities::Product p = Tester.p\n" +
                                     "var northwind::entities::Product[] ps = Tester.ps\n" +
                                     "var northwind::types::String productName = Tester.p.productName");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testSpawn() {
        Script script = createScript("var northwind::services::CategoryInfo category =\n" +
                                     "  new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(\n" +
                                     "  productName = 'product1', unitPrice = 100\n" +
                                     ")\n" +
                                     "product.category = category\n" +
                                     "var northwind::services::ProductInfoExt productImplicit = product\n" +
                                     "var northwind::services::ProductInfoExt productExplicit = product as northwind::services::ProductInfoExt\n" +
                                     "var northwind::services::ProductInfo productImplicit2 = productExplicit\n" +
                                     "var northwind::services::InternationalOrderInfo io\n" +
                                     "var northwind::services::OrderInfo o = io\n" +
                                     "var northwind::services::InternationalOrderInfo io2 = o as northwind::services::InternationalOrderInfo\n" +
                                     "productExplicit.productName = 'product2Name'\n" +
                                     "(product as northwind::services::ProductInfoExt).productName = 'product3Name'");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testSpawnWithShortenedNames() {
        Script script = createScript("var CategoryInfo category =new CategoryInfo(categoryName = 'Laptop')\n" +
                                     "var ProductInfo product = new ProductInfo(productName = 'product1', unitPrice = 100)\n" +
                                     "product.category = category\n" +
                                     "var ProductInfoExt productImplicit = product\n" +
                                     "var ProductInfoExt productExplicit = product as ProductInfoExt\n" +
                                     "var ProductInfo productImplicit2 = productExplicit\n" +
                                     "var InternationalOrderInfo io\n" +
                                     "var OrderInfo o = io\n" +
                                     "var InternationalOrderInfo io2 = o as InternationalOrderInfo\n" +
                                     "productExplicit.productName = 'product2Name'\n" +
                                     "(product as ProductInfoExt).productName = 'product3Name'");
        scriptModelResourceSupport.addContent(script);
    }

    @Test
    void testSpawnError() {
        assertThrows(RuntimeException.class,
                     () -> createScript("var northwind::services::ProductInfo product\n" +
                                        "var northwind::services::OrderInfo o2 = product as northwind::services::OrderInfo\n"));
    }

    @Test
    void testSpawnErrorWithShortenedNames() {
        assertThrows(RuntimeException.class,
                     () -> createScript("var ProductInfo product\n" +
                                        "var OrderInfo o2 = product as OrderInfo\n"));
    }

    @Test
    void testEnvironmentVariableSupport() {
        createScript("var northwind::types::Integer i = northwind::types::Integer!getVariable('CATEGORY', 'value')");
        createScript("" +
                     "var northwind::types::String param = 'value'\n" +
                     "var northwind::types::Integer i = northwind::types::Integer!getVariable('CATEGORY', param)");
    }

    @Test
    void testMeasures() {
        Script script = createScript("var northwind::types::measured::MassStoredInKilograms kg = 1[kg]");
        assertThat(((AssignStatement) script.getBlocks().get(0).getStatements().get(1)).getUnitDividend(), Matchers.notNullValue());
    }

    @Test
    void testAdditionAssignmentTypeValidation() {
        // incompatible types
        final String body = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                            "categories += new northwind::services::ProductInfo(productName = 'pen')";
        JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
        assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

        // invalid expression
        final String body2 = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                             "categories += 2";
        JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
        assertTrue(exception2.getMessage().contains("Invalid expression"));

        // valid same type
        final String body3 = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                             "categories += new northwind::services::CategoryInfo(categoryName = 'fruits')";
        assertDoesNotThrow(() -> createScript(body3));

        // valid with common target entity
        final String body4 = "var northwind::entities::Category[] categories = northwind::entities::Category\n" +
                             "categories += new northwind::services::CategoryInfo(categoryName = 'fruits')";
        assertDoesNotThrow(() -> createScript(body4));
    }

    @Test
    void testAdditionAssignmentTypeValidationWithShortenedNames() {
        // incompatible types
        final String body = "var CategoryInfo[] categories = CategoryInfo\n" +
                            "categories += new ProductInfo(productName = 'pen')";
        JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
        assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

        // invalid expression
        final String body2 = "var CategoryInfo[] categories = CategoryInfo\n" +
                             "categories += 2";
        JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
        assertTrue(exception2.getMessage().contains("Invalid expression"));

        // valid same type
        final String body3 = "var CategoryInfo[] categories = CategoryInfo\n" +
                             "categories += new CategoryInfo(categoryName = 'fruits')";
        assertDoesNotThrow(() -> createScript(body3));

        // valid with common target entity
        final String body4 = "var northwind::entities::Category[] categories = northwind::entities::Category\n" +
                             "categories += new CategoryInfo(categoryName = 'fruits')";
        assertDoesNotThrow(() -> createScript(body4));
    }

    @Test
    void testRemoveAssignmentTypeValidation() {
        // incompatible types
        final String body = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                            "categories -= northwind::services::ProductInfo!any()";
        JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
        assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

        // invalid expression
        final String body2 = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                             "categories -= 2";
        JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
        assertTrue(exception2.getMessage().contains("Invalid expression"));

        // valid same type
        final String body3 = "var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
                             "categories -= northwind::services::CategoryInfo!any()";
        assertDoesNotThrow(() -> createScript(body3));

        // valid with common target entity
        final String body4 = "var northwind::entities::Category[] categories = northwind::entities::Category\n" +
                             "categories -= northwind::services::CategoryInfo!any()";
        assertDoesNotThrow(() -> createScript(body4));
    }

    @Test
    void testRemoveAssignmentTypeValidationWithShortenedNames() {
        // incompatible types
        final String body = "var CategoryInfo[] categories = CategoryInfo\n" +
                            "categories -= ProductInfo!any()";
        JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
        assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

        // invalid expression
        final String body2 = "var CategoryInfo[] categories = CategoryInfo\n" +
                             "categories -= 2";
        JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
        assertTrue(exception2.getMessage().contains("Invalid expression"));

        // valid same type
        final String body3 = "var CategoryInfo[] categories = CategoryInfo\n" +
                             "categories -= CategoryInfo!any()";
        assertDoesNotThrow(() -> createScript(body3));

        // valid with common target entity
        final String body4 = "var northwind::entities::Category[] categories = northwind::entities::Category\n" +
                             "categories -= CategoryInfo!any()";
        assertDoesNotThrow(() -> createScript(body4));
    }

    @Test
    public void testAssignmentTypeValidations() {
        createScript("var northwind::entities::Product[] products = new northwind::entities::Product[] {}\n" +
                     "var northwind::services::ProductInfo pi = new northwind::services::ProductInfo(productName = 'MousePad')\n" +
                     "\n" +
                     "products += pi\n" +
                     "products!any().unitPrice = 100\n" +
                     "if (products!any().unitPrice == 100) {\n" +
                     "   var northwind::services::ProductInfo pi2 = new northwind::services::ProductInfo(productName = 'MousePadExtra')\n" +
                     "}\n" +
                     "products -= pi\n" +
                     "\n" +
                     "var northwind::services::ProductInfo[] pis = northwind::entities::Product\n" +
                     "var northwind::entities::Product[] ps = northwind::services::ProductInfo\n" +
                     "\n" +
                     "var northwind::entities::Product p = new northwind::entities::Product(\n" +
                     "    productName = 'Laptop', unitPrice = 500000, \n" +
                     "    category = new northwind::services::CategoryInfo(categoryName = 'IT')\n" +
                     ")\n" +
                     "ps += p\n" +
                     "ps += new northwind::entities::Product(\n" +
                     "    productName = 'TV', unitPrice = 499000, \n" +
                     "    category = new northwind::services::CategoryInfo(categoryName = 'HOME')\n" +
                     ")\n" +
                     "ps -= p\n" +
                     "\n");
    }

    @Test
    public void testAssignmentTypeValidationsWithShortenedNames() {
        createScript("var northwind::entities::Product[] products = new northwind::entities::Product[] {}\n" +
                     "var ProductInfo pi = new ProductInfo(productName = 'MousePad')\n" +
                     "\n" +
                     "products += pi\n" +
                     "products!any().unitPrice = 100\n" +
                     "if (products!any().unitPrice == 100) {\n" +
                     "   var ProductInfo pi2 = new ProductInfo(productName = 'MousePadExtra')\n" +
                     "}\n" +
                     "products -= pi\n" +
                     "\n" +
                     "var ProductInfo[] pis = northwind::entities::Product\n" +
                     "var northwind::entities::Product[] ps = ProductInfo\n" +
                     "\n" +
                     "var northwind::entities::Product p = new northwind::entities::Product(\n" +
                     "    productName = 'Laptop', unitPrice = 500000, \n" +
                     "    category = new CategoryInfo(categoryName = 'IT')\n" +
                     ")\n" +
                     "ps += p\n" +
                     "ps += new northwind::entities::Product(\n" +
                     "    productName = 'TV', unitPrice = 499000, \n" +
                     "    category = new CategoryInfo(categoryName = 'HOME')\n" +
                     ")\n" +
                     "ps -= p\n" +
                     "\n");
    }

    @Test
    public void testInheritedOperationCall() {
        initResources("TestInheritedOperationCall-asm.model", "TestInheritedOperationCall-measure.model");

        createScript("var TestInheritedOperationCall::Cashier c = new TestInheritedOperationCall::Cashier(name = 'c', cashierID = 'eid')\n" +
                     "c.scheduleWork()\n",
                     "TestInheritedOperationCall", "Tester");
    }

    private static Stream<String> testEqualsWithBooleanExpressionsSource() {
        List<String> expressions = new ArrayList<>();

        List<String> booleanExpressions = List.of("true", "(1 == 1)", "this!isDefined()");
        List<String> operators = List.of("==", "!=");

        for (String left : booleanExpressions) {
            for (String right : booleanExpressions) {
                for (String operator : operators) {
                    expressions.add(String.format("var northwind::types::Boolean b = %1$s %2$s %3$s\n" +
                                                  "\n" +
                                                  "if (%1$s %2$s %3$s) {\n" +
                                                  "  var northwind::entities::Product[] ps = northwind::entities::Product\n" +
                                                  "}" +
                                                  "\n" +
                                                  "var northwind::entities::Product[] ps1 = northwind::entities::Product!filter(p | %1$s %2$s %3$s)",
                                                  left, operator, right));
                }
            }
        }

        return expressions.stream();
    }

    @ParameterizedTest
    @MethodSource("testEqualsWithBooleanExpressionsSource")
    public void testEqualsWithBooleanExpressions(final String expression) {
        assertDoesNotThrow(() -> createScript(expression));
    }

    private static Stream<String> testUsingNonFQNamesSource() {
        return Stream.of(
                "var ProductInfo ProductInfo = new ProductInfo(productName = 'MousePad')\n" +
                "ProductInfo.productName = 'apple'\n" +
                "var ProductInfo p = ProductInfo!filter(e | e.productName == ProductInfo.productName)",

                "var ProductInfo p",
                "var ProductInfo[] ps",
                "var ProductInfo p = new ProductInfo(productName = 'apple')",
                "var ProductInfo[] ps = new ProductInfo[] {}",

                "var ProductInfo[] ps = new ProductInfo[] {\n" +
                "  new ProductInfo(productName = 'apple'),\n" +
                "  new ProductInfo(productName = 'pear')\n" +
                "}",

                "var ProductInfo p = new ProductInfo(productName = 'apple')\n" +
                "var northwind::types::Boolean b = p!isAssignable(ProductInfo)",

                "var ProductInfo[] ps = ProductInfo!filter(ProductInfo |\n" +
                "  northwind::services::ProductInfo!any().productName == ProductInfo.productName\n" +
                ")",

                "var ProductInfo ProductInfo = new ProductInfo(productName = 'apple')\n" +
                "var ProductInfo[] ps = northwind::services::ProductInfo!filter(pi |\n" +
                "  northwind::services::ProductInfo!any().productName == ProductInfo.productName\n" +
                ")",

                "var ProductInfo p = new ProductInfo(productName = 'apple')\n" +
                "var ProductInfo pp = p as ProductInfo"
        );
    }

    @ParameterizedTest
    @MethodSource("testUsingNonFQNamesSource")
    public void testUsingNonFQNames(final String script) {
        assertDoesNotThrow(() -> createScript(script));
    }

    private static Stream<Entry<String, String>> testInvalidUsingNonFQNamesSource() {
        return Stream.of(
                Map.entry("var northwind::types::String s = String!getVariable('SYSTEM', 'variable')",
                          "Unknown symbol: String"),
                Map.entry("var productInfo ProductInfo = new ProductInfo(productName = 'MousePad')",
                          "Unknown symbol: productInfo"),
                Map.entry("var ProductInfo ProductInfo = new productInfo(productName = 'MousePad')",
                          "Unknown symbol: productInfo"),
                Map.entry("var ProductInfo ProductInfo = new ProductInfo(productName = 'MousePad')\n" +
                          "productInfo.productName = 'apple'\n",
                          "Unknown symbol: productInfo"),
                Map.entry("var ProductInfo p1 = new ProductInfo(productName = 'apple')\n" +
                          "var northwind::types::Boolean b = p1!isAssignable(productInfo)",
                          "Type not found: northwind::services::productInfo"),
                Map.entry("var ProductInfo p1 = new ProductInfo(productName = 'apple')\n" +
                          "var northwind::types::Boolean b = p1!isAssignable(northwind::services::productInfo)",
                          "Type not found: northwind::services::productInfo"),
                Map.entry("var ProductInfo ProductInfo = new ProductInfo(productName = 'apple')\n" +
                          "var ProductInfo[] ps = northwind::services::ProductInfo!filter(pi |\n" +
                          "  ProductInfo!any().productName == ProductInfo.productName\n" +
                          ")",
                        /*[ ObjectVariableReference ]*/"cannot be cast to class hu.blackbelt.judo.meta.expression.CollectionExpression")
        );
    }

    @ParameterizedTest
    @MethodSource("testInvalidUsingNonFQNamesSource")
    public void testInvalidUsingNonFQNames(final Entry<String, String> scriptEntry) {
        JclScriptBuildException exception = assertThrows(
                JclScriptBuildException.class, () -> createScript(scriptEntry.getKey()));
        assertThat(exception.getMessage(), containsString(scriptEntry.getValue()));
    }

    @Test
    public void testComplexQueryCall() {
        initResources("ParameterizedQueryTest-asm.model", "ParameterizedQueryTest-measure.model");

        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var Tester[] ts = t.cq(new QueryInput(attribute = 'T'))",
                                              "ParameterizedQueryTest", "Tester"));
        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var Tester tn = t.cq(new QueryInput(attribute = 'T'))!any()",
                                              "ParameterizedQueryTest", "Tester"));
        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var Tester tn = t.cq(new QueryInput(attribute = 'T'))!filter(_t | _t.name == 'T')!any()",
                                              "ParameterizedQueryTest", "Tester"));

        JclScriptBuildException exception =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                                "var Tester[] ts = t.cq()",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception.getMessage(), containsString(EMPTY_QUERY_INPUT));

        JclScriptBuildException exception1 =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                                "var Tester[] ts = t.ss(new QueryInput(attribute = 'T'))",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception1.getMessage(),
                   containsString(String.format(UNKNOWN_CALLABLE_FEATURE_FORMAT, "ParameterizedQueryTest._default_transferobjecttypes.Tester", "ss")));

        JclScriptBuildException exception2 =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var Tester[] ts = Tester.cq(new QueryInput(attribute = 'T'))",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception2.getMessage(),
                   containsString(String.format(UNSUPPORTED_STATIC_QUERY_CALL_FORMAT, "ParameterizedQueryTest._default_transferobjecttypes.Tester", "cq")));
    }

    @Test
    public void testPrimitiveQueryCall() {
        initResources("ParameterizedQueryTest-asm.model", "ParameterizedQueryTest-measure.model");

        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var Tester tnew = new Tester(name = t.pq(new QueryInput(attribute = 'T')))",
                                              "ParameterizedQueryTest", "Tester"));
        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var ParameterizedQueryTest::types::String s = t.pq(new QueryInput(attribute = 'T'))" +
                                              "var Tester tnew = new Tester(name = s)",
                                              "ParameterizedQueryTest", "Tester"));
        assertDoesNotThrow(() -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                              "var ParameterizedQueryTest::types::String s = t.pq(new QueryInput(attribute = 'T'))!first(1)" +
                                              "var Tester tnew = new Tester(name = s)",
                                              "ParameterizedQueryTest", "Tester"));

        JclScriptBuildException exception =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                                "var ParameterizedQueryTest::types::String s = t.pq()",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception.getMessage(), containsString(EMPTY_QUERY_INPUT));

        JclScriptBuildException exception1 =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var Tester t = new Tester(name = 'T')\n" +
                                                "var ParameterizedQueryTest::types::String s = t.ss(new QueryInput(attribute = 'T'))" +
                                                "var Tester tnew = new Tester(name = s)",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception1.getMessage(),
                   containsString(String.format(UNKNOWN_CALLABLE_FEATURE_FORMAT, "ParameterizedQueryTest._default_transferobjecttypes.Tester", "ss")));

        JclScriptBuildException exception2 =
                assertThrows(JclScriptBuildException.class,
                             () -> createScript("var ParameterizedQueryTest::types::String s = Tester.pq(new QueryInput(attribute = 'T'))" +
                                                "var Tester tnew = new Tester(name = s)",
                                                "ParameterizedQueryTest", "Tester"));
        assertThat(exception2.getMessage(),
                containsString(String.format(UNSUPPORTED_STATIC_QUERY_CALL_FORMAT, "ParameterizedQueryTest._default_transferobjecttypes.Tester", "pq")));
    }

}
