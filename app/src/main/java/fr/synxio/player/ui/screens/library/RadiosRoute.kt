package fr.synxio.player.ui.screens.library

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Délai sans frappe avant d'interroger l'annuaire radio. */
private const val SEARCH_DEBOUNCE_MS = 350L

/**
 * Point d'entrée de la page Radios (puce de la Bibliothèque et route `radios`) : charge
 * l'annuaire selon la catégorie ou la recherche, et branche le ViewModel existant.
 */
@Composable
fun RadiosRoute(viewModel: AppViewModel, onOpenRun: () -> Unit, modifier: Modifier = Modifier) {
    val topRadios by viewModel.topRadios.collectAsStateWithLifecycle()
    val favoriteRadios by viewModel.favoriteRadios.collectAsStateWithLifecycle()
    val currentSongTitle by viewModel.currentSongTitle.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val progress by viewModel.similarityProgress.collectAsStateWithLifecycle()
    val analysedCount by viewModel.similarityAnalysedCount.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(RadioCategory.FRANCE) }
    // Incrémenté par « Actualiser » / « Réessayer » pour relancer le chargement.
    var reloadKey by remember { mutableIntStateOf(0) }
    var remote by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val context = LocalContext.current
    // La course n'a de sens qu'avec un podomètre.
    val hasStepDetector = remember(context) {
        (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
            ?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
    }

    val trimmed = query.trim()
    val local = trimmed.isEmpty() && (category == RadioCategory.FAVORITES || category == RadioCategory.MOODS)
    // Les favoris sont locaux et réactifs : l'étoile décochée retire la station tout de suite.
    val displayed = if (trimmed.isEmpty() && category == RadioCategory.FAVORITES) favoriteRadios else remote

    // Un seul effet pilote le chargement : changer de catégorie, de requête ou recharger annule
    // la requête précédente, plus de résultats qui arrivent dans le désordre.
    LaunchedEffect(
        category,
        trimmed,
        reloadKey,
        // Seule la catégorie France dépend de la liste préchargée par le ViewModel.
        if (category == RadioCategory.FRANCE) topRadios else null,
    ) {
        if (local) {
            isLoading = false
            hasError = false
            return@LaunchedEffect
        }
        if (trimmed.isNotEmpty()) delay(SEARCH_DEBOUNCE_MS)
        val preloaded = trimmed.isEmpty() && category == RadioCategory.FRANCE && reloadKey == 0 && topRadios.isNotEmpty()
        if (preloaded) {
            remote = topRadios
            isLoading = false
            hasError = false
            return@LaunchedEffect
        }
        isLoading = true
        hasError = false
        var failed = false
        val result = try {
            when {
                trimmed.isNotEmpty() -> viewModel.searchRadios(trimmed)
                // Requête vide = top France (même source que topRadios, mais rechargeable).
                category == RadioCategory.FRANCE -> viewModel.searchRadios("")
                category == RadioCategory.WORLD -> viewModel.getTopWorldRadios()
                else -> category.tag?.let { viewModel.getRadiosByTag(it) }.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
            emptyList()
        }
        remote = result
        // Le dépôt renvoie une liste vide quand aucun miroir ne répond : pour une catégorie
        // (toujours peuplée côté annuaire), vide veut dire « réseau injoignable » ; pour une
        // recherche, plutôt « aucun nom ne correspond ».
        hasError = failed || (result.isEmpty() && trimmed.isEmpty())
        isLoading = false
    }

    val totalSongs = library.songs.size
    val state = RadiosState(
        query = query,
        category = category,
        stations = displayed,
        favoriteIds = remember(favoriteRadios) { favoriteRadios.mapTo(HashSet()) { it.stationUuid } },
        currentTitle = currentSongTitle,
        isLoading = isLoading,
        hasError = hasError,
        moods = MoodsState(
            totalSongs = totalSongs,
            analysedCount = analysedCount,
            running = progress.running,
            done = progress.done,
            total = progress.total,
            showRun = hasStepDetector,
        ),
    )
    val actions = RadiosActions(
        onQueryChange = { query = it },
        onCategory = { picked ->
            if (picked != category) {
                // Liste vidée et chargement annoncé tout de suite : sinon « Aucune station »
                // passerait avant que l'effet ne démarre.
                remote = emptyList()
                isLoading = picked != RadioCategory.FAVORITES && picked != RadioCategory.MOODS
                hasError = false
            }
            category = picked
            query = ""
            focusManager.clearFocus()
        },
        onReload = { reloadKey++ },
        onPlay = viewModel::playRadio,
        onToggleFavorite = viewModel::toggleRadioFavorite,
        onMood = viewModel::playMoodRadio,
        onAnalyse = viewModel::analyseLibrary,
        onOpenRun = onOpenRun,
    )
    RadiosPage(state, actions, modifier)
}
