package hu.blackbelt.judo.meta.script.runtime;

/*-
 * #%L
 * JUDO :: Script :: Model :: Eclipse plugin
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

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.script.*;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ScriptUtils {

    private static final Logger log = LoggerFactory.getLogger(ScriptUtils.class);

    private boolean failOnError;

    private ResourceSet resourceSet;

    public ScriptUtils() {
    }


    public ScriptUtils(final ResourceSet resourceSet) {
        this(resourceSet, false);
    }

    public ScriptUtils(final ResourceSet resourceSet, final boolean failOnError) {
        this.resourceSet = resourceSet;
        this.failOnError = failOnError;
    }

    public void setFailOnError(final boolean failOnError) {
        this.failOnError = failOnError;
    }

    public static List<ScriptReturnStatement> collectReturnStatementInStatement(ScriptStatement statement) {

        List<ScriptReturnStatement> returnStatements = new ArrayList<>();
        if ( statement instanceof ScriptIfStatement) {
            if ( ((ScriptIfStatement) statement).getIfBranch() != null && ((ScriptIfStatement) statement).getIfBranch() instanceof ScriptReturnStatement ) {
                returnStatements.add((ScriptReturnStatement)((ScriptIfStatement) statement).getIfBranch());
            }
            else if (((ScriptIfStatement) statement).getIfBranch() != null && ((ScriptIfStatement) statement).getIfBranch() instanceof ScriptBlock) {
                returnStatements.addAll(collectReturnStatementInBlock((ScriptBlock) ((ScriptIfStatement) statement).getIfBranch()));
            }
            else if (((ScriptIfStatement) statement).getIfBranch() != null && ((ScriptIfStatement) statement).getIfBranch() instanceof ScriptIfStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptIfStatement) ((ScriptIfStatement) statement).getIfBranch()));
            }
            else if (((ScriptIfStatement) statement).getIfBranch() != null && ((ScriptIfStatement) statement).getIfBranch() instanceof ScriptWhileStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptWhileStatement) ((ScriptIfStatement) statement).getIfBranch()));
            }
            else if (((ScriptIfStatement) statement).getIfBranch() != null && ((ScriptIfStatement) statement).getIfBranch() instanceof ScriptForStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptForStatement) ((ScriptIfStatement) statement).getIfBranch()));
            }

            if ( ((ScriptIfStatement) statement).getElseBranch() != null && ((ScriptIfStatement) statement).getElseBranch() instanceof ScriptReturnStatement ) {
                returnStatements.add((ScriptReturnStatement)((ScriptIfStatement) statement).getElseBranch());
            }
            else if (((ScriptIfStatement) statement).getElseBranch() != null && ((ScriptIfStatement) statement).getElseBranch() instanceof ScriptBlock) {
                returnStatements.addAll(collectReturnStatementInBlock((ScriptBlock) ((ScriptIfStatement) statement).getElseBranch()));
            }
            else if (((ScriptIfStatement) statement).getElseBranch() != null && ((ScriptIfStatement) statement).getElseBranch() instanceof ScriptIfStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptIfStatement) ((ScriptIfStatement) statement).getElseBranch()));
            }
            else if (((ScriptIfStatement) statement).getElseBranch() != null && ((ScriptIfStatement) statement).getElseBranch() instanceof ScriptWhileStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptWhileStatement) ((ScriptIfStatement) statement).getElseBranch()));
            }
            else if (((ScriptIfStatement) statement).getElseBranch() != null && ((ScriptIfStatement) statement).getElseBranch() instanceof ScriptForStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptForStatement) ((ScriptIfStatement) statement).getElseBranch()));
            }
        } else if ( statement instanceof ScriptWhileStatement) {
            if ( ((ScriptWhileStatement) statement).getStatement() instanceof ScriptReturnStatement ) {
                returnStatements.add((ScriptReturnStatement)((ScriptWhileStatement) statement).getStatement());
            } else if (((ScriptWhileStatement) statement).getStatement() instanceof ScriptBlock) {
                returnStatements.addAll(collectReturnStatementInBlock((ScriptBlock) (((ScriptWhileStatement) statement).getStatement())));
            }
            else if (((ScriptWhileStatement) statement).getStatement() instanceof ScriptIfStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptIfStatement) ((ScriptWhileStatement) statement).getStatement()));
            }
            else if (((ScriptWhileStatement) statement).getStatement() instanceof ScriptWhileStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptWhileStatement) ((ScriptWhileStatement) statement).getStatement()));
            }
            else if (((ScriptWhileStatement) statement).getStatement() instanceof ScriptForStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptForStatement) ((ScriptWhileStatement) statement).getStatement()));
            }
        }  else if ( statement instanceof ScriptForStatement) {
            if ( ((ScriptForStatement) statement).getStatement() != null && ((ScriptForStatement) statement).getStatement() instanceof ScriptReturnStatement ) {
                returnStatements.add((ScriptReturnStatement)((ScriptForStatement) statement).getStatement());
            }
            else if (((ScriptForStatement) statement).getStatement() != null && ((ScriptForStatement) statement).getStatement() instanceof ScriptBlock) {
                returnStatements.addAll(collectReturnStatementInBlock((ScriptBlock) (((ScriptForStatement) statement).getStatement())));
            }
            else if (((ScriptForStatement) statement).getStatement() != null && ((ScriptForStatement) statement).getStatement() instanceof ScriptIfStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptIfStatement) ((ScriptForStatement) statement).getStatement()));
            }
            else if (((ScriptForStatement) statement).getStatement() != null && ((ScriptForStatement) statement).getStatement() instanceof ScriptWhileStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptWhileStatement) ((ScriptForStatement) statement).getStatement()));
            }
            else if (((ScriptForStatement) statement).getStatement() != null && ((ScriptForStatement) statement).getStatement() instanceof ScriptForStatement) {
                returnStatements.addAll(collectReturnStatementInStatement((ScriptForStatement) ((ScriptForStatement) statement).getStatement()));
            }
        } else if ( statement instanceof ScriptBlock) {
            returnStatements.addAll(collectReturnStatementInBlock((ScriptBlock) statement));
        } else if (statement instanceof ScriptReturnStatement) {
            returnStatements.add((ScriptReturnStatement) statement);
        }
        return returnStatements;
    }


    public static List<ScriptReturnStatement> collectReturnStatementInBlock(ScriptBlock block) {

        List<ScriptReturnStatement> returnStatements = new ArrayList<>();
        block.getStatements().stream().forEach( statement -> {
                returnStatements.addAll(collectReturnStatementInStatement(statement));
                });
        return returnStatements;
    }

    public static List<ScriptReturnStatement> collectReturnStatementInScript(Script script) {

        List<ScriptReturnStatement> returnStatements = new ArrayList<>();
        script.getBlocks().stream().forEach(b -> {
            returnStatements.addAll(collectReturnStatementInBlock(b));
        });
        return returnStatements;
    }

    public static List<ScriptExpressionReference> getReturnReferences(Script script) {
        return     collectReturnStatementInScript(script).stream().filter(s -> s.getValue()!= null)
                .map(ScriptReturnStatement::getValue)
                .collect(Collectors.toList());
    }

    public boolean scriptReferenceIsMany(ScriptExpressionReference ref) {
        if (ref != null) {
            return ref.getExpression() instanceof CollectionExpression;
        }
        return false;
    }
}
