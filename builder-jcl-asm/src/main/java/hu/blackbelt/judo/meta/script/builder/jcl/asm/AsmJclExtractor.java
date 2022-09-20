package hu.blackbelt.judo.meta.script.builder.jcl.asm;

/*-
 * #%L
 * JUDO :: Script :: Model :: JCL builder :: ASM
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

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
import hu.blackbelt.judo.meta.measure.Measure;
import hu.blackbelt.judo.meta.measure.Unit;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptExpressionModelAdapter;
import hu.blackbelt.judo.meta.script.adapters.asm.AsmScriptModelAdapter;
import hu.blackbelt.judo.meta.script.binding.util.builder.OperationBindingBuilder;
import hu.blackbelt.judo.meta.script.builder.jcl.JclExtractor;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildException;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildingError;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.*;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Collector;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders.newOperationBindingBuilder;

public class AsmJclExtractor implements JclExtractor {

    private static final Logger log = LoggerFactory.getLogger(AsmJclExtractor.class.getName());

    private final AsmUtils asmUtils;
    private final ResourceSet scriptResourceSet;
    private final AsmScriptExpressionModelAdapter modelAdapter;
    private final JqlExpressionBuilder<EClassifier, EDataType, EEnum, EClass,  EAttribute, EReference, EClass, EAttribute, EReference, EClassifier, Measure, Unit> expressionBuilder;
    private final JclScriptBuilder scriptBuilder;


    public AsmJclExtractor(final ResourceSet asmResourceSet, final ResourceSet measureResourceSet, final ResourceSet scriptResourceSet) {
        this.scriptResourceSet = scriptResourceSet;
        asmUtils = new AsmUtils(asmResourceSet != null ? asmResourceSet : AsmModelResourceSupport.createAsmResourceSet());

        modelAdapter = new AsmScriptExpressionModelAdapter(asmResourceSet, measureResourceSet);

        ExpressionModelResourceSupport expressionModelResourceSupport = ExpressionModelResourceSupport.expressionModelResourceSupportBuilder()
                .uri(URI.createURI("urn:asmjclextractor.judo-meta-expression"))
                .build();


        expressionBuilder = new JqlExpressionBuilder(modelAdapter, expressionModelResourceSupport.getResource());
        expressionBuilder.setResolveDerived(false);
        scriptBuilder = new JclScriptBuilder(expressionBuilder, new AsmScriptModelAdapter(modelAdapter));
    }

    public AsmJclExtractor(final ResourceSet asmResourceSet, final ResourceSet measureResourceSet, final URI uri) {
        this(asmResourceSet, measureResourceSet, ExpressionModelResourceSupport.expressionModelResourceSupportBuilder()
                .uri(uri)
                .build().getResourceSet());
    }

    @Override
    public ResourceSet extractScripts() {
        asmUtils.all(EOperation.class).forEach(operation -> {
            AsmUtils.getExtensionAnnotationCustomValue(operation, "script", "body", false).ifPresent(scriptBody -> {
                TypeName typeName = modelAdapter.buildTypeName(operation.getEContainingClass()).orElseThrow(() -> new IllegalStateException("Illegal type name"));
                try {
                    Script script = scriptBuilder.createScript(scriptBody, typeName, operation.getName());
                    scriptResourceSet.getResources().get(0).getContents().add(script);
                    OperationBindingBuilder builder =
                            newOperationBindingBuilder()
                                    .withScript(script)
                                    .withTypeName(EcoreUtil.copy(typeName))
                                    .withOperationName(operation.getName());
                    scriptResourceSet.getResources().get(0).getContents().add(builder.build());
                } catch (JclScriptBuildException scriptBuildException) {
                    log.error("Script building errors when building {}.{} : {}",
                        new Object[]{
                                typeName.toString(),
                                operation.getName(),
                                scriptBuildException.getErrors().stream().map(JclScriptBuildingError::getDescription).collect(Collectors.toList()).toString()
                        });
                    throw scriptBuildException;
                }
            });
        });
        return scriptResourceSet;
    }
}
