package hu.blackbelt.judo.meta.script.builder.jcl;

import org.eclipse.emf.ecore.EObject;

public class JclScriptBuildingError {

	private final String description;
	private final EObject jclObject;
	
	public JclScriptBuildingError(String description, EObject jclObject) {
		this.description = description;
		this.jclObject = jclObject;
	}

	public String getDescription() {
		return description;
	}

	public EObject getJclObject() {
		return jclObject;
	}
	
	@Override
	public String toString() {
		return description + " " + jclObject;
	}
	
	
}
