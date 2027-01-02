package fr.synxio.player.ui.theme.calm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.synxio.player.R
import fr.synxio.player.data.repo.CalendarTheme
import fr.synxio.player.data.repo.Decoration
import fr.synxio.player.data.repo.Occasion
import java.time.LocalDate

internal data class Season(val occasion: Occasion, val style: Decoration, val title: String) {
    val seed get() = Color(style.color ?: occasion.seed)
}

internal val seasonalColors = listOf(null, 0xff42d8e6L, 0xffac8df8L, 0xffffb534L, 0xffff749bL, 0xff49cb90L)
internal val LocalSeason = compositionLocalOf<Season?> { null }

@Composable
internal fun Occasion.label(): String = stringResource(when (this) {
    Occasion.SPRING -> R.string.a95_spring
    Occasion.SUMMER -> R.string.a95_summer
    Occasion.AUTUMN -> R.string.a95_autumn
    Occasion.WINTER -> R.string.a95_winter
    Occasion.CHRISTMAS -> R.string.a95_christmas
    Occasion.NEW_YEAR -> R.string.a95_new_year
    Occasion.HALLOWEEN -> R.string.a95_halloween
    Occasion.VALENTINE -> R.string.a95_valentine
    Occasion.BIRTHDAY -> R.string.a95_birthday
    Occasion.CUSTOM -> R.string.a95_custom
})

@Composable
internal fun rememberSeason(calendar: CalendarTheme): Season? {
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(context) {
        date = LocalDate.now()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                date = LocalDate.now()
            }
        }
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    val occasion = calendar.active(date) ?: return null
    val title = when (occasion) {
        Occasion.NEW_YEAR -> stringResource(R.string.a95_happy, date.year + if (date.monthValue == 12) 1 else 0)
        Occasion.CHRISTMAS -> stringResource(R.string.a95_merry)
        Occasion.HALLOWEEN -> stringResource(R.string.a95_spooky)
        Occasion.VALENTINE -> stringResource(R.string.a95_love)
        Occasion.BIRTHDAY -> stringResource(R.string.a95_birthday_wish)
        Occasion.CUSTOM -> calendar.event.ifBlank { occasion.label() }
        else -> occasion.label()
    }
    return Season(occasion, calendar.styles[occasion] ?: Decoration(), title)
}
