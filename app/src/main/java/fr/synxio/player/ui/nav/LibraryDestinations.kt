package fr.synxio.player.ui.nav

import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import fr.synxio.player.ui.screens.modes.RulePlaylistEditorRoute
import fr.synxio.player.ui.screens.detail.DetailNav
import fr.synxio.player.ui.screens.detail.FolderDetailRoute
import fr.synxio.player.ui.screens.detail.GenreDetailRoute
import fr.synxio.player.ui.screens.detail.RuleDetailRoute
import fr.synxio.player.ui.screens.detail.SmartDetailRoute
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Navigation commune des écrans de détail : retour, album, artiste, éditeur de tags. */
internal fun detailNav(navController: NavHostController) = DetailNav(
    onBack = { navController.back() },
    onOpenAlbum = { navController.go(Routes.album(it)) },
    onOpenArtist = { navController.go(Routes.artist(it)) },
    onEditTags = { navController.go(Routes.tags(it)) },
)

/**
 * Détails de la bibliothèque déclarés ici : genre, dossier (ou livre audio), sélection, playlist
 * à règles et son éditeur. Les écrans vivent dans `ui/screens/detail/`.
 */
internal fun NavGraphBuilder.libraryDetailDestinations(navController: NavHostController, viewModel: AppViewModel) {
    screen(Routes.GENRE) { entry ->
        val name = entry.arguments?.getString("genreName")?.let(Routes::decode).orEmpty()
        GenreDetailRoute(viewModel, name, detailNav(navController))
    }

    screen(Routes.FOLDER) { entry ->
        val path = entry.arguments?.getString("folderPath")?.let(Routes::decode).orEmpty()
        FolderDetailRoute(viewModel, path, detailNav(navController))
    }

    screen(Routes.SMART) { entry ->
        SmartDetailRoute(viewModel, entry.arguments?.getString("smartId"), detailNav(navController))
    }

    screen(
        route = Routes.RULE,
        arguments = listOf(navArgument("ruleId") { type = NavType.LongType }),
    ) { entry ->
        val id = entry.arguments?.getLong("ruleId") ?: -1L
        RuleDetailRoute(viewModel, id, detailNav(navController), onEditRules = { navController.go(Routes.ruleEditor(it)) })
    }

    screen(
        route = Routes.RULE_EDITOR,
        arguments = listOf(
            navArgument("ruleId") {
                type = NavType.LongType
                defaultValue = -1L
            },
            navArgument("draft") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { entry ->
        val id = entry.arguments?.getLong("ruleId") ?: -1L
        val draft = remember(entry) { Routes.decodeRuleDraft(entry.arguments?.getString("draft")) }
        RulePlaylistEditorRoute(
            ruleId = id,
            onBack = { navController.back() },
            draft = draft,
        )
    }
}
