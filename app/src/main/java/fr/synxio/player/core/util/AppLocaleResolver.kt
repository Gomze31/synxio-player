package fr.synxio.player.core.util

import java.util.Locale

/** Choix proposé dans Réglages › Langue. `tag` vide = suivre le système. */
enum class AppLanguageChoice(val tag: String) {
    SYSTEM(""),
    FRENCH("fr"),
    ENGLISH("en");
}

/**
 * Décide la langue effective de l'app à partir des balises choisies (format
 * `LocaleListCompat.toLanguageTags()`, vide = système). Pur : aucune dépendance Android.
 */
object AppLocaleResolver {

    fun resolve(selectedTags: String, systemDefault: Locale): Locale =
        when (choice(selectedTags)) {
            AppLanguageChoice.SYSTEM -> systemDefault
            AppLanguageChoice.FRENCH -> Locale.FRENCH
            AppLanguageChoice.ENGLISH -> Locale.ENGLISH
        }

    fun choice(selectedTags: String): AppLanguageChoice {
        val first = selectedTags.split(',').firstOrNull()?.trim().orEmpty()
        val language = first.substringBefore('-').lowercase()
        return AppLanguageChoice.entries.firstOrNull { it != AppLanguageChoice.SYSTEM && it.tag == language }
            ?: AppLanguageChoice.SYSTEM
    }

    /** Code ML Kit (`TranslateLanguage`) : « en » ou « fr », jamais autre chose. */
    fun mlKitLanguage(locale: Locale): String = if (locale.language == "en") "en" else "fr"
}
