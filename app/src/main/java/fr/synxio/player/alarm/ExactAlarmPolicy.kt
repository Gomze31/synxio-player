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

/** Ce qui sonne quand un réveil se déclenche. */
enum class AlarmRing {
    /** La musique du réveil, lancée par le service de lecture. */
    MUSIC,

    /**
     * La sonnerie d'alarme du système, en notification prioritaire qui boucle jusqu'à
     * « Arrêter », « Répéter » ou « Lancer la musique » : ce toucher autorise le service de
     * lecture à démarrer, ce que l'arrière-plan n'a pas le droit de faire.
     */
    SYSTEM_SOUND,
}

/**
 * Depuis Android 12, un service au premier plan (la lecture) ne démarre depuis l'arrière-plan
 * qu'avec une exemption : une alarme exacte (`setAlarmClock`) en donne une, une alarme
 * approximative (`setAndAllowWhileIdle`, saveur play sans « Alarmes et rappels ») non. Sans
 * elle, lancer la musique risquerait un réveil muet : on fait sonner le système, sauf si l'appli
 * est déjà au premier plan (activité visible ou lecture en cours), où le démarrage est permis.
 * Notifications refusées, la sonnerie de secours ne serait ni vue ni entendue : on tente alors
 * quand même la musique, plutôt que rien.
 */
fun chooseAlarmRing(firedExact: Boolean, appInForeground: Boolean, notificationsAllowed: Boolean = true): AlarmRing =
    if (firedExact || appInForeground || !notificationsAllowed) AlarmRing.MUSIC else AlarmRing.SYSTEM_SOUND
