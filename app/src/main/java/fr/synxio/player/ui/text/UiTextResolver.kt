package fr.synxio.player.ui.text

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.UiTextResolver
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Met en forme les arguments avant `getString` : mois en toutes lettres, textes imbriqués résolus. */
internal fun formatArgs(args: List<Any>, locale: Locale, nested: (UiText) -> String): List<Any> =
    args.map { arg ->
        when (arg) {
            is YearMonth -> arg.month.getDisplayName(TextStyle.FULL, locale)
            is UiText -> nested(arg)
            else -> arg
        }
    }

/** Résolveur Android : ressources du contexte localisé par [AppLocale]. */
class ContextUiTextResolver(context: Context) : UiTextResolver {
    private val localized = AppLocale.localized(context)
    private val locale = AppLocale.current()

    override fun resolve(text: UiText): String = when (text) {
        is UiText.Raw -> text.text
        is UiText.Res -> localized.getString(text.id, *formatArgs(text.args, locale, ::resolve).toTypedArray())
        is UiText.Plural -> localized.resources.getQuantityString(
            text.id, text.quantity, *formatArgs(text.args, locale, ::resolve).toTypedArray(),
        )
        is UiText.Join -> text.parts.joinToString(text.separator, transform = ::resolve)
        is UiText.Duration -> longDuration(localized, text.ms)
    }
}

fun UiText.resolve(context: Context): String = ContextUiTextResolver(context).resolve(this)

@Composable
fun UiText.resolve(): String {
    val context = LocalContext.current
    val resolver = remember(context) { ContextUiTextResolver(context) }
    return resolver.resolve(this)
}

@Composable
fun UiText?.resolveOrEmpty(): String = this?.resolve() ?: ""
