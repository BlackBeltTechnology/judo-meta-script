package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.script.Script;

public class PartialScript<OP> {

    private final Script script;
    private final JclScriptBuildingContext<OP> context;

	public PartialScript(Script script, JclScriptBuildingContext<OP> context) {
        this.script = script;
        this.context = context;
    }
	
    public Script getScript() {
		return script;
	}

	public JclScriptBuildingContext<OP> getContext() {
		return context;
	}

}
