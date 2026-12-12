package fr.synxio.player.ui.screens.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.data.db.BookmarkEntity
import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.ui.design.assertDoesNotExistCompat
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BookExtrasTest {
    @get:Rule
    val rule = createComposeRule()

    private val mark = BookmarkEntity(id = 4, songId = 1, songPath = "/b/1.mp3", bookPath = "/b", positionMs = 60_000, note = "Belle scène", createdAt = 0)

    @Test
    fun chapitres_et_signets_relaient_leurs_gestes() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            BookExtrasContent(
                progress = null,
                chapterCount = 12,
                bookmarks = listOf(BookmarkItem(mark, "Chapitre 2 · 1:00")),
                onOpenChapters = { calls += "chapters" },
                onOpenBookmark = { calls += "open:${it.id}" },
                onDeleteBookmark = { calls += "delete:${it.id}" },
            )
        }
        rule.onNodeWithText(str(R.string.library_book_chapters_button, 12)).performClick()
        rule.onNodeWithText("Belle scène").assertIsDisplayed()
        rule.onNodeWithText("Chapitre 2 · 1:00").performClick()
        rule.onNodeWithContentDescription(str(R.string.bookmarks_delete)).performClick()
        assertEquals(listOf("chapters", "open:4", "delete:4"), calls)
    }

    @Test
    fun sans_chapitres_integres_ni_signets_rien_n_est_propose() {
        rule.setCalm { BookExtrasContent(null, null, emptyList(), {}, {}, {}) }
        rule.onNodeWithText(str(R.string.library_book_bookmarks)).assertDoesNotExistCompat()
    }

    @Test
    fun feuille_des_chapitres_saute_au_chapitre_touche() {
        var picked: BookChapter? = null
        val chapters = listOf(
            BookChapter(songId = 1, title = "Prologue", startInFileMs = 0, durationMs = 60_000, startInBookMs = 0),
            BookChapter(songId = 1, title = "Le départ", startInFileMs = 60_000, durationMs = 90_000, startInBookMs = 60_000),
        )
        rule.setCalm { BookChaptersSheet(chapters, currentIndex = 0, onSelect = { picked = it }, onDismiss = {}) }
        rule.waitForIdle()
        rule.onNodeWithText("Le départ").performClick()
        assertEquals("Le départ", picked?.title)
    }
}
