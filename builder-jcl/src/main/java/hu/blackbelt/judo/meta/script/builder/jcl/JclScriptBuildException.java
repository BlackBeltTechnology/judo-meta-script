package hu.blackbelt.judo.meta.script.builder.jcl;

public class JclScriptBuildException extends RuntimeException {
    public JclScriptBuildException(String message) {
        super(message);
    }

    public JclScriptBuildException(String message, Throwable cause) {
        super(message, cause);
    }
}
