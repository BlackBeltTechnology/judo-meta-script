package hu.blackbelt.judo.meta.script.builder.jcl;

import hu.blackbelt.judo.meta.jcl.jcldsl.Statement;
import org.eclipse.emf.ecore.EObject;

public class JclScriptBuildException extends RuntimeException {
    public JclScriptBuildException(String message) {
        super(message);
    }

    public JclScriptBuildException(String message, Throwable cause) {
        super(message, cause);
    }
}
