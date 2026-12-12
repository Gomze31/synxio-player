package fr.synxio.player.alarm

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmResyncTest {

    @Test
    fun au_demarrage_une_seule_reprogrammation_par_processus() = runTest {
        var calls = 0
        val resync = AlarmResync({ calls++ }, TestScope(StandardTestDispatcher(testScheduler)))

        resync.onAppStart()
        resync.onAppStart()
        testScheduler.advanceUntilIdle()

        assertEquals(1, calls)
    }

    @Test
    fun chaque_retour_sur_l_ecran_des_reveils_reprogramme() = runTest {
        var calls = 0
        val resync = AlarmResync({ calls++ }, TestScope(StandardTestDispatcher(testScheduler)))

        resync.onAppStart()
        resync.resync()
        resync.resync()
        testScheduler.advanceUntilIdle()

        assertEquals(3, calls)
    }

    @Test
    fun un_echec_de_reprogrammation_ne_casse_pas_l_appli() = runTest {
        val resync = AlarmResync({ error("base indisponible") }, TestScope(StandardTestDispatcher(testScheduler)))
        resync.resync()
        testScheduler.advanceUntilIdle()
    }
}
