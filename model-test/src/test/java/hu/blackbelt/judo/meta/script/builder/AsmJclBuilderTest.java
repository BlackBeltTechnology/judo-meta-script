package hu.blackbelt.judo.meta.script.builder;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.epsilon.runtime.execution.ExecutionContext;
import hu.blackbelt.epsilon.runtime.execution.api.Log;
import hu.blackbelt.epsilon.runtime.execution.impl.Slf4jLog;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport.scriptModelResourceSupportBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
	public void setup() {
		initResources("src/test/model/asm.model", "src/test/model/measure.model");
	}

	private void initResources(String asmModelPath, String measureModelPath) {
		try {
			AsmModelResourceSupport asmModelResourceSupport = AsmModelResourceSupport
					.loadAsm(AsmModelResourceSupport.LoadArguments.asmLoadArgumentsBuilder()
							.file(new File(asmModelPath)).uri(URI.createURI("urn:test.judo-meta-asm"))
							.build());
			asmResource = asmModelResourceSupport.getResource();
			MeasureModelResourceSupport measureModelResourceSupport = MeasureModelResourceSupport
					.loadMeasure(MeasureModelResourceSupport.LoadArguments.measureLoadArgumentsBuilder()
							.file(new File(measureModelPath))
							.uri(URI.createURI("urn:test.judo-meta-measure")).build());
			measureResource = measureModelResourceSupport.getResource();
			
			scriptModelResourceSupport = scriptModelResourceSupportBuilder()
					.uri(URI.createFileURI("urn:test.judo-meta-script")).build();

			scriptAdapter = new AsmScriptExpressionModelAdapter(asmModelResourceSupport.getResourceSet(),
					measureModelResourceSupport.getResourceSet());
			
			exprAdapter = new AsmModelAdapter(asmModelResourceSupport.getResourceSet(),
					measureModelResourceSupport.getResourceSet());
			
			expressionBuilder = new JqlExpressionBuilder<>(scriptAdapter, scriptModelResourceSupport.getResource());
			expressionBuilder.setResolveDerived(false);
			scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(scriptAdapter));
			
			scriptUtils = new ScriptUtils(scriptModelResourceSupport.getResourceSet(), false);

		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	private void runEpsilon() throws Exception {
		Log log = new Slf4jLog();

		// Execution context
		executionContext = executionContextBuilder().log(log).resourceSet(scriptModelResourceSupport.getResourceSet())
				.metaModels(Collections.emptyList())
				.modelContexts(ImmutableList.of(
						wrappedEmfModelContextBuilder().log(log).name("NORTHWIND").validateModel(false)
								.aliases(ImmutableList.of("ASM")).resource(asmResource).build(),
						wrappedEmfModelContextBuilder().log(log).name("NORTHWIND_MEASURES").validateModel(false)
								.aliases(ImmutableList.of("MEASURES")).resource(measureResource).build(),
						wrappedEmfModelContextBuilder().log(log).name("SCRIPT").validateModel(true)
								.aliases(ImmutableList.of("SCRIPT"))
								.resource(scriptModelResourceSupport.getResource()).build()))
				.injectContexts(ImmutableMap.of("scriptAdapter", scriptAdapter,
											"scriptUtils", scriptUtils,
											"exprAdapter", exprAdapter)).build();

		// run the model / metadata loading
		executionContext.load();

		// Transformation script
		executionContext.executeProgram(evlExecutionContextBuilder()
				.source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
				.expectedErrors(Collections.emptyList()).expectedWarnings(Collections.emptyList()).build());

		executionContext.commit();
		executionContext.close();
	}

	@AfterEach
	void tearDown(final TestInfo testInfo) throws Exception {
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
				newTypeNameBuilder().withNamespace(namespace).withName(name).build(), "test");
		log.debug(script.toString());
		runEpsilon();
		return script;
	}

	@Test
	void declaration() {
		assertThrows(Exception.class, () -> createScript("var b"));

		ScriptDeclaration declaration = (ScriptDeclaration) createScript("var northwind::types::Integer a").getBlocks()
				.get(0).getStatements().get(0);
		assertThat(declaration.getVariable().getName(), is("a"));
		assertThat(declaration.getVariable(), instanceOf(IntegerVariable.class));

		ScriptDeclaration toDeclaration = (ScriptDeclaration) createScript("var northwind::services::OrderInfo oi")
				.getBlocks().get(0).getStatements().get(0);
	}

	@Test
	void redeclare() {
		assertThrows(Exception.class,
				() -> createScript("" + "var northwind::types::Integer a\n" + "var northwind::types::Integer a"));
		assertThrows(Exception.class, () -> createScript("" + "var northwind::types::Integer a\n"
				+ "{ var northwind::types::Integer b \n" + " { var northwind::types::Integer b }\n" + "}"));
	}

	@Test
	void assignment() {
		String scriptBody = "" + "var northwind::types::Double a = 1.0\n" + "var northwind::types::Double b = 2"
				+ "a = b";
		Script script = createScript(scriptBody);

		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void immutable() {
		Script script = createScript(
				"" + "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(productName='p')\n"
						+ "var immutable northwind::services::ProductInfo p = immutable product\n"
						+ "var immutable northwind::services::CategoryInfo c = immutable (mutable p).category\n"
						+ "(mutable c).categoryName = '22'");

		scriptModelResourceSupport.addContent(script);
	}
	
   @Test
    void immutableNavigation() {
        Script script = createScript(
                "" + "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(productName='p')\n"
                    + "var immutable northwind::services::ProductInfo p = immutable product\n"
                    + "var immutable northwind::services::CategoryInfo c = p.category\n");
        scriptModelResourceSupport.addContent(script);
    }


	@Test
	void immutableReferenceSet() {
		createScript(""
				+ "var immutable northwind::services::CategoryInfo c = new immutable northwind::services::CategoryInfo(categoryName='cat')\n"
				+ "(mutable c).categoryName= 'categoryName'\n"
				+ "var immutable northwind::services::ProductInfo p = new immutable northwind::services::ProductInfo(productName='p')\n"
				+ "(mutable (immutable (mutable p))).category = mutable c");
	}

	@Test
	void immutableAssignment() {
		Script script = createScript(
				"" + "var northwind::services::ProductInfo product = new northwind::services::ProductInfo(productName='prod')\n"
						+ "var immutable northwind::services::ProductInfo p = immutable product");
		scriptModelResourceSupport.addContent(script);
	}
	
	@Test
	void immutableReturn() {
		assertThrows(JclScriptBuildException.class, () -> createScript(
				"var northwind::services::ProductInfo product = new northwind::services::ProductInfo()\n" + 
				"var immutable northwind::services::ProductInfo p = immutable product\n"
				+ "return product"));
		assertThrows(JclScriptBuildException.class, () -> createScript(
				"var northwind::entities::Order order = new northwind::entities::Order()\n" + 
				"var immutable northwind::entities::Order io = immutable order\n"
				+ "return io"));				
	}

	@Test
	void assignmentMulti() {
		String scriptBody = "var northwind::services::OrderInfo[] allOrders = new northwind::services::OrderInfo[] { new northwind::services::OrderInfo(), new northwind::services::OrderInfo() }";
		Script script = createScript(scriptBody);

		scriptModelResourceSupport.addContent(script);

	}

	@Test
	void declarationMulti() {
		String scriptBody = "var northwind::services::OrderInfo[] allOrders";
		Script script = createScript(scriptBody);
		assertThat(script.getBlocks().get(0).getStatements().size(), is(2));
		assertThat(script.getBlocks().get(0).getStatements().get(1), instanceOf(AssignStatement.class));

		scriptModelResourceSupport.addContent(script);

	}

	@Test
	void assignmentMultiBadType() {
		String scriptBody = "var northwind::services::OrderInfo allOrders = new northwind::services::OrderInfo[] { new northwind::services::OrderInfo() }";
		assertThrows(Exception.class, () -> createScript(scriptBody));
	}

	@Test
	void assignmentMultiSelect() {
		String scriptBody = "var northwind::services::ProductInfo[] allProducts = northwind::services::ProductInfo";
		Script script = createScript(scriptBody);
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void forLoop() {
		String scriptBody = "var northwind::services::CategoryInfo[] cats\n" + "for (product in cats.products) { }";
		createScript(scriptBody);
		String forRedeclares = "var northwind::services::CategoryInfo[] cats\n"
				+ "var northwind::services::ProductInfo product\n" + "for (product in cats.products) { }";
		assertThrows(Exception.class, () -> createScript(forRedeclares));
		String forUses = "" + "var northwind::services::CategoryInfo[] cats\n" + "for (product in cats.products) {\n"
				+ "product.productName = 'Test'\n" + "}";
		Script script = createScript(forUses);
		scriptModelResourceSupport.addContent(script);

	}

	@Test
	void ifStatement() {
		Script script1 = createScript(
				"if (true) { var northwind::types::Integer i = 0 } else { var northwind::types::Integer i = 1}");
		Script script2 = createScript(
				"var northwind::services::CategoryInfo c; if (c.categoryName!length() > 1) { var northwind::types::Integer i = c.categoryName!length() }");

		scriptModelResourceSupport.addContent(script1);
		scriptModelResourceSupport.addContent(script2);

	}

	@Test
	void whileStatement() {
		Script script = createScript(
				"var northwind::types::Integer i = 100; while (i > 0) { i = i-1; var northwind::types::Integer j = i+1 } var northwind::types::Integer j = i");
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void blockScoping() {
		String stringBody = "" + "var northwind::services::CategoryInfo var1\n" + "{ 'My second block' | \n"
				+ "var northwind::services::CategoryInfo var2\n" + "}\n"
				+ "var northwind::services::ProductInfo var2\n";
		Script script = createScript(stringBody);
		scriptModelResourceSupport.addContent(script);

	}

	@Test
	void boundOperation() {
		Script script1 = createScript("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()\n"
				+ "var northwind::services::OrderItem createdItem = oi._createItems()\n"
				+ "var northwind::services::OrderItem createdItem2 = oi._createItems(new northwind::services::OrderItem())\n"
				+ "var northwind::services::OrderItem createdItem3 = oi._createItems(createdItem)\n"
				+ "oi._createItems()\n" + "oi._createItems(createdItem2)");
		Script script2 = createScript(
				"var northwind::services::CategoryInfo ci = new northwind::services::CategoryInfo(categoryName='cat')\n"
						+ "var northwind::entities::Product[] products = ci._getProducts()");
		assertThrows(JclScriptBuildException.class, () -> createScript(
				"var immutable northwind::services::CategoryInfo ci = new immutable northwind::services::CategoryInfo()\n"
						+ "var northwind::entities::Product[] products = ci._getProducts()"));		

		scriptModelResourceSupport.addContent(script1);
		scriptModelResourceSupport.addContent(script2);
	}

	@Test
	void unboundOperation() {
		Script script = createScript("northwind::services::ProductInfo._deleteAllProductsForExternalAP()");

		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void createStatement() {
		Script script = createScript("new northwind::services::OrderInfo()\n"
				+ "new northwind::services::CategoryInfo(categoryName = 'category')");
		assertThat(((NewStatement)script.getBlocks().get(0).getStatements().get(1)).getParameters().size(), is(1));
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void createStatementDefaultParam() {
		Script script = createScript("new northwind::services::CategoryInfo('category')");
		scriptModelResourceSupport.addContent(script);
		Script script2 = createScript(
		        "var northwind::types::String catName = 'category'\n"
		        + "new northwind::services::CategoryInfo(catName)");
	      scriptModelResourceSupport.addContent(script2);
	}

	@Test
	void createStatementDeclaration() {
		Script script = createScript("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()");
		ScriptDeclaration declaration = (ScriptDeclaration) script.getBlocks().get(0).getStatements().get(0);
		AssignStatement assignStatement = (AssignStatement) script.getBlocks().get(0).getStatements().get(1);
		NewStatement newStatement = (NewStatement) ((ScriptExpressionReference) assignStatement.getValue())
				.getExpression();
		assertThat(newStatement.getName(), is("OrderInfo"));
		assertThat(((TypedObjectVariable) declaration.getVariable()).getTypeName().getName(), is("OrderInfo"));

		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void createEntity() {
		Script script = createScript(
				"" + "var northwind::entities::Employee employee = new northwind::entities::Employee()\n"
						+ "var northwind::types::String notes = employee.notes");

		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void createStatementAssignment() {
		Script script = createScript(
				"var northwind::services::OrderInfo oi\n" + "oi = new northwind::services::OrderInfo()");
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
	void testDefinedVariable() {
		Script script = createScript("var immutable northwind::services::Tester holder = input\n" +
				"var northwind::types::Boolean b = holder!isDefined()");
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void testMultiCreate() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo("
				+ "categoryName = 'Laptop',"
				+ "products = new northwind::services::ProductInfo[] { new northwind::services::ProductInfo(productName = 'product1'), new northwind::services::ProductInfo(productName = 'product2') })\n");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void createContainment() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::entities::Employee e = new northwind::entities::Employee("
				+ "address = new northwind::entities::Address(address = 'addressValue', city='city', postalCode='1000'))");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void setContainment() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::entities::Employee e = new northwind::entities::Employee()\n"
				+ "e.address = new northwind::entities::Address(address = 'addressValue', city='Budapest', postalCode='1111')\n"
				+ "e.category = new northwind::entities::Category(categoryName = 'categoryName')\n"
				+ "var northwind::entities::Address address = new northwind::entities::Address(city='Budapest', postalCode='1111', address = 'address2Value')\n"
				+ "e.address = address\n" + "e.address = e.address\n" + "unset e.address\n" + "unset e.category");
		Script script = createScript(scriptBody.toString());
		ScriptStatement scriptStatement = script.getBlocks().get(0).getStatements().get(2);

		scriptModelResourceSupport.addContent(script);

		assertTrue(((AssignStatement) scriptStatement).isEmbedded());
		assertFalse(((AssignStatement) script.getBlocks().get(0).getStatements().get(3)).isEmbedded());
		assertTrue(((ScriptUnsetStatement) script.getBlocks().get(0).getStatements().get(8)).isEmbedded());
		assertFalse(((ScriptUnsetStatement) script.getBlocks().get(0).getStatements().get(9)).isEmbedded());
	}

	@Test
	void addContainment() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::entities::Order o = new northwind::entities::Order()"
				+ "o.items += new northwind::entities::OrderDetail()\n"
				+ "var northwind::entities::OrderDetail od = new northwind::entities::OrderDetail()\n"
				+ "o.items += od\n" + "o.items -= od");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
		assertTrue(((AddStatement) script.getBlocks().get(0).getStatements().get(2)).isEmbedded());
		assertTrue(((AddStatement) script.getBlocks().get(0).getStatements().get(5)).isEmbedded());
		assertTrue(((RemoveStatement) script.getBlocks().get(0).getStatements().get(6)).isEmbedded());
	}

	@Test
	void testCollectionAdd() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
		scriptBody.append("var northwind::services::ProductInfo product1 = new northwind::services::ProductInfo(productName = 'productName1')\n");
		scriptBody.append("category.products += product1\n");
		scriptBody.append("category.products += new northwind::services::ProductInfo(productName = 'productName2')\n");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
		assertThat(script.getBlocks().get(0).getStatements().size(), is(6));
	}

	@Test
	void testCollectionAddAll() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
		scriptBody.append("var northwind::services::ProductInfo product1 = new northwind::services::ProductInfo(productName = 'productName1')\n");
		scriptBody.append("var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo(productName = 'productName2')\n");
		scriptBody.append("category.products += new northwind::services::ProductInfo[] { product1, product2 }\n");
		scriptBody.append("var northwind::services::ProductInfo[] addedProducts = new northwind::services::ProductInfo[] { product1, product2 }\n");
		scriptBody.append("category.products += addedProducts\n");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void testCollectionAddWrongType() {
		String scriptBody = ""
				+ "var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n"
				+ "var northwind::services::ProductInfo product1 = new northwind::services::ProductInfo(productName = 'productName1')\n"
				+ "category += product1";
		assertThrows(JclScriptBuildException.class, () -> createScript(scriptBody));
	}

	@Test
	void testDelete() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append(
				"var northwind::services::CategoryInfo cat1 = new northwind::services::CategoryInfo(categoryName = 'Cat1')\n");
		scriptBody.append(
				"var northwind::services::CategoryInfo cat2 = new northwind::services::CategoryInfo(categoryName = 'Cat2')\n");
		scriptBody.append("delete cat1");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void initScenario() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append(
				"var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
		scriptBody.append("var northwind::types::Integer price = 10000");
		scriptBody.append("var northwind::types::String laptopNamePrefix = 'Laptop '");
		scriptBody.append("var northwind::services::ProductInfo product = new northwind::services::ProductInfo("
				+ "productName = laptopNamePrefix + 'Dell Vostro'," + "unitPrice = price" + ")\n");
		scriptBody.append("var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo("
				+ "productName = laptopNamePrefix + 'Lenovo Yoga'," + "unitPrice = price * 2," + "category = category"
				+ ")\n");
		scriptBody.append("product.category = category\n");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void testSetUnsetReference() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append(
				"var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
		scriptBody.append("var northwind::services::ProductInfo product = new northwind::services::ProductInfo("
				+ "productName = 'product1'," + "unitPrice = 100" + ")\n");
		scriptBody.append("product.category = category\n");
		scriptBody.append("var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo("
				+ "productName = 'product2'," + "unitPrice = 100 * 2," + "category = category" + ")\n");
		scriptBody.append("unset product2.category");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}

	@Test
	void testUnmappedStaticAttribute() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append(
				"var northwind::types::Integer i = northwind::services::Tester.simpleArithmeticResult\n" +
				"var northwind::entities::Product p = northwind::services::Tester.p\n" +
				"var northwind::entities::Product[] ps = northwind::services::Tester.ps\n" +
				"var northwind::types::String productName = northwind::services::Tester.p.productName");

		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}
	
	@Test
	void testSpawn() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append(
				"var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
		scriptBody.append("var northwind::services::ProductInfo product = new northwind::services::ProductInfo("
				+ "productName = 'product1'," + "unitPrice = 100" + ")\n");
		scriptBody.append("product.category = category\n");
		scriptBody.append("var northwind::services::ProductInfoExt productImplicit = product\n");
		scriptBody.append("var northwind::services::ProductInfoExt productExplicit = product as northwind::services::ProductInfoExt\n");
		scriptBody.append("var northwind::services::ProductInfo productImplicit2 = productExplicit\n");
		scriptBody.append("var northwind::services::InternationalOrderInfo io\n");
		scriptBody.append("var northwind::services::OrderInfo o = io\n");
		scriptBody.append("var northwind::services::InternationalOrderInfo io2 = o as northwind::services::InternationalOrderInfo\n");
		scriptBody.append("productExplicit.productName = 'product2Name'\n");
		scriptBody.append("(product as northwind::services::ProductInfoExt).productName = 'product3Name'");
		Script script = createScript(scriptBody.toString());
		scriptModelResourceSupport.addContent(script);
	}
	
	@Test
	void testSpawnError() {
		StringBuilder scriptBody = new StringBuilder();
		scriptBody.append("var northwind::services::ProductInfo product\n"
				+ "var northwind::services::OrderInfo o2 = product as northwind::services::OrderInfo\n");
		assertThrows(RuntimeException.class, () -> createScript(scriptBody.toString()));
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
        assertThat(((AssignStatement)script.getBlocks().get(0).getStatements().get(1)).getUnitDividend(), Matchers.notNullValue());
    }

	@Test
	void testAdditionAssignmentTypeValidation() {
		// incompatible types
		final String body = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories += new northwind::services::ProductInfo(productName = 'pen')";
		JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
		assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

		// invalid expression
		final String body2 = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories += 2";
		JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
		assertTrue(exception2.getMessage().contains("Invalid expression"));

		// valid same type
		final String body3 = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories += new northwind::services::CategoryInfo(categoryName = 'fruits')";
		assertDoesNotThrow(() -> createScript(body3));

		// valid with common target entity
		final String body4 = "" +
				"var northwind::entities::Category[] categories = northwind::entities::Category\n" +
				"categories += new northwind::services::CategoryInfo(categoryName = 'fruits')";
		assertDoesNotThrow(() -> createScript(body4));
	}

	@Test
	void testRemoveAssignmentTypeValidation() {
		// incompatible types
		final String body = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories -= northwind::services::ProductInfo!any()";
		JclScriptBuildException exception = assertThrows(JclScriptBuildException.class, () -> createScript(body));
		assertTrue(exception.getMessage().contains("northwind::services::CategoryInfo and northwind::services::ProductInfo are incompatible types"));

		// invalid expression
		final String body2 = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories -= 2";
		JclScriptBuildException exception2 = assertThrows(JclScriptBuildException.class, () -> createScript(body2));
		assertTrue(exception2.getMessage().contains("Invalid expression"));

		// valid same type
		final String body3 = "" +
				"var northwind::services::CategoryInfo[] categories = northwind::services::CategoryInfo\n" +
				"categories -= northwind::services::CategoryInfo!any()";
		assertDoesNotThrow(() -> createScript(body3));

		// valid with common target entity
		final String body4 = "" +
				"var northwind::entities::Category[] categories = northwind::entities::Category\n" +
				"categories -= northwind::services::CategoryInfo!any()";
		assertDoesNotThrow(() -> createScript(body4));
	}

	@Test
	public void testAssignmentTypeValidations() {
		String script = "" +
						"var northwind::entities::Product[] products = new northwind::entities::Product[] {}\n" +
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
						"	productName = 'Laptop', unitPrice = 500000, \n" +
						"	category = new northwind::services::CategoryInfo(categoryName = 'IT')\n" +
						")\n" +
						"ps += p\n" +
						"ps += new northwind::entities::Product(\n" +
						"	productName = 'TV', unitPrice = 499000, \n" +
						"	category = new northwind::services::CategoryInfo(categoryName = 'HOME')\n" +
						")\n" +
						"ps -= p\n" +
						"\n";
		createScript(script);
	}

	@Test
	public void testInheritedOperationCall() throws Exception {
		tearDown(null);
		initResources("src/test/model/TestInheritedOperationCall-asm.model", "src/test/model/TestInheritedOperationCall-measure.model");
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

}
