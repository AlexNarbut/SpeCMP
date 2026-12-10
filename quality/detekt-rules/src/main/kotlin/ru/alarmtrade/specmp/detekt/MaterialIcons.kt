package ru.alarmtrade.specmp.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtPackageDirective
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

/** Пакет `androidx.compose.material.icons`: импорт (в т. ч. `*` и алиас), полное имя в выражении/типе, свой `package`. */
class MaterialIcons(config: Config) :
    Rule(config, "Material-иконки запрещены: только CmpIcons со своими векторами (docs/ui-kit.md, «Иконки»).") {

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val name = importDirective.importedFqName?.asString() ?: return
        if (name.isMaterialIcons()) report(importDirective)
    }

    override fun visitPackageDirective(directive: KtPackageDirective) {
        super.visitPackageDirective(directive)
        if (directive.fqName.asString().isMaterialIcons()) report(directive)
    }

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        if (expression.getParentOfType<KtImportDirective>(true) != null) return
        if (expression.getParentOfType<KtPackageDirective>(true) != null) return
        if (expression.compactText() == PACKAGE) report(expression)
    }

    override fun visitUserType(type: KtUserType) {
        super.visitUserType(type)
        if (type.compactText() == PACKAGE) report(type)
    }

    private fun KtElement.compactText() = text.filterNot(Char::isWhitespace)

    private fun String.isMaterialIcons() = this == PACKAGE || startsWith("$PACKAGE.")

    private fun report(element: KtElement) {
        report(Finding(Entity.from(element), MESSAGE))
    }

    private companion object {
        const val PACKAGE = "androidx.compose.material.icons"
        const val MESSAGE =
            "Material-иконки запрещены: CmpIcons.X со своим вектором (CmpCustomIcons*.kt); новой иконки нет — " +
                "скилл icon-design."
    }
}
