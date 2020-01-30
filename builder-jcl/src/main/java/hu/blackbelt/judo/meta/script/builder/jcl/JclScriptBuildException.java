package hu.blackbelt.judo.meta.script.builder.jcl;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.script.Script;

public class JclScriptBuildException extends RuntimeException {
    
	private EObject jclObject;
	private List<JclScriptBuildingError> errors = new ArrayList<>();
	private Script partialScript;

	public Script getPartialScript() {
		return partialScript;
	}

	public EObject getJclObject() {
		return jclObject;
	}

	public JclScriptBuildException(String message, EObject jclObject) {
        super(message);
		this.jclObject = jclObject;
    }

    public JclScriptBuildException(String message, Throwable cause, EObject jclObject) {
        super(message, cause);
        this.jclObject = jclObject;
    }

	public JclScriptBuildException(Script partialScript, List<JclScriptBuildingError> errors) {
		super("Errors during building script.");
		this.partialScript = partialScript;
		this.errors = errors;
	}
	
	public List<JclScriptBuildingError> getErrors() {
		return errors;
	}


}
