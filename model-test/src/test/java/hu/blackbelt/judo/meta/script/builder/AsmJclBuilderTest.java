package hu.blackbelt.judo.meta.script.builder;

import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import hu.blackbelt.judo.meta.script.*;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildException;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.operation.UnboundCollectionOperationCall;
import hu.blackbelt.judo.meta.script.operation.UnboundObjectOperationCall;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.File;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AsmJclBuilderTest {

    private Resource asmResource;
    private Resource measureResource;
    private ExpressionModelResourceSupport expressionModelResourceSupport;
    private AsmModelAdapter modelAdapter;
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
            modelAdapter = new AsmModelAdapter(asmModelResourceSupport.getResourceSet(), measureModelResourceSupport.getResourceSet());
            expressionBuilder = new JqlExpressionBuilder<>(modelAdapter, expressionModelResourceSupport.getResource());
            scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(modelAdapter));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Script createScript(String scriptBody) {
        try {
            Script script = scriptBuilder.createScript(scriptBody, newTypeNameBuilder().withNamespace("demo::entities").withName("Order").build(), "send");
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

        ScriptDeclaration declaration = (ScriptDeclaration) createScript("var demo::types::Integer a").getBlocks().get(0).getStatements().get(0);
        assertThat(declaration.getVariable().getName(), is("a"));
        assertThat(declaration.getVariable(), instanceOf(IntegerVariable.class));

        ScriptDeclaration toDeclaration = (ScriptDeclaration) createScript("var demo::services::OrderInfo oi").getBlocks().get(0).getStatements().get(0);
    }

    @Test
    void redeclare() {
        assertThrows(Exception.class, () -> createScript("" +
                "var demo::types::Integer a\n" +
                "var demo::types::Integer a"));
        assertThrows(Exception.class, () -> createScript("" +
                "var demo::types::Integer a\n" +
                "{ var demo::types::Integer b \n" +
                " { var demo::types::Integer b }\n" +
                "}"));
    }

    @Test
    void assignment() {
        String scriptBody = "var demo::types::Integer a := 1";
        Script script = createScript(scriptBody);
    }

    @Test
    void assignmentMulti() {
        String scriptBody = "var demo::services::OrderInfo[] allOrders := new demo::services::OrderInfo[] { new demo::services::OrderInfo(), new demo::services::OrderInfo() }";
        Script script = createScript(scriptBody);
    }

    @Test
    @Disabled
    void assignmentMultiSelect() {
        String scriptBody = "var demo::services::ProductInfo[] allProducts := demo::services::ProductInfo";
        Script script = createScript(scriptBody);
    }

    @Test
    void forLoop() {
        String scriptBody = "var demo::services::CategoryInfo[] cats\n" +
                "for (product in cats.products) { }";
        createScript(scriptBody);
        String forRedeclares = "var demo::services::CategoryInfo[] cats\n" +
                "var demo::services::ProductInfo product\n" +
                "for (product in cats.products) { }";
        assertThrows(Exception.class, () -> createScript(forRedeclares));
        String forUses = "" +
                "var demo::services::CategoryInfo[] cats\n" +
                "for (product in cats.products) {\n" +
                "product.productName := 'Test'\n" +
                "}";
        createScript(forUses);
    }

    @Test
    void ifStatement() {
        createScript("if (true) { var demo::types::Integer i := 0 } else { var demo::types::Integer i := 1}");
        createScript("var demo::services::CategoryInfo c; if (c.categoryName!length() > 1) { var demo::types::Integer i := c.categoryName!length() }");
    }

    @Test
    void whileStatement() {
        createScript("var demo::types::Integer i := 100; while (i > 0) { i := i-1; var demo::types::Integer j := i+1 } var demo::types::Integer j := i");
    }


    @Test
    void blockScoping() {
        String stringBody = "" +
                "var demo::services::CategoryInfo var1\n" +
                "{ 'My second block' | \n" +
                "var demo::services::CategoryInfo var2\n" +
                "}\n" +
                "var demo::services::ProductInfo var2\n";
        createScript(stringBody);

    }

    @Test
    @Disabled
    void unboundOperation() {
        CallStatement unboundCollectionCallStatement = (CallStatement) createScript("demo::services::getAllOrders()").getBlocks().get(0).getStatements().get(0);
        OperationCall unboundCollectionCall = (UnboundCollectionOperationCall) unboundCollectionCallStatement.getCall();
        System.out.println(unboundCollectionCall);

        CallStatement unboundObjectCallStatement = (CallStatement) createScript("demo::services::createOrder()").getBlocks().get(0).getStatements().get(0);
        OperationCall unboundObjectCall = (UnboundObjectOperationCall) unboundObjectCallStatement.getCall();
        System.out.println(unboundObjectCall);
    }

    @Test
    void createStatement() {
        Script script = createScript("new demo::services::OrderInfo()\n" +
                "new demo::services::CategoryInfo(categoryName := 'category')");
    }

    @Test
    void createStatementDeclaration() {
        Script script = createScript("var demo::services::OrderInfo oi := new demo::services::OrderInfo()");
        ScriptDeclaration declaration = (ScriptDeclaration) script.getBlocks().get(0).getStatements().get(0);
        AssignStatement assignStatement = (AssignStatement) script.getBlocks().get(0).getStatements().get(1);
        NewStatement newStatement = (NewStatement) assignStatement.getValue();
        assertThat(newStatement.getName(), is("OrderInfo"));
        assertThat(((TypedObjectVariable) declaration.getVariable()).getTypeName().getName(), is("OrderInfo"));
    }

    @Test
    void createStatementAssignment() {
        Script script = createScript("var demo::services::OrderInfo oi\n" +
                "oi := new demo::services::OrderInfo()");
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
    void useInput() {
        Script script = createScript("var demo::services::OrderInfo holder := input");
        System.out.println(script);
    }

    @Test
    void testMultiCreate() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::CategoryInfo category := new demo::services::CategoryInfo(" +
                "categoryName := 'Laptop'," +
                "products := new demo::services::ProductInfo[] { new demo::services::ProductInfo(productName := 'product1'), new demo::services::ProductInfo(productName := 'product2') })\n");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void createContainment() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::ProductInfo pi := new demo::services::ProductInfo(" +
                "category := new demo::services::CategoryInfo(categoryName := 'categoryNameValue'))");
        Script script = createScript(scriptBody.toString());
    }


    @Test
    void testCollectionAdd() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::CategoryInfo category := new demo::services::CategoryInfo(categoryName := 'Laptop')\n");
        scriptBody.append("var demo::services::ProductInfo product1 := new demo::services::ProductInfo(productName := 'productName1')\n");
        scriptBody.append("category.products += product1\n");
        scriptBody.append("category.products += new demo::services::ProductInfo(productName := 'productName2')\n");
        Script script = createScript(scriptBody.toString());
        assertThat(script.getBlocks().get(0).getStatements().size(), is(6));
    }

    @Test
    void testDelete() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::CategoryInfo cat1 := new demo::services::CategoryInfo(categoryName := 'Cat1')\n");
        scriptBody.append("var demo::services::CategoryInfo cat2 := new demo::services::CategoryInfo(categoryName := 'Cat2')\n");
        scriptBody.append("delete cat1");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void initScenario() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::CategoryInfo category := new demo::services::CategoryInfo(categoryName := 'Laptop')\n");
        scriptBody.append("var demo::types::Integer price := 10000");
        scriptBody.append("var demo::types::String laptopNamePrefix := 'Laptop '");
        scriptBody.append("var demo::services::ProductInfo product := new demo::services::ProductInfo(" +
                "productName := laptopNamePrefix + 'Dell Vostro'," +
                "unitPrice := price"+
                ")\n");
        scriptBody.append("var demo::services::ProductInfo product2 := new demo::services::ProductInfo(" +
                "productName := laptopNamePrefix + 'Lenovo Yoga'," +
                "unitPrice := price * 2," +
                "category := category" +
                ")\n");
        scriptBody.append("product.category := category\n");
        scriptBody.append("var demo::services::OrderItem orderItem := new demo::services::OrderItem(" +
                "unitPrice := 1000," +
                "quantity := 2," +
                "discount := 0.8" +
                ")\n");
        scriptBody.append("orderItem.product := product\n");
        Script script = createScript(scriptBody.toString());
    }

    @Test
    void testSetUnsetReference() {
        StringBuilder scriptBody = new StringBuilder();
        scriptBody.append("var demo::services::CategoryInfo category := new demo::services::CategoryInfo(categoryName := 'Laptop')\n");
        scriptBody.append("var demo::services::ProductInfo product := new demo::services::ProductInfo(" +
                "productName := 'product1'," +
                "unitPrice := 100"+
                ")\n");
        scriptBody.append("product.category := category\n");
        scriptBody.append("var demo::services::ProductInfo product2 := new demo::services::ProductInfo(" +
                "productName := 'product2'," +
                "unitPrice := 100 * 2," +
                "category := category" +
                ")\n");
        scriptBody.append("unset product2.category");
        Script script = createScript(scriptBody.toString());
    }

}
