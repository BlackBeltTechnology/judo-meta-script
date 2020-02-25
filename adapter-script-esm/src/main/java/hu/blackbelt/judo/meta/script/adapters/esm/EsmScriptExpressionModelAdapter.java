package hu.blackbelt.judo.meta.script.adapters.esm;

import hu.blackbelt.judo.meta.esm.structure.PrimitiveTypedElement;
import hu.blackbelt.judo.meta.esm.structure.ReferenceTypedElement;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import org.eclipse.emf.ecore.resource.ResourceSet;

public class EsmScriptExpressionModelAdapter extends EsmModelAdapter {

    public EsmScriptExpressionModelAdapter(ResourceSet asmResourceSet, ResourceSet measureResourceSet) {
        super(asmResourceSet, measureResourceSet);
    }

    @Override
    public boolean isDerivedAttribute(PrimitiveTypedElement attribute) {
        return false;
    }

    @Override
    public boolean isDerivedReference(ReferenceTypedElement reference) {
        return false;
    }
}
