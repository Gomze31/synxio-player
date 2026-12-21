package fr.synxio.player.core.prefs

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** Portable configuration. Deliberately excludes account credentials, device IDs and listening data. */
@Serializable
internal data class PreferenceArchive(val version: Int = 1, val values: Map<String, String>)

internal class PortablePreference<T : Any>(
    private val key: Preferences.Key<T>,
    private val default: T,
    private val parse: (String) -> T?,
) {
    val name: String get() = key.name

    fun export(prefs: Preferences): String = (prefs[key] ?: default).toString()

    fun apply(prefs: MutablePreferences, value: String) {
        prefs[key] = requireNotNull(parse(value)) { "Invalid preference value: ${key.name}" }
    }
}

internal fun portableBool(key: Preferences.Key<Boolean>, default: Boolean) =
    PortablePreference(key, default) { it.toBooleanStrictOrNull() }

internal fun portableInt(key: Preferences.Key<Int>, default: Int, range: IntRange) =
    PortablePreference(key, default) { value -> value.toIntOrNull()?.takeIf { it in range } }

internal fun portableFloat(key: Preferences.Key<Float>, default: Float, range: ClosedFloatingPointRange<Float>) =
    PortablePreference(key, default) { value -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in range } }

internal fun portableChoice(key: Preferences.Key<String>, default: String, allowed: Set<String>) =
    PortablePreference(key, default) { it.takeIf { value -> value in allowed } }

internal object PreferenceArchiveCodec {
    const val MAX_BYTES = 64 * 1024
    private val json = Json { encodeDefaults = true; prettyPrint = true }
    fun encode(values: Map<String, String>): String = json.encodeToString(PreferenceArchive(values = values))
    fun decode(text: String): Map<String, String> {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
        val archive = json.decodeFromString<PreferenceArchive>(text)
        require(archive.version == 1 && archive.values.isNotEmpty())
        return archive.values
    }
}
