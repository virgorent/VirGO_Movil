package mx.virgo.app.ui.media

import mx.virgo.core.common.AppError

/**
 * `061`: mensaje que manda el servidor al rechazar una foto (backend `907`, moderación con Rekognition).
 * 400 → `errors.file[0]` («La foto no está permitida…»); 503 → `title` («No pudimos revisar la foto…»).
 * `null` si no viene: la pantalla usa su texto de siempre.
 */
internal fun uploadMessage(error: AppError): String? =
    when (error) {
        is AppError.Validation -> error.fields["file"]?.firstOrNull { it.isNotBlank() }
        is AppError.Server -> error.title?.takeIf { it.isNotBlank() }
        else -> null
    }
