package fr.synxio.player.alarm

/** Façon de programmer un réveil auprès d'`AlarmManager`. */
enum class AlarmMode {
    /** `setAlarmClock` : vrai réveil, à la minute près, sort du mode Doze. */
    EXACT,

    /** `setAndAllowWhileIdle` : sonne en Doze, mais peut glisser de quelques minutes. */
    INEXACT,
}

/**
 * Avant Android 12 (API 31), l'alarme exacte ne demande rien. Ensuite, elle exige
 * l'autorisation « Alarmes et rappels » : USE_EXACT_ALARM l'accorde d'office (saveur
 * github), SCHEDULE_EXACT_ALARM la laisse à l'utilisateur (saveur play). Sans elle, on
 * programme une alarme approximative plutôt que de ne pas réveiller du tout.
 */
fun chooseAlarmMode(sdk: Int, canScheduleExact: Boolean): AlarmMode =
    if (sdk < 31 || canScheduleExact) AlarmMode.EXACT else AlarmMode.INEXACT
