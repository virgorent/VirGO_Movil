package mx.virgo.app.ui

import mx.virgo.core.common.AppError

/**
 * Errores 400 por campo (`errors.name`, `errors.date`...) ya ligados al campo del formulario,
 * con el primer mensaje del servidor. Los campos que la pantalla no conoce se ignoran.
 */
internal fun <F : Any> AppError.serverFieldErrors(fromWire: (String) -> F?): Map<F, String> =
    (this as? AppError.Validation)
        ?.fields
        ?.mapNotNull { (name, messages) ->
            val field = fromWire(name.replaceFirstChar(Char::lowercaseChar))
            val message = messages.firstOrNull { it.isNotBlank() }
            if (field != null && message != null) field to message else null
        }?.toMap()
        .orEmpty()
