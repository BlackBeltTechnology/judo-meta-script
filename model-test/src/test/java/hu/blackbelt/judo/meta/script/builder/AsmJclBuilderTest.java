package hu.blackbelt.judo.meta.script.builder;

import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
import hu.blackbelt.judo.meta.expression.variable.IntegerVariable;
import hu.blackbelt.judo.meta.jcl.jcldsl.JclAction;
import hu.blackbelt.judo.meta.jcl.runtime.JclParser;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import hu.blackbelt.judo.meta.script.CallStatement;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.ScriptDeclaration;
import hu.blackbelt.judo.meta.script.adapters.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildException;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.operation.OperationCall;
import hu.blackbelt.judo.meta.script.operation.UnboundCollectionOperationCall;
import hu.blackbelt.judo.meta.script.operation.UnboundObjectOperationCall;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.eclipse.emf.ecore.util.builder.EcoreBuilders.newEPackageBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

public class AsmJclBuilderTest {

    private Resource asmResource;
    private Resource measureResource;
    private ExpressionModelResourceSupport expressionModelResourceSupport;
    private AsmModelAdapter modelAdapter;
    private JqlExpressionBuilder<EClassifier, EDataType, EAttribute, EEnum, EClass, EReference, EClassifier, Measure, Unit> expressionBuilder;
    private JclScriptBuilder scriptBuilder;
    private JclParser jclParser;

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
            jclParser = new JclParser();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Script createScript(String scriptBody) {
        JclAction jclAction = jclParser.parseString(scriptBody);
        Script script = scriptBuilder.createScript(jclAction);
        return script;
    }

    @Test
    void declaration() {
        initResources(null);
        Assertions.assertThrows(JclScriptBuildException.class, () -> createScript("var b"));

        ScriptDeclaration declaration = (ScriptDeclaration) createScript("var Integer a").getStatements().get(0);
        assertThat(declaration.getVariable().getName(), is("a"));
        assertThat(declaration.getVariable(), instanceOf(IntegerVariable.class));
    }

    @Test
    void assignment() {
        initResources(null);
        String scriptBody = "var Integer a := 1";
        Script script = createScript(scriptBody);
    }

    @Test
    void unboundOperation() {
        initResources(null);
        CallStatement unboundCollectionCallStatement = (CallStatement) createScript("demo::service::getAllOrders()").getStatements().get(0);
        OperationCall unboundCollectionCall = (UnboundCollectionOperationCall) unboundCollectionCallStatement.getCall();

        CallStatement unboundObjectCallStatement = (CallStatement) createScript("demo::service::createOrder()").getStatements().get(0);
        OperationCall unboundObjectCall = (UnboundObjectOperationCall) unboundObjectCallStatement.getCall();

    }

}
