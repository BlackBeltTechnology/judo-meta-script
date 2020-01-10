package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.expression.binding.AttributeBinding;
import hu.blackbelt.judo.meta.expression.binding.AttributeBindingRole;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.adapters.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.binding.OperationBinding;
import hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders;
import hu.blackbelt.judo.meta.script.support.ScriptModelResourceSupport;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

import static hu.blackbelt.judo.meta.asm.runtime.AsmUtils.getClassifierFQName;
import static hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders.newOperationBindingBuilder;

public class AsmJclExtractor implements JclExtractor {

    private static final Logger log = LoggerFactory.getLogger(AsmJclExtractor.class.getName());

    private final AsmUtils asmUtils;
    private final ResourceSet scriptResourceSet;
    private final AsmModelAdapter modelAdapter;
    private final JqlExpressionBuilder<EClassifier, EDataType, EAttribute, EEnum, EClass, EClass, EReference, EClassifier, Measure, Unit> expressionBuilder;
    private final JclScriptBuilder scriptBuilder;


    public AsmJclExtractor(final ResourceSet asmResourceSet, final ResourceSet measureResourceSet, final ResourceSet scriptResourceSet) {
        this.scriptResourceSet = scriptResourceSet;
        asmUtils = new AsmUtils(asmResourceSet != null ? asmResourceSet : AsmModelResourceSupport.createAsmResourceSet());

        modelAdapter = new AsmModelAdapter(asmResourceSet, measureResourceSet);

        ExpressionModelResourceSupport expressionModelResourceSupport = ExpressionModelResourceSupport.expressionModelResourceSupportBuilder()
                .uri(URI.createURI("urn:asmjclextractor.judo-meta-expression"))
                .build();


        expressionBuilder = new JqlExpressionBuilder(modelAdapter, expressionModelResourceSupport.getResource());
        scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(modelAdapter));
    }

    public AsmJclExtractor(final ResourceSet asmResourceSet, final ResourceSet measureResourceSet, final URI uri) {
        this(asmResourceSet, measureResourceSet, ExpressionModelResourceSupport.expressionModelResourceSupportBuilder()
                .uri(uri)
                .build().getResourceSet());
    }

    @Override
    public ResourceSet extractScripts() {
//        ScriptMod
        ScriptModelResourceSupport scriptModelResourceSupport =
                ScriptModelResourceSupport.scriptModelResourceSupportBuilder().resourceSet(scriptResourceSet).build();

        //scriptModelResourceSupport.getStreamOfScriptBindingOperationBinding()
        //        .filter()


        asmUtils.all(EOperation.class)
                .filter(operation -> operation.getEContainingClass().isAbstract() && operation.getEContainingClass().isInterface())
                .forEach(operation -> {

                    final Optional<String> scriptBody = asmUtils.getExtensionAnnotationCustomValue(operation,
                            "script", "body", false);

                    if (scriptBody.isPresent()) {

                        final Optional<TypeName> typeName = modelAdapter.getTypeName(operation.getEContainingClass());

                        if (!typeName.isPresent()) {
                            throw new IllegalStateException("Illegal type name");
                        }

                        Script script =
                                scriptBuilder.createScript(scriptBody.get(),
                                        typeName.get(),
                                        operation.getName());

                        scriptResourceSet.getResources().get(0).getContents().add(script);

                        OperationBinding operationBinding =
                                newOperationBindingBuilder()
                                        .withScript(script)
                                        .withTypeName(typeName.get())
                                        .withOperationName(operation.getName()).build();

                        scriptResourceSet.getResources().get(0).getContents().add(operationBinding);

                    }
                });
        return scriptResourceSet;
    }
}
