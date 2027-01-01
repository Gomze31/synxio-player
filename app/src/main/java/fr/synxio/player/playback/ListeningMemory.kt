package fr.synxio.player.playback

import android.content.Context
import android.util.AtomicFile
import androidx.media3.common.Player
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.data.model.Song
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BookPoint(val book: String, val songId: Long, val positionMs: Long)

@Serializable
data class SleepRange(val start: BookPoint, val end: BookPoint) {
    /** Le recul traverse les fichiers sans confondre temps du livre et temps du chapitre. */
    fun rewind(files: List<Song>, deltaMs: Long): BookPoint? {
        var index = files.indexOfFirst { it.id == end.songId }
        if (index < 0 || deltaMs < 0) return null
        var position = end.positionMs - deltaMs
        while (position < 0 && index > 0) {
            val previous = files[--index]
            if (previous.durationMs <= 0L) return null
            position += previous.durationMs
        }
        return BookPoint(end.book, files[index].id, position.coerceAtLeast(0))
    }
}

@Serializable
data class ListeningQueue(
    val ids: List<Long>,
    val index: Int,
    val positionMs: Long,
    val book: Boolean,
    val repeat: Int,
    val order: List<Int>,
    val timer: SleepTimerState? = null,
    val timerStart: BookPoint? = null,
    val priorities: List<Int> = emptyList(),
) {
    val shuffle: Boolean get() = order.isNotEmpty()

    fun valid(): Boolean = ids.isNotEmpty() && index in ids.indices && positionMs >= 0 &&
        repeat in Player.REPEAT_MODE_OFF..Player.REPEAT_MODE_ALL &&
        (order.isEmpty() || order.size == ids.size && order.all { it in ids.indices } && order.toSet().size == ids.size)
}

@Serializable
data class ListeningState(
    val parked: ListeningQueue? = null,
    val activeOrder: List<Int> = emptyList(),
    val activeIds: List<Long> = emptyList(),
    val priorities: List<Int> = emptyList(),
    val sleep: SleepRange? = null,
)

/** La file active reste dans Room. Le second contexte est local et exclu des exports. */
@Singleton
class ListeningMemory @Inject constructor(
    @ApplicationContext context: Context,
    @ApplicationScope scope: CoroutineScope,
) {
    private val file = AtomicFile(context.noBackupFilesDir.resolve("listening-state.json"))
    private val mutable = MutableStateFlow(ListeningState())
    val state = mutable.asStateFlow()
    private val loaded = scope.async(Dispatchers.IO) {
        val saved = runCatching { Json.decodeFromString<ListeningState>(file.readFully().decodeToString()) }
            .getOrDefault(ListeningState())
        mutable.compareAndSet(ListeningState(), saved.copy(parked = saved.parked?.takeIf { it.valid() }))
    }

    suspend fun ready() = loaded.await()

    fun update(change: (ListeningState) -> ListeningState) {
        mutable.value = change(mutable.value)
    }

    // Appelé par le même écrivain séquentiel que les snapshots Room.
    private var previous: ListeningState? = null
    suspend fun write(snapshot: ListeningState) {
        ready()
        if (snapshot == previous) return
        val bytes = Json.encodeToString(ListeningState.serializer(), snapshot).encodeToByteArray()
        val out = file.startWrite()
        try {
            out.write(bytes)
            file.finishWrite(out)
            previous = snapshot
        } catch (error: java.io.IOException) {
            file.failWrite(out)
            throw error
        }
    }
}
