package fr.synxio.player.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** `AlarmBootReceiver` est exporté : il ne reprogramme que pour les actions de son filtre. */
class AlarmBootReceiverTest {

    private fun manifestActions(): Set<String> {
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
        val receivers = doc.getElementsByTagName("receiver")
        val boot = (0 until receivers.length).map { receivers.item(it) as Element }
            .single { it.getAttributeNS(ANDROID_NS, "name") == ".alarm.AlarmBootReceiver" }
        val actions = boot.getElementsByTagName("action")
        return (0 until actions.length).map { (actions.item(it) as Element).getAttributeNS(ANDROID_NS, "name") }.toSet()
    }

    @Test
    fun les_actions_acceptees_sont_celles_du_manifeste() {
        assertEquals(manifestActions(), AlarmBootReceiver.RESCHEDULE_ACTIONS)
    }

    @Test
    fun une_autre_action_est_ignoree() {
        assertFalse(AlarmBootReceiver.shouldReschedule(null))
        assertFalse(AlarmBootReceiver.shouldReschedule("com.example.SPOOF"))
        assertFalse(AlarmBootReceiver.shouldReschedule(AlarmReceiver.ACTION_FIRE))
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
