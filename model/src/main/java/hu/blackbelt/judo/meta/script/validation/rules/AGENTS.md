# AGENTS.md — `model/src/main/java/hu/blackbelt/judo/meta/script/validation/rules`

Java validation rules for the Script model. Each rule mirrors an EVL constraint in `model/src/main/epsilon/validations/script/binding.evl`.

| File | Purpose |
| --- | --- |
| `OperationBindingValidations.java` | Java version of `binding.evl` for `@ValidationContext(OperationBinding.class)`. Guards `operationUpperBoundIsOne`, `operationUpperBoundIsNotOne` and `hasReturnReferences`, and three `@Constraint` rules. `scriptReturnTypeIsValid` passes when types cannot be resolved, which the EVL rule does not do. |
