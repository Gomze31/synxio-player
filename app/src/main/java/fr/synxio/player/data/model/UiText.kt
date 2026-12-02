package fr.synxio.player.data.model

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * Texte destiné à l'écran, porté comme donnée : un id de ressource et ses arguments, jamais une
 * phrase. Les moteurs purs produisent des [UiText] ; l'UI (ou un [UiTextResolver] injecté) les
 * résout dans la langue de l'app. Les arguments sont des valeurs : `Int`, `Float`, `String`,
 * `java.time.YearMonth` (nom de mois à la résolution) ou un autre [UiText].
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Plural(@PluralsRes val id: Int, val quantity: Int, val args: List<Any> = listOf(quantity)) : UiText
    data class Raw(val text: String) : UiText
    data class Join(val parts: List<UiText>, val separator: String = " · ") : UiText
    /** Durée longue (« 2 h 10 min »), formatée par l'UI dans la langue de l'app. */
    data class Duration(val ms: Long) : UiText
}

fun res(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())
fun plural(@PluralsRes id: Int, quantity: Int, vararg args: Any): UiText =
    UiText.Plural(id, quantity, if (args.isEmpty()) listOf(quantity) else args.toList())
fun String.raw(): UiText = UiText.Raw(this)

/** Fait la phrase. Implémenté côté Android ; les tests JVM passent un faux déterministe. */
fun interface UiTextResolver {
    fun resolve(text: UiText): String
}
