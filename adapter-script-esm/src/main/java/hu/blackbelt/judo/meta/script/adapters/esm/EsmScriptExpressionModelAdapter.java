package hu.blackbelt.judo.meta.script.adapters.esm;

/*-
 * #%L
 * JUDO :: Script :: Model :: ESM Model adapter
 * %%
 * Copyright (C) 2018 - 2022 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 * 
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 * 
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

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
