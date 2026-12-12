package fr.synxio.player.ui.screens.tools

import androidx.annotation.PluralsRes
import org.robolectric.RuntimeEnvironment

/** Pluriel de ressource pour [count], dans la langue de l'environnement de test. */
fun plural(@PluralsRes id: Int, count: Int): String =
    RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, count)
