package hu.blackbelt.judo.meta.script.adapters.asm;

import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.adapters.asm.AsmModelAdapter;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.resource.ResourceSet;

import java.util.Optional;

import static hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders.newTypeNameBuilder;
import static java.util.stream.Collectors.toList;

public class AsmScriptExpressionModelAdapter extends AsmModelAdapter {

    public AsmScriptExpressionModelAdapter(ResourceSet asmResourceSet, ResourceSet measureResourceSet) {
        super(asmResourceSet, measureResourceSet);
    }

    private TypeName getDefaultTransferObjectTypeName(TypeName elementName) {
        String[] namespaceElements = elementName.getNamespace().split(NAMESPACE_SEPARATOR);
        namespaceElements[0] = namespaceElements[0] + NAMESPACE_SEPARATOR + "_default_transferobjecttypes";
        return newTypeNameBuilder().withNamespace(String.join(NAMESPACE_SEPARATOR, namespaceElements)).withName(elementName.getName()).build();
    }

    public Optional<? extends EClassifier> get(TypeName elementName, boolean resolveDefaultTo) {
        if (!resolveDefaultTo) {
            return super.get(elementName);
        } else {
            Optional<? extends EClassifier> optionalClassifier = super.get(elementName);
            if (optionalClassifier.isPresent()) {
                EClassifier c = optionalClassifier.get();
                if (c instanceof EClass && AsmUtils.isEntityType((EClass) c)) {
                    TypeName defaultTransferObjectTypeName = getDefaultTransferObjectTypeName(super.buildTypeName(c).get());
                    Optional<? extends EClassifier> eClassifier = super.get(defaultTransferObjectTypeName);
                    return eClassifier;
                } else {
                    return optionalClassifier;
                }
            } else {
                return Optional.empty();
            }
        }
    }

    @Override
    public Optional<? extends EClassifier> get(TypeName elementName) {
        return get(elementName, true);
    }

//    @Override
//    public EList<EClass> getAllClasses() {
//        return ECollections.asEList(getAsmElement(EClass.class)
//                .filter(c -> (!AsmUtils.isEntityType(c) || getAsmUtils().isMappedTransferObjectType(c)) && !AsmUtils.isAccessPoint(c))
//                .collect(toList()));
//    }

    @Override
    public boolean isDerivedAttribute(EAttribute attribute) {
        return AsmUtils.isEntityType(attribute.getEContainingClass()) && super.isDerivedAttribute(attribute);
    }
}
