package fr.synxio.player.data.repo

import java.util.concurrent.TimeUnit

/**
 * Exécute un processus externe avec un délai maximal réellement appliqué.
 *
 * La sortie est vidée sur un fil séparé : la lire sur le fil appelant bloquerait jusqu'à
 * la fin du processus et rendrait `waitFor(timeout)` inopérant. À l'expiration, le
 * processus est tué. Seuls les derniers [maxOutputChars] caractères sont conservés.
 */
internal object BoundedProcess {

    class Outcome(val exitCode: Int?, val timedOut: Boolean, val outputTail: String)

    fun run(builder: ProcessBuilder, timeoutMs: Long, maxOutputChars: Int = 2000): Outcome {
        val process = builder.start()
        val tail = StringBuilder()
        val drainer = Thread({
            runCatching {
                process.inputStream.bufferedReader().use { reader ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read < 0) break
                        synchronized(tail) {
                            tail.append(buffer, 0, read)
                            if (tail.length > maxOutputChars * 2) {
                                tail.delete(0, tail.length - maxOutputChars)
                            }
                        }
                    }
                }
            }
        }, "BoundedProcess-drain").apply {
            isDaemon = true
            start()
        }

        val finished = try {
            process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        if (!finished) {
            process.destroyForcibly()
            runCatching { process.waitFor(5, TimeUnit.SECONDS) }
        }
        drainer.join(2_000)
        val output = synchronized(tail) { tail.toString().takeLast(maxOutputChars) }
        return Outcome(
            exitCode = if (finished) process.exitValue() else null,
            timedOut = !finished,
            outputTail = output,
        )
    }
}
