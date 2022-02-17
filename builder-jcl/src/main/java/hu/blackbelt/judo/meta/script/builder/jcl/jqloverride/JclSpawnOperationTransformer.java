package hu.blackbelt.judo.meta.script.builder.jcl.jqloverride;

import hu.blackbelt.judo.meta.expression.*;
import hu.blackbelt.judo.meta.expression.builder.jql.ExpressionBuildingVariableResolver;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder.MappedTransferObjectCompatibility;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlTransformers;
import hu.blackbelt.judo.meta.expression.builder.jql.expression.AbstractJqlExpressionTransformer;
import hu.blackbelt.judo.meta.jql.jqldsl.QualifiedName;
import hu.blackbelt.judo.meta.jql.jqldsl.SpawnOperation;
import hu.blackbelt.judo.meta.script.builder.jcl.JclScriptBuilder;
import hu.blackbelt.judo.meta.script.util.builder.SpawnExpressionBuilder;

import static hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuilder.getTypeNameOf;

public class JclSpawnOperationTransformer<NE, P extends NE, E extends P, C extends NE, PTE, RTE, TO extends NE, TA, TR, S, M, U> extends AbstractJqlExpressionTransformer<SpawnOperation, NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> {

    public JclSpawnOperationTransformer(JqlTransformers<NE, P, E, C, PTE, RTE, TO, TA, TR, S, M, U> jqlTransformers) {
        super(jqlTransformers);
    }

    @Override
    protected Expression doTransform(SpawnOperation spawnOperation, ExpressionBuildingVariableResolver context) {
    	ObjectExpression transformedOperand = (ObjectExpression) jqlTransformers.transform(spawnOperation.getOperand(), context);
    	if (JclScriptBuilder.isImmutable(transformedOperand)) {
    			throw new IllegalArgumentException("Cannot spawn immutable objects");
    	}
		QualifiedName qualifiedName = spawnOperation.getType();
		TypeName typeName = getTypeNameOf(
				qualifiedName,
				() -> jqlTransformers.buildTypeName(context.getContextNamespace().get(), qualifiedName.getName()),
				() -> jqlTransformers.buildTypeName(qualifiedName));
    	TO sourceType = (TO) transformedOperand.getObjectType(getModelAdapter());
    	TO targetType = (TO) getModelAdapter().get(typeName).get();
    	if (jqlTransformers.getExpressionBuilder().getMappedTransferObjectTypeCompatibility(sourceType, targetType) == MappedTransferObjectCompatibility.NONE) {
    		throw new IllegalArgumentException(String.format("%s is not assignable to %s", sourceType, targetType));
    	}
    	return SpawnExpressionBuilder.create()
    		.withObjectExpression(transformedOperand)
    		.withTypeName(typeName)
    		.build();
    }
    
}
