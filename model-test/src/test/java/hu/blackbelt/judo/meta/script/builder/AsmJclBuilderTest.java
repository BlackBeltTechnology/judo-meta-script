package hu.blackbelt.judo.meta.script.builder;

import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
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
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

public class AsmJclBuilderTest {

    private Resource asmResource;
    private Resource measureResource;
    private ExpressionModelResourceSupport expressionModelResourceSupport;
    private AsmScriptExpressionModelAdapter modelAdapter;
    private JqlExpressionBuilder<EClassifier, EDataType, EAttribute, EEnum, EClass, EClass, EReference, EClassifier, Measure, Unit> expressionBuilder;
    private JclScriptBuilder scriptBuilder;

    @BeforeEach
    public void setup() {
        initResources(null);
    }

    private void initResources(EObject model) {
        try {
            AsmModelResourceSupport asmModelResourceSupport = AsmModelResourceSupport.loadAsm(AsmModelResourceSupport.LoadArguments.asmLoadArgumentsBuilder()
                    .file(new File("src/test/model/asm.model"))
                    .uri(URI.createURI("urn:test.judo-meta-asm"))
                    .build());
            asmResource = asmModelResourceSupport.getResource();
            if (model != null) {
                asmResource.getContents().add(model);
            }
            MeasureModelResourceSupport measureModelResourceSupport = MeasureModelResourceSupport.loadMeasure(MeasureModelResourceSupport.LoadArguments.measureLoadArgumentsBuilder()
                    .file(new File("src/test/model/measure.model"))
                    .uri(URI.createURI("urn:test.judo-meta-measure"))
                    .build());
            measureResource = measureModelResourceSupport.getResource();
            expressionModelResourceSupport = ExpressionModelResourceSupport.expressionModelResourceSupportBuilder()
                    .uri(URI.createURI("urn:test.judo-meta-expression"))
                    .build();
            modelAdapter = new AsmScriptExpressionModelAdapter(asmModelResourceSupport.getResourceSet(), measureModelResourceSupport.getResourceSet());
            expressionBuilder = new JqlExpressionBuilder<>(modelAdapter, expressionModelResourceSupport.getResource());
            scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(modelAdapter));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Script createScript(String scriptBody) {
        try {
            Script script = scriptBuilder.createScript(scriptBody, newTypeNameBuilder().withNamespace("northwind::services").withName("Tester").build(), "test");
            System.out.println(script);
            return script;
        } catch (JclScriptBuildException e) {
            e.getErrors().stream().forEach(error -> System.out.println(error.getDescription()));
            throw e;
        }
    }

    @Test
    void declaration() {
        assertThrows(Exception.class, () -> createScript("var b"));

        ScriptDeclaration declaration = (ScriptDeclaration) createScript("var northwind::types::Integer a").getBlocks().get(0).getStatements().get(0);
        assertThat(declaration.getVariable().getName(), is("a"));
        assertThat(declaration.getVariable(), instanceOf(IntegerVariable.class));

        ScriptDeclaration toDeclaration = (ScriptDeclaration) createScript("var northwind::services::OrderInfo oi").getBlocks().get(0).getStatements().get(0);
    }

    @Test
    void redeclare() {
        assertThrows(Exception.class, () -> createScript("" +
                "var northwind::types::Integer a\n" +
                "var northwind::types::Integer a"));
        assertThrows(Exception.class, () -> createScript("" +
                "var northwind::types::Integer a\n" +
                "{ var northwind::types::Integer b \n" +
                " { var northwind::types::Integer b }\n" +
                "}"));
    }

    @Test
    void assignment() {
        String scriptBody = "" +
                "var northwind::types::Double a = 1.0\n" +
                "var northwind::types::Double b = 2" +
                "a = b";
        Script script = createScript(scriptBody);
    }

    @Test
    void immutable() {
        Script script = createScript("" +
                "var northwind::services::ProductInfo product = new northwind::services::ProductInfo()\n" +
                "var immutable northwind::services::ProductInfo p = immutable product\n" +
                "var immutable northwind::services::CategoryInfo c = immutable (mutable p).category\n" +
                "(mutable c).categoryName = '22'");
        System.out.println(script);
    }

    @Test
    void immutableReferenceSet() {
        createScript("" +
           "var immutable northwind::services::CategoryInfo c = new immutable northwind::services::CategoryInfo()\n" +
            "(mutable c).categoryName= 'categoryName'\n" +
            "var immutable northwind::services::ProductInfo p = new immutable northwind::services::ProductInfo()\n" +
            "(mutable (immutable (mutable p))).category = c"
        );
    }

    @Test
    void immutableAssignment() {
        Script script = createScript("" +
                "var northwind::services::ProductInfo product = new northwind::services::ProductInfo()\n" +
                "var immutable northwind::services::ProductInfo p = immutable product");
    }


    @Test
    void assignmentMulti() {
        String scriptBody = "var northwind::services::OrderInfo[] allOrders = new northwind::services::OrderInfo[] { new northwind::services::OrderInfo(), new northwind::services::OrderInfo() }";
        Script script = createScript(scriptBody);
    }

    @Test
    void declarationMulti() {
        String scriptBody = "var northwind::services::OrderInfo[] allOrders";
        Script script = createScript(scriptBody);
        assertThat(script.getBlocks().get(0).getStatements().size(), is(2));
        assertThat(script.getBlocks().get(0).getStatements().get(1), instanceOf(AssignStatement.class));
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
    }

    @Test
    void forLoop() {
        String scriptBody = "var northwind::services::CategoryInfo[] cats\n" +
                "for (product in cats.products) { }";
        createScript(scriptBody);
        String forRedeclares = "var northwind::services::CategoryInfo[] cats\n" +
                "var northwind::services::ProductInfo product\n" +
                "for (product in cats.products) { }";
        assertThrows(Exception.class, () -> createScript(forRedeclares));
        String forUses = "" +
                "var northwind::services::CategoryInfo[] cats\n" +
                "for (product in cats.products) {\n" +
                "product.productName = 'Test'\n" +
                "}";
        createScript(forUses);
    }

    @Test
    void ifStatement() {
        createScript("if (true) { var northwind::types::Integer i = 0 } else { var northwind::types::Integer i = 1}");
        createScript("var northwind::services::CategoryInfo c; if (c.categoryName!length() > 1) { var northwind::types::Integer i = c.categoryName!length() }");
    }

    @Test
    void whileStatement() {
        createScript("var northwind::types::Integer i = 100; while (i > 0) { i = i-1; var northwind::types::Integer j = i+1 } var northwind::types::Integer j = i");
    }


    @Test
    void blockScoping() {
        String stringBody = "" +
                "var northwind::services::CategoryInfo var1\n" +
                "{ 'My second block' | \n" +
                "var northwind::services::CategoryInfo var2\n" +
                "}\n" +
                "var northwind::services::ProductInfo var2\n";
        createScript(stringBody);

    }

    @Test
    void boundOperation() {
        Script script = createScript(
                "var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()\n" +
                "var northwind::services::OrderItem createdItem = oi._createItems()\n"+
                "var northwind::services::OrderItem createdItem2 = oi._createItems(new northwind::services::OrderItem())\n" +
                "var northwind::services::OrderItem createdItem3 = oi._createItems(createdItem)\n" +
                "oi._createItems()\n" +
                "oi._createItems(createdItem2)");
        script = createScript(
                "var northwind::services::CategoryInfo ci = new northwind::services::CategoryInfo()\n" +
                "var northwind::entities::Product[] products = ci._getProducts()");
    }

    @Test
    void unboundOperation() {
        createScript("northwind::services::ProductInfo._deleteAllProductsForExternalAP()");
    }

    @Test
    void createStatement() {
        Script script = createScript("new northwind::services::OrderInfo()\n" +
                "new northwind::services::CategoryInfo(categoryName = 'category')");
    }

    @Test
    void createStatementDefaultParam() {
        createScript("new northwind::services::CategoryInfo('category')");
    }

    @Test
    void createStatementDeclaration() {
        Script script = createScript("var northwind::services::OrderInfo oi = new northwind::services::OrderInfo()");
        ScriptDeclaration declaration = (ScriptDeclaration) script.getBlocks().get(0).getStatements().get(0);
        AssignStatement assignStatement = (AssignStatement) script.getBlocks().get(0).getStatements().get(1);
        NewStatement newStatement = (NewStatement) ((ScriptExpressionReference)assignStatement.getValue()).getExpression();
        assertThat(newStatement.getName(), is("OrderInfo"));
        assertThat(((TypedObjectVariable) declaration.getVariable()).getTypeName().getName(), is("OrderInfo"));
    }

    @Test
    void createEntity() {
        createScript("" +
                "var northwind::entities::Employee employee = new northwind::entities::Employee()\n" +
                "var northwind::types::String notes = employee.notes");
    }

    @Test
    void createStatementAssignment() {
        Script script = createScript("var northwind::services::OrderInfo oi\n" +
                "oi = new northwind::services::OrderInfo()");
        System.out.println(script);
    }

    @Test
    void testReturn() {
        Script script = createScript("return 'a' + 'b'");
    }

    @Test
    void returnThis() {
        Script script = createScript("return this");
        System.out.println(script);
    }

    @Test
    void returnNew() {
        Script script = createScript("return new northwind::services::CategoryInfo()");
        System.out.println(script);
    }

    @Test
    void useInput() {
        Script script = createScript("var northwind::services::OrderInfo holder = input");
        System.out.println(script);
    }

    @Test
    void testMultiCreate() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(" +
                "categoryName = 'Laptop'," +
                "products = new northwind::services::ProductInfo[] { new northwind::services::ProductInfo(productName = 'product1'), new northwind::services::ProductInfo(productName = 'product2') })\n");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void createContainment() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::entities::Employee e = new northwind::entities::Employee(" +
                "address = new northwind::entities::Address(address = 'addressValue'))");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void setContainment() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::entities::Employee e = new northwind::entities::Employee()\n" +
                "e.address = new northwind::entities::Address(address = 'addressValue')\n" +
                "e.category = new northwind::entities::Category(categoryName = 'categoryName')\n" +
                "var northwind::entities::Address address = new northwind::entities::Address(address = 'address2Value')\n" +
                "e.address = address\n" +
                "e.address = e.address\n" +
                "unset e.address\n" +
                "unset e.category");
        Script script = createScript(scriptBody.toString());
        ScriptStatement scriptStatement = script.getBlocks().get(0).getStatements().get(2);
        assertTrue(((AssignStatement)scriptStatement).isEmbedded());
        assertFalse(((AssignStatement)script.getBlocks().get(0).getStatements().get(3)).isEmbedded());
        assertTrue(((ScriptUnsetStatement)script.getBlocks().get(0).getStatements().get(8)).isEmbedded());
        assertFalse(((ScriptUnsetStatement)script.getBlocks().get(0).getStatements().get(9)).isEmbedded());
    }

    @Test
    void addContainment() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::entities::Order o = new northwind::entities::Order()" +
                "o.items += new northwind::entities::OrderDetail()\n" +
                "var northwind::entities::OrderDetail od = new northwind::entities::OrderDetail()\n" +
                "o.items += od\n" +
                "o.items -= od");
        Script script = createScript(scriptBody.toString());
        assertTrue(((AddStatement)script.getBlocks().get(0).getStatements().get(2)).isEmbedded());
        assertTrue(((AddStatement)script.getBlocks().get(0).getStatements().get(5)).isEmbedded());
        assertTrue(((RemoveStatement)script.getBlocks().get(0).getStatements().get(6)).isEmbedded());
    }


    @Test
    void testCollectionAdd() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
        scriptBody.append("var northwind::services::ProductInfo product1 = new northwind::services::ProductInfo(productName = 'productName1')\n");
        scriptBody.append("category.products += product1\n");
        scriptBody.append("category.products += new northwind::services::ProductInfo(productName = 'productName2')\n");
        Script script = createScript(scriptBody.toString());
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
    }

    @Test
    void testCollectionAddWrongType() {
        String scriptBody ="" +
                "var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n" +
                "var northwind::services::ProductInfo product1 = new northwind::services::ProductInfo(productName = 'productName1')\n" +
                "category += product1";
        assertThrows(JclScriptBuildException.class, () -> createScript(scriptBody));
    }

    @Test
    void testDelete() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::services::CategoryInfo cat1 = new northwind::services::CategoryInfo(categoryName = 'Cat1')\n");
        scriptBody.append("var northwind::services::CategoryInfo cat2 = new northwind::services::CategoryInfo(categoryName = 'Cat2')\n");
        scriptBody.append("delete cat1");
        createScript(scriptBody.toString());
    }

    @Test
    void initScenario() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
        scriptBody.append("var northwind::types::Integer price = 10000");
        scriptBody.append("var northwind::types::String laptopNamePrefix = 'Laptop '");
        scriptBody.append("var northwind::services::ProductInfo product = new northwind::services::ProductInfo(" +
                "productName = laptopNamePrefix + 'Dell Vostro'," +
                "unitPrice = price"+
                ")\n");
        scriptBody.append("var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo(" +
                "productName = laptopNamePrefix + 'Lenovo Yoga'," +
                "unitPrice = price * 2," +
                "category = category" +
                ")\n");
        scriptBody.append("product.category = category\n");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void testSetUnsetReference() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var northwind::services::CategoryInfo category = new northwind::services::CategoryInfo(categoryName = 'Laptop')\n");
        scriptBody.append("var northwind::services::ProductInfo product = new northwind::services::ProductInfo(" +
                "productName = 'product1'," +
                "unitPrice = 100"+
                ")\n");
        scriptBody.append("product.category = category\n");
        scriptBody.append("var northwind::services::ProductInfo product2 = new northwind::services::ProductInfo(" +
                "productName = 'product2'," +
                "unitPrice = 100 * 2," +
                "category = category" +
                ")\n");
        scriptBody.append("unset product2.category");
        Script script = createScript(scriptBody.toString());
    }

}
