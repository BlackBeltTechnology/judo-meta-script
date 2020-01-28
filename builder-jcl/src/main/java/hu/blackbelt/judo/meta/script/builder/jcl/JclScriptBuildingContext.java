package hu.blackbelt.judo.meta.script.builder.jcl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.emf.ecore.EObject;

import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildingContext;

public class JclScriptBuildingContext extends JqlExpressionBuildingContext {

	private final List<JclScriptBuildingError> errors = new ArrayList<>();
	
	public void addError(String description, EObject jclObject) {
		errors.add(new JclScriptBuildingError(description, jclObject));
	}
	
	public List<JclScriptBuildingError> getErrors() {
		return Collections.unmodifiableList(errors);
	}
	
}
