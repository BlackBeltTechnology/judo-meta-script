package hu.blackbelt.judo.meta.script.builder.jcl;

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.script.Script;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuildingContext.JclContextGraphNode;

public class PartialScript<OP> {

    private final Script script;
    private final JclScriptBuildingContext<OP> context;
    private ExpressionBuildingVariableResolver scopedContext;

	public PartialScript(Script script, JclScriptBuildingContext<OP> context) {
        this.script = script;
        this.context = context;
        if (context.getLastBuiltPart() != null) {
        	EObject contextCreatorCandidate = context.getLastBuiltPart();
        	scopedContext = context.findContextForCreator(contextCreatorCandidate);
        }
    }
	
    public Script getScript() {
		return script;
	}

	public JclScriptBuildingContext<OP> getContext() {
		return context;
	}
	
	public ExpressionBuildingVariableResolver getScopedContext() {
		return scopedContext != null ? scopedContext : context;
	}

}
