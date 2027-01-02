package com.anaplan.engineering.kazuki.ksp.type

import com.anaplan.engineering.kazuki.core.Invariant
import com.anaplan.engineering.kazuki.core.InvariantFailure
import com.anaplan.engineering.kazuki.core.internal._InvariantClause
import com.anaplan.engineering.kazuki.core.internal._Invariants
import com.anaplan.engineering.kazuki.ksp.isModule
import com.anaplan.engineering.kazuki.ksp.qualifiedModuleName
import com.google.devtools.ksp.getAnnotationsByType
import com.google.devtools.ksp.getClassDeclarationByName
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.anaplan.engineering.kazuki.ksp.lazy
import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.isAnnotationPresent
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy

internal const val validityFunctionName = "isValid"
internal const val invariantClausesPropertyName = "invariantClauses"
internal const val enforceInvariantParameterName = "enforceInvariant"
internal const val failedInvariantClausesVariableName = "failedInvariantClauses"

internal sealed interface InvariantClause {
    val name: String
    val functionString: String
}

// TODO - optionally get name from annotation?
internal class InvariantFunction(fn: KSFunctionDeclaration) : InvariantClause {
    override val name = fn.simpleName.asString()
    override val functionString = "::${this.name}"
}

internal class InvariantPrimitiveProperty(
    validationFn: KSFunctionDeclaration,
    property: KSPropertyDeclaration
) : InvariantClause {
    override val name = property.simpleName.asString()
    override val functionString = "{ ${validationFn.qualifiedName!!.asString()}(${this.name}) }"
}

internal class FreeformInvariant(override val name: String, override val functionString: String) : InvariantClause

@OptIn(KspExperimental::class)
// TODO properties of collections of primitives with invariants
internal fun TypeSpec.Builder.addInvariantFrom(
    interfaceClassDcl: KSClassDeclaration,
    typeGenerationContext: TypeGenerationContext,
    additionalInvariantParts: List<InvariantClause> = emptyList(),
    validityRequiresOverride: Boolean = true,
): Boolean {
    val invariantClauses = mutableListOf<InvariantClause>().apply {
        orderedInvariantFunctions(interfaceClassDcl, typeGenerationContext).forEach { add(InvariantFunction(it)) }
        interfaceClassDcl.declarations.filterIsInstance<KSPropertyDeclaration>()
            .map { it to typeGenerationContext.primitiveInvariants[it.type.resolve().declaration.qualifiedName?.asString()] }
            .filter { it.second != null }
            .forEach { add(InvariantPrimitiveProperty(it.second!!, it.first)) }
        addAll(additionalInvariantParts)
    }
    addAnnotation(AnnotationSpec.builder(_Invariants::class).apply {
        invariantClauses.filterIsInstance<InvariantFunction>().forEach { addMember("%S", it.name) }
    }.build())
    return if (invariantClauses.isEmpty()) {
        addFunction(FunSpec.builder(validityFunctionName).apply {
            addModifiers(KModifier.OVERRIDE)
            returns(Boolean::class)
            addStatement("return true")
        }.build())
        false
    } else {
        val moduleName = interfaceClassDcl.simpleName.asString()
        addProperty(
            PropertySpec.builder(
                invariantClausesPropertyName,
                List::class.parameterizedBy(_InvariantClause::class)
            ).apply {
                addModifiers(KModifier.PRIVATE)
                val clauses =
                    invariantClauses.joinToString(", ") { "${_InvariantClause::class.qualifiedName}(\"${moduleName}\",·\"${it.name}\",·${it.functionString})" }
                initializer("listOf($clauses)")
            }.build()
        )
        addProperty(
            PropertySpec.builder(
                failedInvariantClausesVariableName,
                List::class.parameterizedBy(_InvariantClause::class)
            ).apply {
                addModifiers(KModifier.PRIVATE)
                lazy("%M($invariantClausesPropertyName)", MemberName("com.anaplan.engineering.kazuki.core.internal", "failedClauses"))
            }.build()
        )
        addInitializerBlock(CodeBlock.builder().apply {
            beginControlFlow("if ($enforceInvariantParameterName)")
            beginControlFlow("if ($failedInvariantClausesVariableName.isNotEmpty())")
            addStatement("val msg = $failedInvariantClausesVariableName.joinToString(\"·and·\")·{ it.clauseName }")
            addStatement("throw %T(%P)", InvariantFailure::class, "$moduleName invariant failed for \${pretty()} in: \$msg")
            endControlFlow()
            endControlFlow()
        }.build())
        addFunction(FunSpec.builder(validityFunctionName).apply {
            if (validityRequiresOverride) {
                addModifiers(KModifier.OVERRIDE)
            }
            returns(Boolean::class)
            addStatement("return $invariantClausesPropertyName.all·{ it.holds }")
        }.build())
        true
    }
}
/*
 * The invariant functions of classDcl in the order they are checked. A clause may assume that the clauses before it
 * hold, so each super type's clauses come first, in the order of the super types, and the clauses classDcl declares
 * come last, in declaration order.
 *
 * getAllFunctions keeps declaration order for the functions of classDcl itself, but a super module compiled into a
 * class file gives its functions in an arbitrary order. Its order is read instead from the _Invariants annotation on
 * the type generated for it.
 *
 * Only the order is decided here: the clauses are still those that getAllFunctions finds with @Invariant. Any that
 * no ordering places, such as those of a compiled interface that is not a module, follow in the order it gives.
 */
@OptIn(KspExperimental::class)
private fun orderedInvariantFunctions(
    classDcl: KSClassDeclaration,
    typeGenerationContext: TypeGenerationContext
): List<KSFunctionDeclaration> {
    val invariantFunctions = classDcl.getAllFunctions()
        .filter { it.isAnnotationPresent(Invariant::class) }
        .associateBy { it.simpleName.asString() }
    val ordered = invariantOrder(classDcl, typeGenerationContext).mapNotNull { invariantFunctions[it] }
    return (ordered + invariantFunctions.values).distinct()
}

@OptIn(KspExperimental::class)
private fun invariantOrder(classDcl: KSClassDeclaration, typeGenerationContext: TypeGenerationContext): List<String> {
    val inherited = classDcl.superTypes.mapNotNull { it.resolve().declaration.resolveAlias() as? KSClassDeclaration }
        .flatMap { superDcl ->
            if (superDcl.containingFile == null) {
                compiledInvariantOrder(superDcl, typeGenerationContext)
            } else {
                invariantOrder(superDcl, typeGenerationContext)
            }
        }
    val own = classDcl.declarations.filterIsInstance<KSFunctionDeclaration>()
        .filter { it.isAnnotationPresent(Invariant::class) }
        .map { it.simpleName.asString() }
    return (inherited + own).distinct().toList()
}

private tailrec fun KSDeclaration.resolveAlias(): KSDeclaration =
    if (this is KSTypeAlias) type.resolve().declaration.resolveAlias() else this

/*
 * The order recorded when a compiled module was generated, which already includes its own super types. A compiled
 * interface that is not a module, or a module whose generated type cannot be found, has no recorded order, so its
 * clauses are taken in the order getAllFunctions gives.
 */
@OptIn(KspExperimental::class)
private fun compiledInvariantOrder(
    classDcl: KSClassDeclaration,
    typeGenerationContext: TypeGenerationContext
): List<String> {
    val generated = if (classDcl.isModule) {
        typeGenerationContext.resolver.getClassDeclarationByName(classDcl.qualifiedModuleName)
            ?.declarations?.filterIsInstance<KSClassDeclaration>()
            ?.firstOrNull {
                it.simpleName.asString().startsWith("${classDcl.simpleName.asString()}_") &&
                        it.isAnnotationPresent(_Invariants::class)
            }
    } else {
        null
    }
    return generated?.getAnnotationsByType(_Invariants::class)?.single()?.clauses?.toList()
        ?: classDcl.getAllFunctions().filter { it.isAnnotationPresent(Invariant::class) }
            .map { it.simpleName.asString() }.toList()
}
