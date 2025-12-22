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
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Collections;

import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newBooleanConstantBuilder;
import static hu.blackbelt.judo.meta.script.util.builder.ScriptBuilders.*;

/**
 * Parameterized validation tests for Script model binding constraints.
 *
 * <p>These tests run with both EVL and Java validators to ensure parity
 * between the two validation implementations.</p>
 *
 * <p>Test cases are based on the original AsmBindingValidationTest.</p>
 */
@Slf4j
public class ScriptBindingValidationTest extends AbstractScriptValidationTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    void testReturnValidType(ValidatorType validatorType) throws Exception {
        Script script = createScript("Tester", "testReturnTypes",
                "if (true) { "
                        + "return new northwind::services::Tester()"
                        + "} else if (true) {"
                        + "if (true) { "
                        + "return new northwind::services::Tester() }"
                        + "}");

        scriptModelResourceSupport.addContent(script);

        runValidation(validatorType, Collections.emptyList(), Collections.emptyList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    void testReturnValidTypeInvalidCardinality(ValidatorType validatorType) throws Exception {
        Script script = newScriptBuilder().withBlocks(newScriptBlockBuilder().withStatements(
                newScriptReturnStatementBuilder().withValue(newScriptExpressionReferenceBuilder().withExpression(
                        newNewStatementBuilder().withNamespace("northwind::services").withName("Tester").build()).build()).build()
        )).withOutput(newScriptInputBuilder().withUpperBound(-1))
                .build();
        createScript("Tester", "testReturnTypesCollection", script);
        scriptModelResourceSupport.addContent(script);

        runValidation(validatorType,
                ImmutableList.of("ScriptReturnStatementCardinalityIsValidCollection|One or more return statement don't match the output cardinality of operation 'testReturnTypesCollection'"),
                Collections.emptyList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    void testReturnValidTypeMoreReturnStatementsIf(ValidatorType validatorType) throws Exception {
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

        runValidation(validatorType,
                ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    @Disabled("JNG-1302 Test script must be simplified and rewritten without JCL")
    void testReturnValidTypeMoreReturnStatementsMixed(ValidatorType validatorType) throws Exception {
        Script script = createScript("Tester", "testReturnTypes",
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

        runValidation(validatorType,
                ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    void testReturnCardinalityMoreReturnStatementsMixed(ValidatorType validatorType) throws Exception {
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

        runValidation(validatorType,
                ImmutableList.of("ScriptReturnTypeIsValid|One or more return statement don't match the output type of operation 'testReturnTypes'",
                        "ScriptReturnStatementCardinalityIsValid|One or more return statement don't match the output cardinality of operation 'testReturnTypes'"),
                Collections.emptyList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ValidatorType.class)
    void testReturnCardinalityMoreReturnStatementsValidType(ValidatorType validatorType) throws Exception {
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

        runValidation(validatorType,
                ImmutableList.of("ScriptReturnStatementCardinalityIsValid|One or more return statement don't match the output cardinality of operation 'testReturnTypes'"),
                Collections.emptyList());
    }
}
