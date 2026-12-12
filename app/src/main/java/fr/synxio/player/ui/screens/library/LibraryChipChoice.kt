package fr.synxio.player.ui.screens.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import fr.synxio.player.data.model.LibraryTab

/**
 * Puce affichée par la Bibliothèque. La valeur persistée (`library_last_chip`, réécrite aussi
 * par l'onglet par défaut des Réglages) est la seule source de vérité ; [pick] n'est qu'un
 * reflet optimiste, le temps de l'aller-retour DataStore.
 */
@Stable
internal class LibraryChipChoice(private val stored: LibraryChip) {
    private var picked by mutableStateOf<LibraryChip?>(null)

    val chip: LibraryChip get() = picked ?: stored

    fun pick(chip: LibraryChip) {
        picked = chip
    }
}

/**
 * Le choix optimiste repart de zéro dès que la valeur persistée change, et n'est pas sauvegardé :
 * au retour d'un autre écran (les Réglages par exemple), c'est la valeur persistée qui s'affiche.
 */
@Composable
internal fun rememberLibraryChipChoice(lastChip: String?, defaultTab: LibraryTab): LibraryChipChoice =
    remember(lastChip, defaultTab) { LibraryChipChoice(LibraryChip.restore(lastChip, defaultTab)) }
