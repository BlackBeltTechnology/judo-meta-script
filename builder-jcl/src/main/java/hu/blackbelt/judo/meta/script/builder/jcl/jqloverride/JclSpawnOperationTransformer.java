package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import java.util.Optional;

import org.eclipse.emf.common.util.EList;

import hu.blackbelt.judo.meta.expression.Expression;
import hu.blackbelt.judo.meta.expression.ObjectExpression;
import hu.blackbelt.judo.meta.expression.TypeName;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.AbstractJqlExpressionTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.SpawnOperation;
import hu.blackbelt.judo.meta.script.util.builder.SpawnExpressionBuilder;

public class JclSpawnOperationTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U> extends AbstractJqlExpressionTransformer<SpawnOperation, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    public JclSpawnOperationTransformer(JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlTransformers) {
        super(jqlTransformers);
    }

    @Override
    protected Expression doTransform(SpawnOperation castOperation, ExpressionBuildingVariableResolver context) {
    	ObjectExpression transformedOperand = (ObjectExpression) jqlTransformers.transform(castOperation.getOperand(), context);
    	TypeName typeName = jqlTransformers.getTypeNameFromResource(castOperation.getType());
    	NE sourceType = (NE) transformedOperand.getObjectType(getModelAdapter());
    	NE targetType = getModelAdapter().get(typeName).get();
    	if (!isCompatibleType(sourceType, targetType)) {
    		throw new IllegalArgumentException("Spawn types are not compatible.");
    	}
    	return SpawnExpressionBuilder.create()
    		.withObjectExpression(transformedOperand)
    		.withTypeName(typeName)
    		.build();
    }
    
    public boolean isCompatibleType(NE from, NE to) {
    	C c1 = (C) from;
    	C c2 = (C) to;
    	boolean result;
    	result = jqlTransformers.isKindOf(c1, c2) || jqlTransformers.isKindOf(c2, c1);
    	if (!result) {
	    	EList<TO> allMappedTransferObjectTypes = getModelAdapter().getAllMappedTransferObjectTypes();
	    	if (allMappedTransferObjectTypes.contains(from) && allMappedTransferObjectTypes.contains(to)) {
	    		TO leftTo = (TO) from;
	    		TO rightTo = (TO) to;
	    		result = result || getModelAdapter().getMappedEntityType(leftTo).equals(getModelAdapter().getMappedEntityType(rightTo));
	    	}
    	}
    	return result;
    }

}
