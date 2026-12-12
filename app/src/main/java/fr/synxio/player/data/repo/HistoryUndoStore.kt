package fr.synxio.player.data.repo

import fr.synxio.player.data.db.PlayHistoryDao
import fr.synxio.player.data.db.PlayHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Effacement réversible du journal d'écoute : instantané des lignes (avec leur identifiant), puis
 * vidage ; la fonction rendue les remet telles quelles, même si de nouvelles écoutes ont été
 * ajoutées entre-temps (les identifiants d'origine ne se recoupent pas : la clé est auto-incrémentée).
 * La remise s'exécute dans [scope] (celui de l'application) : « Annuler » se touche souvent après
 * avoir quitté l'écran qui a effacé.
 */
internal class HistoryUndoStore(private val dao: PlayHistoryDao, private val scope: CoroutineScope) {

    /** Vide le journal ; `null` s'il n'y avait rien à effacer, sinon de quoi le rétablir. */
    suspend fun clear(): (() -> Unit)? {
        val snapshot: List<PlayHistoryEntity> = dao.observeAll().first()
        if (snapshot.isEmpty()) return null
        dao.clear()
        return { scope.launch { dao.addAll(snapshot) } }
    }
}
