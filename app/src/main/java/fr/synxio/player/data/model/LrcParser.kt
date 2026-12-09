package fr.synxio.player.data.model

/**
 * Lecture du format LRC. Pur, sans Android.
 *
 * - LRC standard : `[mm:ss.xx]texte`, plusieurs balises sur une ligne (`[00:12.00][01:45.00]refrain`),
 *   centièmes ou millièmes.
 * - LRC enrichi (mot à mot) : `[00:12.00]<00:12.00>Hello <00:12.50>world<00:13.10>`. Chaque balise
 *   `<mm:ss.xx>` donne le début du mot qui la suit ; une balise finale donne la fin du dernier mot.
 *   Les balises sont retirées du texte affiché.
 */
object LrcParser {

    fun parse(raw: String, source: String): Lyrics {
        val lines = mutableListOf<LyricLine>()
        var anySynced = false

        raw.lineSequence().forEach { rawLine ->
            val matches = LINE_TAG.findAll(rawLine).toList()
            val body = rawLine.replace(LINE_TAG, "")
            if (matches.isEmpty()) {
                val text = body.replace(WORD_TAG, "").trim()
                if (text.isNotBlank() && !METADATA.matches(rawLine.trim())) lines += LyricLine(null, text)
            } else {
                anySynced = true
                val (text, words) = splitWords(body)
                matches.forEach { match ->
                    // Les temps des mots sont absolus : ils ne valent que pour une ligne à balise unique.
                    lines += LyricLine(timeOf(match), text, if (matches.size == 1) words else emptyList())
                }
            }
        }

        val ordered = if (anySynced) lines.sortedBy { it.timeMs ?: Long.MAX_VALUE } else lines
        return Lyrics(ordered, synced = anySynced, source = source)
    }

    /** Texte sans balises de mots, et le début de chaque mot dans ce texte. */
    private fun splitWords(body: String): Pair<String, List<LyricWord>> {
        val tags = WORD_TAG.findAll(body).toList()
        if (tags.isEmpty()) return body.trim() to emptyList()

        val builder = StringBuilder(body.substring(0, tags.first().range.first))
        val starts = ArrayList<Pair<Long, Int>>(tags.size)
        tags.forEachIndexed { i, tag ->
            starts += timeOf(tag) to builder.length
            val end = if (i + 1 < tags.size) tags[i + 1].range.first else body.length
            builder.append(body, tag.range.last + 1, end)
        }
        val full = builder.toString()
        val lead = full.length - full.trimStart().length
        val text = full.trim()
        val words = starts
            .map { (time, start) -> LyricWord(time, (start - lead).coerceIn(0, text.length)) }
            .sortedBy { it.timeMs }
        return text to words
    }

    private fun timeOf(match: MatchResult): Long {
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        val fraction = match.groupValues[3]
        val fractionMs = when (fraction.length) {
            0 -> 0L
            1 -> fraction.toLong() * 100
            2 -> fraction.toLong() * 10
            else -> fraction.take(3).toLong()
        }
        return minutes * 60_000 + seconds * 1_000 + fractionMs
    }

    private val LINE_TAG = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val WORD_TAG = Regex("""<(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?>""")
    private val METADATA = Regex("""\[[a-zA-Z]+:.*]""")
}
