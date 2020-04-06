package hu.blackbelt.judo.meta.script.builder.jcl;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.script.Script;

public class JclScriptBuildException extends RuntimeException {
    
	private final EObject jclObject;
	private final List<JclScriptBuildingError> errors = new ArrayList<>();
	private final Script partialScript;

	public Script getPartialScript() {
		return partialScript;
	}

	public EObject getJclObject() {
		return jclObject;
	}

	public JclScriptBuildException(String message, EObject jclObject) {
        this(message, null, jclObject);
    }

    public JclScriptBuildException(String message, Throwable cause, EObject jclObject) {
        super(message, cause);
        this.jclObject = jclObject;
        this.partialScript = null;
    }

	public JclScriptBuildException(Script partialScript, List<JclScriptBuildingError> errors) {
		super("Errors during building script: " + errors);
		this.jclObject = null;
		this.partialScript = partialScript;
		this.errors.addAll(errors);
	}
	
	public List<JclScriptBuildingError> getErrors() {
		return errors;
	}
	
}
