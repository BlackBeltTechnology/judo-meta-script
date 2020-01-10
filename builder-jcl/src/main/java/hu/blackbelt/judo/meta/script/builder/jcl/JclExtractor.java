package hu.blackbelt.judo.meta.script.builder.jcl;

import org.eclipse.emf.ecore.resource.ResourceSet;

/**
 * Extract all JCL expressions from a given model and create expression resource set.
 */
public interface JclExtractor {

    String JQL_DIALECT = "JCL";

    /**
     * Extract all JCL expressions that have no binding yet to a given resource set (created by constructor).
     *
     * @return expression resource set
     */
    ResourceSet extractScripts();
}
