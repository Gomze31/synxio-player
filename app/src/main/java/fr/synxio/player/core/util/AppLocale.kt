package fr.synxio.player.core.util

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * Langue de l'app, tenue par AppCompat (`setApplicationLocales`, stockage `autoStoreLocales`).
 * Pour le code sans configuration d'activité (service, worker, widgets, Auto), [localized]
 * rend un `Context` dont les ressources parlent la langue choisie.
 */
object AppLocale {

    fun selectedChoice(): AppLanguageChoice =
        AppLocaleResolver.choice(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    fun current(): Locale =
        AppLocaleResolver.resolve(AppCompatDelegate.getApplicationLocales().toLanguageTags(), Locale.getDefault())

    fun apply(choice: AppLanguageChoice) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(choice.tag))
    }

    fun localized(context: Context): Context {
        val locale = current()
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun mlKitLanguage(): String = AppLocaleResolver.mlKitLanguage(current())
}
