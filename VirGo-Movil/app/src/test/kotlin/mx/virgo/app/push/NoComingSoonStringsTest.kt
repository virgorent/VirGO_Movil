package mx.virgo.app.push

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** `059` RNF-02 y CA-07: ningún texto de la app publicada promete funciones «para pronto». */
class NoComingSoonStringsTest {
    private val forbidden =
        Regex("pronto|próximamente|próxima versión|llegar[áa]n? (pronto|en)", RegexOption.IGNORE_CASE)

    @Test
    fun releaseStringsDoNotPromiseFutureFeatures() {
        val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
        val offenders =
            res
                .listFiles { file -> file.isDirectory && file.name.startsWith("values") }
                .orEmpty()
                .flatMap { dir -> dir.listFiles { file -> file.extension == "xml" }.orEmpty().toList() }
                .flatMap { file ->
                    file.readLines().filter { forbidden.containsMatchIn(it) }.map { "${file.name}: ${it.trim()}" }
                }
        assertTrue(offenders.joinToString("\n"), offenders.isEmpty())
    }
}
