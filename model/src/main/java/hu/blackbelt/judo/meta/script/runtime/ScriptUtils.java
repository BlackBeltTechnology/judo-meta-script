package hu.blackbelt.judo.meta.script.runtime;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.common.util.UniqueEList;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.slf4j.LoggerFactory;

import hu.blackbelt.judo.meta.expression.CollectionExpression;
import hu.blackbelt.judo.meta.expression.ReferenceExpression;
import hu.blackbelt.judo.meta.expression.ReferenceSelector;
import hu.blackbelt.judo.meta.expression.variable.CollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.ObjectVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedCollectionVariable;
import hu.blackbelt.judo.meta.expression.variable.TypedObjectVariable;
import hu.blackbelt.judo.meta.script.Assignable;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.ScriptBlock;
import hu.blackbelt.judo.meta.script.ScriptExpressionReference;
import hu.blackbelt.judo.meta.script.ScriptForStatement;
import hu.blackbelt.judo.meta.script.ScriptIfStatement;
import hu.blackbelt.judo.meta.script.ScriptReference;
import hu.blackbelt.judo.meta.script.ScriptReturnStatement;
import hu.blackbelt.judo.meta.script.ScriptStatement;
import hu.blackbelt.judo.meta.script.ScriptVariableReference;
import hu.blackbelt.judo.meta.script.ScriptWhileStatement;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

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
    
    public static List<ScriptReference> getReturnReferences(Script script) {    	
    	return 	collectReturnStatementInScript(script).stream().filter(s -> s.getValue()!= null && s.getValue() instanceof ScriptReference)
    			.map(s -> (ScriptReference)s.getValue())
    	    	.collect(Collectors.toList());
    }
    
    public boolean scriptReferenceIsMany(ScriptReference ref) {
    	if (ref instanceof ScriptVariableReference) {
    		return ((ScriptVariableReference) ref).getVariable() instanceof TypedCollectionVariable;
    	} else if (ref instanceof ScriptExpressionReference) {
    		return ((ScriptExpressionReference) ref).getExpression() instanceof CollectionExpression;
    	}
    	return false;
    }
}
