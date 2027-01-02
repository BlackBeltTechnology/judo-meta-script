# AGENTS.md — `builder-jcl/src/main/java/hu/blackbelt/judo/meta/script/builder/jcl/jqloverride`

JCL overrides of the JQL expression transformers. They turn navigation, object selector functions, spawn and immutable/mutable operators into Script expressions.

| File | Purpose |
| --- | --- |
| `JclNavigationFeatureTransformer.java` | Transforms navigation features into JCL calls: `isExtendedFeature`, `transformExtendedFeature`, complex and primitive query calls, static calls and bound or unbound operations. Static parameterized query calls are allowed only on unmapped transfer objects (`UNSUPPORTED_STATIC_QUERY_CALL_FORMAT`). |
| `JclNavigationTransformer.java` | Extends the JQL navigation transformer: `findBase` resolves the base of a navigation and `createVariableReference` builds a variable base. `getFeatureTransformer` returns the `JclNavigationFeatureTransformer`. |
| `JclObjectSelectorFunctionTransformer.java` | Maps the `ObjectSelector` values `HEAD`, `TAIL`, `HEADS` and `TAILS` to script object selectors. `isDescending` accepts `null`, `asc` and `desc` and throws `IllegalArgumentException` otherwise. `apply` builds order-by items from the function parameters; a `SortExpression` without parameters gets a selector with no order-by of its own. |
| `JclSpawnOperationTransformer.java` | Transforms a spawn operation into a `SpawnExpressionBuilder` expression. Throws `IllegalArgumentException` for immutable operands and for source and target types with no mapped transfer object compatibility. |
| `JclUnaryOperationTransformer.java` | Handles the `IMMUTABLE` and `MUTABLE` unary operators through `wrapExpression`, which wraps collections and objects and throws `IllegalArgumentException` for other transformed types. Other operators go to `super.doTransform`. |
