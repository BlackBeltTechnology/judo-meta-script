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
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.binding.OperationBinding;
import hu.blackbelt.judo.meta.script.validation.ScriptValidator;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static hu.blackbelt.epsilon.runtime.execution.ExecutionContext.executionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.contexts.EvlExecutionContext.evlExecutionContextBuilder;
import static hu.blackbelt.epsilon.runtime.execution.model.emf.WrappedEmfModelContext.wrappedEmfModelContextBuilder;
import static hu.blackbelt.judo.meta.asm.runtime.AsmUtils.getClassifierFQName;
import static hu.blackbelt.judo.meta.script.binding.util.builder.BindingBuilders.newOperationBindingBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

/**
 * Performance benchmark test comparing EVL vs Java validation.
 *
 * <p>This test generates a large Script model with many OperationBindings
 * and measures the validation time for both EVL and Java validators.</p>
 *
 * <p>Model characteristics are inspired by real-world usage patterns
 * from production models (e.g., rackinspect).</p>
 */
@Slf4j
public class ScriptValidationPerformanceTest extends AbstractScriptValidationTest {

    private static final int OPERATION_BINDING_COUNT = 500;
    private static final int SCRIPTS_WITH_COMPLEX_RETURNS = 100;
    private static final int WARMUP_ITERATIONS = 1;
    private static final int BENCHMARK_ITERATIONS = 3;

    @Test
    void benchmarkEvlVsJavaValidation() throws Exception {
        log.info("=".repeat(80));
        log.info("Script Validation Performance Benchmark");
        log.info("=".repeat(80));
        log.info("Configuration:");
        log.info("  - Operation binding count: {}", OPERATION_BINDING_COUNT);
        log.info("  - Complex return scripts: {}", SCRIPTS_WITH_COMPLEX_RETURNS);
        log.info("  - Warmup iterations: {}", WARMUP_ITERATIONS);
        log.info("  - Benchmark iterations: {}", BENCHMARK_ITERATIONS);
        log.info("-".repeat(80));

        // Generate the large model
        log.info("Generating large model...");
        long modelGenStart = System.currentTimeMillis();
        generateLargeModel();
        long modelGenTime = System.currentTimeMillis() - modelGenStart;
        log.info("Model generation completed in {} ms", modelGenTime);

        int elementCount = countModelElements();
        log.info("Total model elements: {}", elementCount);
        log.info("-".repeat(80));

        // Warmup phase
        log.info("Warmup phase ({} iterations)...", WARMUP_ITERATIONS);
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            try {
                runEvlValidationBenchmark();
            } catch (Exception e) {
                log.warn("EVL warmup error (expected): {}", e.getMessage());
            }
            try {
                runJavaValidationBenchmark(false);
            } catch (Exception e) {
                log.warn("Java warmup error (expected): {}", e.getMessage());
            }
            try {
                runJavaValidationBenchmark(true);
            } catch (Exception e) {
                log.warn("Java parallel warmup error (expected): {}", e.getMessage());
            }
        }
        log.info("Warmup completed.");
        log.info("-".repeat(80));

        // Benchmark EVL validation
        log.info("Benchmarking EVL validation ({} iterations)...", BENCHMARK_ITERATIONS);
        List<Long> evlTimes = new ArrayList<>();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            long start = System.currentTimeMillis();
            try {
                runEvlValidationBenchmark();
            } catch (Exception e) {
                // Validation errors are expected
            }
            long elapsed = System.currentTimeMillis() - start;
            evlTimes.add(elapsed);
            log.info("  EVL iteration {}: {} ms", i + 1, elapsed);
        }

        // Benchmark Java validation (sequential)
        log.info("Benchmarking Java validation - Sequential ({} iterations)...", BENCHMARK_ITERATIONS);
        List<Long> javaSeqTimes = new ArrayList<>();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            long start = System.currentTimeMillis();
            try {
                runJavaValidationBenchmark(false);
            } catch (Exception e) {
                // Validation errors are expected
            }
            long elapsed = System.currentTimeMillis() - start;
            javaSeqTimes.add(elapsed);
            log.info("  Java Sequential iteration {}: {} ms", i + 1, elapsed);
        }

        // Benchmark Java validation (parallel)
        log.info("Benchmarking Java validation - Parallel ({} iterations)...", BENCHMARK_ITERATIONS);
        List<Long> javaParTimes = new ArrayList<>();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            long start = System.currentTimeMillis();
            try {
                runJavaValidationBenchmark(true);
            } catch (Exception e) {
                // Validation errors are expected
            }
            long elapsed = System.currentTimeMillis() - start;
            javaParTimes.add(elapsed);
            log.info("  Java Parallel iteration {}: {} ms", i + 1, elapsed);
        }

        // Calculate statistics
        log.info("=".repeat(80));
        log.info("RESULTS");
        log.info("=".repeat(80));

        double evlAvg = calculateAverage(evlTimes);
        double evlMin = Collections.min(evlTimes);
        double evlMax = Collections.max(evlTimes);

        double javaSeqAvg = calculateAverage(javaSeqTimes);
        double javaSeqMin = Collections.min(javaSeqTimes);
        double javaSeqMax = Collections.max(javaSeqTimes);

        double javaParAvg = calculateAverage(javaParTimes);
        double javaParMin = Collections.min(javaParTimes);
        double javaParMax = Collections.max(javaParTimes);

        log.info("");
        log.info("EVL Validation:");
        log.info("  Average: {} ms", String.format("%.2f", evlAvg));
        log.info("  Min: {} ms, Max: {} ms", (long) evlMin, (long) evlMax);

        log.info("");
        log.info("Java Validation (Sequential):");
        log.info("  Average: {} ms", String.format("%.2f", javaSeqAvg));
        log.info("  Min: {} ms, Max: {} ms", (long) javaSeqMin, (long) javaSeqMax);
        if (evlAvg > 0) {
            log.info("  Speedup vs EVL: {}x", String.format("%.2f", evlAvg / javaSeqAvg));
        }

        log.info("");
        log.info("Java Validation (Parallel):");
        log.info("  Average: {} ms", String.format("%.2f", javaParAvg));
        log.info("  Min: {} ms, Max: {} ms", (long) javaParMin, (long) javaParMax);
        if (evlAvg > 0) {
            log.info("  Speedup vs EVL: {}x", String.format("%.2f", evlAvg / javaParAvg));
        }
        if (javaSeqAvg > 0) {
            log.info("  Speedup vs Java Sequential: {}x", String.format("%.2f", javaSeqAvg / javaParAvg));
        }

        log.info("");
        log.info("=".repeat(80));
        log.info("Model Statistics:");
        log.info("  Total elements validated: {}", elementCount);
        if (evlAvg > 0) {
            log.info("  Elements per millisecond (EVL): {}", String.format("%.2f", elementCount / evlAvg));
        }
        if (javaSeqAvg > 0) {
            log.info("  Elements per millisecond (Java Seq): {}", String.format("%.2f", elementCount / javaSeqAvg));
        }
        if (javaParAvg > 0) {
            log.info("  Elements per millisecond (Java Par): {}", String.format("%.2f", elementCount / javaParAvg));
        }
        log.info("=".repeat(80));
    }

    private void generateLargeModel() {
        // Find the test operation
        EClass tester = findBase("Tester");
        String operationFqName = getClassifierFQName(tester) + OPERATION_SEPARATOR + "testReturnTypes";
        EOperation operation = asmUtils.resolveOperation(operationFqName).get();
        TypeName typeName = exprAdapter.buildTypeName(operation.getEContainingClass())
                .orElseThrow(() -> new IllegalStateException("Illegal type name"));

        // Generate many operation bindings with various script configurations
        for (int i = 0; i < OPERATION_BINDING_COUNT; i++) {
            Script script;

            if (i < SCRIPTS_WITH_COMPLEX_RETURNS) {
                // Complex scripts with nested if/else and multiple return statements
                script = newScriptBuilder()
                        .withBlocks(newScriptBlockBuilder()
                                .withStatements(
                                        newScriptIfStatementBuilder()
                                                .withCondition(newScriptExpressionReferenceBuilder()
                                                        .withExpression(hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders
                                                                .newBooleanConstantBuilder().withValue(true).build()))
                                                .withIfBranch(
                                                        newScriptReturnStatementBuilder()
                                                                .withValue(newScriptExpressionReferenceBuilder()
                                                                        .withExpression(newNewStatementBuilder()
                                                                                .withNamespace("northwind::services")
                                                                                .withName("Tester")
                                                                                .build())
                                                                        .build())
                                                                .build())
                                                .withElseBranch(
                                                        newScriptReturnStatementBuilder()
                                                                .withValue(newScriptExpressionReferenceBuilder()
                                                                        .withExpression(newNewStatementBuilder()
                                                                                .withNamespace("northwind::services")
                                                                                .withName("Tester")
                                                                                .build())
                                                                        .build())
                                                                .build())
                                                .build())
                                .build())
                        .withOutput(newScriptInputBuilder().withUpperBound(1))
                        .build();
            } else {
                // Simple scripts with single return
                script = newScriptBuilder()
                        .withBlocks(newScriptBlockBuilder()
                                .withStatements(
                                        newScriptReturnStatementBuilder()
                                                .withValue(newScriptExpressionReferenceBuilder()
                                                        .withExpression(newNewStatementBuilder()
                                                                .withNamespace("northwind::services")
                                                                .withName("Tester")
                                                                .build())
                                                        .build())
                                                .build())
                                .build())
                        .withOutput(newScriptInputBuilder().withUpperBound(1))
                        .build();
            }

            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(script);

            OperationBinding binding = newOperationBindingBuilder()
                    .withScript(script)
                    .withTypeName(EcoreUtil.copy(typeName))
                    .withOperationName(operation.getName())
                    .build();
            scriptModelResourceSupport.getResourceSet().getResources().get(0).getContents().add(binding);
        }
    }

    private int countModelElements() {
        final int[] count = {0};
        scriptModelResourceSupport.getResource().getAllContents().forEachRemaining(e -> count[0]++);
        return count[0];
    }

    private void runEvlValidationBenchmark() throws Exception {
        try (BufferedSlf4jLogger bufferedLog = new BufferedSlf4jLogger(log)) {
            ExecutionContext executionContext = executionContextBuilder()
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

            try {
                executionContext.load();
                executionContext.executeProgram(evlExecutionContextBuilder()
                        .source(new File("../model/src/main/epsilon/validations/script.evl").toURI())
                        .expectedErrors(Collections.emptyList())
                        .expectedWarnings(Collections.emptyList())
                        .parallel(false)
                        .build());
            } catch (Exception e) {
                // Validation errors are expected - we're just measuring time
            } finally {
                executionContext.commit();
                try {
                    executionContext.close();
                } catch (Exception e) {
                    // Ignore
                }
            }
        }
    }

    private void runJavaValidationBenchmark(boolean parallel) throws Exception {
        try {
            ScriptValidator.validateScript(
                    log,
                    scriptModelResourceSupport,
                    scriptAdapter,
                    exprAdapter,
                    scriptUtils,
                    null, // No expected errors - just measure time
                    null,
                    parallel
            );
        } catch (ScriptValidator.ScriptValidationException e) {
            // Validation errors are expected - we're just measuring time
        }
    }

    private double calculateAverage(List<Long> times) {
        return times.stream().mapToLong(Long::longValue).average().orElse(0.0);
    }
}
