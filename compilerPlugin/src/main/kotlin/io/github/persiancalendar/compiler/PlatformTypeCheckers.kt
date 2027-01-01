package io.github.persiancalendar.compiler

import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory1
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.Severity
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.DiagnosticParameterRenderer
import org.jetbrains.kotlin.diagnostics.rendering.RenderingContext
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.declarations.FirDeclarationOrigin
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirReturnExpression
import org.jetbrains.kotlin.fir.expressions.FirVariableAssignment
import org.jetbrains.kotlin.fir.expressions.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirVariableSymbol
import org.jetbrains.kotlin.fir.types.ConeFlexibleType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName

class PlatformTypeCheckers(session: FirSession) : FirAdditionalCheckersExtension(session) {
    override val expressionCheckers: ExpressionCheckers =
        object : ExpressionCheckers() {
            override val functionCallCheckers = setOf(PlatformTypeFunctionCallChecker)
            override val propertyAccessExpressionCheckers = setOf(PlatformTypePropertyAccessChecker)
            override val variableAssignmentCheckers = setOf(PlatformTypeAssignmentChecker)
            override val returnExpressionCheckers = setOf(PlatformTypeReturnChecker)
        }

    override val declarationCheckers: DeclarationCheckers =
        object : DeclarationCheckers() {
            override val propertyCheckers = setOf(PlatformTypePropertyChecker)
        }
}

private object PlatformTypeFunctionCallChecker :
    FirFunctionCallChecker(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        if (expression.isNullAwareExtension(context.session)) return
        reportIfPlatformReceiver(expression.explicitReceiver, reporter)
        reportPlatformArguments(expression, reporter)
    }
}

private object PlatformTypePropertyAccessChecker :
    FirPropertyAccessExpressionChecker(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirPropertyAccessExpression) {
        if (expression.isNullAwareExtension(context.session)) return
        reportIfPlatformReceiver(expression.explicitReceiver, reporter)
    }
}

private object PlatformTypeAssignmentChecker :
    FirExpressionChecker<FirVariableAssignment>(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirVariableAssignment) {
        val targetType = expression.lValue.resolvedType
        if (targetType.isMarkedNullable || targetType is ConeFlexibleType) return
        reportPlatformValue(expression.rValue, "assigned to a non-null variable", reporter)
    }
}

private object PlatformTypeReturnChecker :
    FirExpressionChecker<FirReturnExpression>(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirReturnExpression) {
        val returnType = expression.target.labeledElement.symbol.resolvedReturnType
        if (returnType.isMarkedNullable || returnType is ConeFlexibleType) return
        reportPlatformValue(
            expression.result,
            "returned from a non-null function `${expression.target.labeledElement.symbol.callableId.callableName}`",
            reporter,
        )
    }
}

private object PlatformTypePropertyChecker :
    FirDeclarationChecker<FirProperty>(MppCheckerKind.Common) {
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirProperty) {
        // Inferred platform types are already checked at their consuming expression.
        if (declaration.returnTypeRef.source == null) return
        val propertyType = declaration.symbol.resolvedReturnType
        if (propertyType.isMarkedNullable || propertyType is ConeFlexibleType) return
        reportPlatformValue(
            declaration.initializer,
            "assigned to non-null property `${declaration.name}`",
            reporter,
        )
    }
}

@OptIn(SymbolInternals::class)
context(context: CheckerContext)
private fun reportPlatformArguments(
    expression: FirFunctionCall,
    reporter: DiagnosticReporter,
) {
    val symbol = expression.toResolvedCallableSymbol(context.session) as? FirFunctionSymbol<*> ?: return
    // Java parameter names are synthetic and Java declarations do not express Kotlin nullability.
    if (symbol.origin is FirDeclarationOrigin.Java || symbol.fir.source == null) return
    val parameters = symbol.valueParameterSymbols
    var positionalIndex = 0
    for (argument in expression.argumentList.arguments) {
        val named = argument as? FirNamedArgumentExpression
        if (named?.isSpread == true) continue
        val value = named?.expression ?: argument
        val parameter: FirValueParameterSymbol =
            if (named != null) {
                parameters.firstOrNull { it.name == named.name } ?: continue
            } else {
                parameters.getOrNull(positionalIndex++) ?: continue
            }
        val parameterType = parameter.resolvedReturnType
        if (parameterType.isMarkedNullable || parameterType is ConeFlexibleType) continue
        reportPlatformValue(
            value,
            "argument to non-null parameter `${parameter.name}`",
            reporter,
        )
    }
}

private fun FirQualifiedAccessExpression.isNullAwareExtension(session: FirSession): Boolean {
    val symbol = toResolvedCallableSymbol(session) ?: return false
    if (symbol.resolvedReceiverType?.isMarkedNullable != true) return false
    val resultType = resolvedType
    return !resultType.isMarkedNullable && resultType !is ConeFlexibleType
}

context(context: CheckerContext)
private fun reportIfPlatformReceiver(
    receiver: FirExpression?,
    reporter: DiagnosticReporter,
) = reportPlatformValue(receiver, "dereference", reporter)

context(context: CheckerContext)
private fun reportPlatformValue(
    value: FirExpression?,
    usage: String,
    reporter: DiagnosticReporter,
) {
    if (value == null) return
    if (value.resolvedType !is ConeFlexibleType) return
    val symbol = value.callableSymbol(context.session) ?: return
    if (symbol.resolvedAnnotationClassIds.any { it in NON_NULL_ANNOTATIONS }) return
    val callableKey = symbol.callableId.toString().replace('/', '.')
    if (callableKey.startsWith("kotlin.")) return
    if (callableKey.startsWith("_synthetic.")) return
    if (callableKey in ALWAYS_NON_NULL) return
    reporter.reportOn(
        value.source,
        PlatformTypeDiagnostic.factory,
        buildString {
            append("Java platform type ")
            append(usage)
            append(": `")
            append(callableKey)
            append("` is used without a null check.\n")
            append("The Java declaration has no compiler-visible @NonNull annotation, so Kotlin sees a platform type.\n")
            append("Fix: use `?.` or `?:`, or add a recognized @NonNull annotation to the Java API.")
        },
        context,
    )
}

private fun FirExpression.callableSymbol(session: FirSession): FirCallableSymbol<*>? {
    val symbol = toResolvedCallableSymbol(session) ?: return null
    if (symbol is FirVariableSymbol<*>) {
        val initializer = symbol.resolvedInitializer ?: return null
        return initializer.callableSymbol(session)
    }
    return symbol
}

private val NON_NULL_ANNOTATIONS =
    setOf(
        ClassId.topLevel(FqName("android.annotation.NonNull")),
        ClassId.topLevel(FqName("androidx.annotation.NonNull")),
        ClassId.topLevel(FqName("android.support.annotation.NonNull")),
    )

private object PlatformTypeDiagnostic {
    @Suppress("UNCHECKED_CAST")
    private val rendererMap: KtDiagnosticFactoryToRendererMap =
        KtDiagnosticFactoryToRendererMap::class.java
            .getDeclaredConstructor(String::class.java)
            .apply { isAccessible = true }
            .newInstance("PlatformType") as KtDiagnosticFactoryToRendererMap

    private val renderer =
        object : BaseDiagnosticRendererFactory() {
            override val MAP: KtDiagnosticFactoryToRendererMap get() = rendererMap
        }

    private val stringRenderer =
        object : DiagnosticParameterRenderer<String> {
            override fun render(obj: String, renderingContext: RenderingContext): String = obj
        }

    val factory: KtDiagnosticFactory1<String> =
        KtDiagnosticFactory1(
            "JAVA_PLATFORM_TYPE",
            Severity.ERROR,
            SourceElementPositioningStrategies.DEFAULT,
            PsiElement::class,
            renderer,
        )

    init {
        rendererMap.put(factory, "{0}", stringRenderer)
    }
}

// These Java APIs are documented/guaranteed to return a non-null value even though the
// platform stubs do not carry that information.
private val ALWAYS_NON_NULL =
    setOf(
        "java.lang.Class.forName",
        "java.lang.Class.getDeclaredField",
        "java.lang.Class.getDeclaredMethod",
        "java.lang.Class.getMethod",
        "java.util.Locale.forLanguageTag",
        "android.content.Context.getSharedPreferences",
        "java.nio.ByteBuffer.allocateDirect",
        "java.nio.ByteBuffer.asFloatBuffer",
        "java.nio.ByteBuffer.order",
        "java.util.Locale.getDefault",
    )
