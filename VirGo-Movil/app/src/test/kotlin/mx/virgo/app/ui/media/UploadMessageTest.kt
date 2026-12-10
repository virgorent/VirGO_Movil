package mx.virgo.app.ui.media

import mx.virgo.core.common.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `061`: qué texto del servidor se muestra al fallar la subida de una foto. */
class UploadMessageTest {
    @Test
    fun badRequestUsesTheFirstFileError() {
        val error =
            AppError.Validation(
                mapOf(
                    "file" to listOf("La foto no está permitida: contiene contenido inapropiado."),
                ),
            )
        assertEquals("La foto no está permitida: contiene contenido inapropiado.", uploadMessage(error))
    }

    @Test
    fun serviceUnavailableUsesTheTitle() {
        assertEquals(
            "No pudimos revisar la foto. Intenta de nuevo.",
            uploadMessage(AppError.Server(null, "No pudimos revisar la foto. Intenta de nuevo.")),
        )
    }

    @Test
    fun withoutAServerTextTheScreenKeepsItsOwn() {
        assertNull(uploadMessage(AppError.Validation(emptyMap())))
        assertNull(uploadMessage(AppError.Validation(mapOf("file" to listOf(" ")))))
        assertNull(uploadMessage(AppError.Server("trace")))
        assertNull(uploadMessage(AppError.Network))
    }
}
