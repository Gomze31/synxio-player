package fr.synxio.player.ui.screens.tools

import android.content.res.AssetManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.theme.calm.Space
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAGGER = "https://github.com/Adonai/jaudiotagger/tree/fd92746a9f1e9171259fca72feda7b537f0c1b2f"
private const val WRAPPER = "https://github.com/yausername/youtubedl-android/tree/d725d5c9a18c3a99a13ee0308bf78275dc310760"

internal enum class LegalText(val file: String, val title: Int) {
    MIT("MIT.txt", R.string.legal_mit),
    TAGGER("jaudiotagger.txt", R.string.legal_notice),
    LGPL("LGPL-2.1.txt", R.string.legal_lgpl),
    GPL("GPL-3.0.txt", R.string.legal_gpl),
    LAME("LGPL-2.0.txt", R.string.legal_lame),
    OPENSSL("Apache-2.0.txt", R.string.legal_openssl),
    ZLIB("zlib.txt", R.string.legal_zlib),
    RUNTIME("runtime.txt", R.string.legal_runtime),
    FONT("OFL-GoogleSansFlex.txt", R.string.legal_font),
    TRADEMARKS("TRADEMARKS-GoogleSansFlex.md", R.string.legal_trademarks),
    ;

    fun read(assets: AssetManager): String =
        assets.open("licenses/$file").bufferedReader(Charsets.UTF_8).use { it.readText() }
}

@Composable
internal fun LicensePage(modifier: Modifier, openUrl: (String) -> Unit, onBack: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<LegalText?>(null) }
    val scroll = rememberScrollState()
    val document = selected
    val back: () -> Unit = { if (document == null) onBack() else selected = null }
    BackHandler(onBack = back)
    if (document != null) {
        ToolPage(stringResource(document.title), back, modifier) {
            LicenseBody(document)
        }
        return
    }

    ToolPage(stringResource(R.string.legal_title), back, modifier) {
        Column(Modifier.weight(1f).navigationBarsPadding().verticalScroll(scroll)) {
            ToolSection(stringResource(R.string.app_name))
            ToolNote(stringResource(R.string.legal_project), strong = true)
            DocumentRow(LegalText.MIT) { selected = it }
            ToolSection(stringResource(R.string.legal_tagger))
            ToolNote(stringResource(R.string.legal_tagger_rights), strong = true)
            DocumentRow(LegalText.LGPL) { selected = it }
            DocumentRow(LegalText.TAGGER) { selected = it }
            ExportSource("jaudiotagger-2.3.15.zip")
            SourceRow(R.string.legal_tagger_source, TAGGER, openUrl)
            if (StoreFeatures.TRIM) {
                ToolSection(stringResource(R.string.legal_ffmpeg))
                ToolNote(stringResource(R.string.legal_ffmpeg_rights), strong = true)
                DocumentRow(LegalText.GPL) { selected = it }
                ToolNote(stringResource(R.string.legal_dependencies), strong = true)
                DocumentRow(LegalText.LAME) { selected = it }
                DocumentRow(LegalText.OPENSSL) { selected = it }
                DocumentRow(LegalText.ZLIB) { selected = it }
                DocumentRow(LegalText.RUNTIME) { selected = it }
                ExportSource("youtubedl-android-0.18.1.zip")
                SourceRow(R.string.legal_ffmpeg_source, "https://github.com/FFmpeg/FFmpeg/tree/n7.1.1", openUrl)
                SourceRow(R.string.legal_wrapper_source, WRAPPER, openUrl)
            }
            ToolSection(stringResource(R.string.legal_rebuild))
            ToolNote(stringResource(R.string.legal_instructions), strong = true)
            SourceRow(R.string.legal_source_project, "https://github.com/Gomze31/synxio-player", openUrl)
            ToolSection(stringResource(R.string.legal_type))
            DocumentRow(LegalText.FONT) { selected = it }
            DocumentRow(LegalText.TRADEMARKS) { selected = it }
            Spacer(Modifier.height(Space.xxl))
        }
    }
}

@Composable
private fun ExportSource(file: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    context.assets.open("licenses/$file").use { input ->
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException()
                        output.use { input.copyTo(it) }
                    }
                    R.string.legal_saved
                } catch (_: IOException) {
                    R.string.legal_failed
                } catch (_: SecurityException) {
                    R.string.legal_failed
                }
            }
            Toast.makeText(context, result, Toast.LENGTH_SHORT).show()
        }
    }
    SettingRow(
        title = stringResource(R.string.legal_export),
        subtitle = file,
        onClick = {
            try {
                destination.launch(file)
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, R.string.legal_failed, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun DocumentRow(document: LegalText, select: (LegalText) -> Unit) {
    SettingRow(title = stringResource(document.title), onClick = { select(document) })
}

@Composable
private fun SourceRow(label: Int, url: String, openUrl: (String) -> Unit) {
    SettingRow(
        title = stringResource(label),
        subtitle = stringResource(R.string.legal_external),
        onClick = { openUrl(url) },
    )
}

@Composable
private fun LicenseBody(document: LegalText) {
    val assets = LocalContext.current.assets
    val paragraphs by produceState<List<String>?>(null, document, assets) {
        value = withContext(Dispatchers.IO) {
            try {
                document.read(assets).replace("\r\n", "\n").split("\n\n")
            } catch (_: IOException) {
                emptyList()
            }
        }
    }
    val blocks = paragraphs
    when {
        blocks == null -> ToolNote(stringResource(R.string.legal_loading))
        blocks.isEmpty() -> ToolNote(stringResource(R.string.legal_error))
        else -> LazyColumn(Modifier.navigationBarsPadding()) {
            items(blocks) { text ->
                SelectionContainer { ToolNote(text, strong = true) }
            }
            item { Spacer(Modifier.height(Space.xxl)) }
        }
    }
}
