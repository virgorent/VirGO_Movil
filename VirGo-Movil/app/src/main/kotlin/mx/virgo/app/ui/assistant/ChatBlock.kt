package mx.virgo.app.ui.assistant

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** Un bloque de la respuesta de la IA: párrafo o renglón de lista (`054` RF-03). */
internal sealed interface ChatBlock {
    val text: AnnotatedString

    data class Paragraph(
        override val text: AnnotatedString,
    ) : ChatBlock

    data class Item(
        val marker: String,
        override val text: AnnotatedString,
    ) : ChatBlock
}

/**
 * Convierte el Markdown sencillo que manda la IA (negritas, listas y encabezados) en bloques con estilo.
 * Lo demás se muestra tal cual; nunca se pierden palabras.
 */
internal fun parseChat(text: String): List<ChatBlock> =
    text
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            val bullet = BULLET.matchEntire(line)
            val numbered = NUMBERED.matchEntire(line)
            val heading = HEADING.matchEntire(line)
            when {
                bullet != null -> ChatBlock.Item("•", inline(bullet.groupValues[1]))
                numbered != null -> ChatBlock.Item("${numbered.groupValues[1]}.", inline(numbered.groupValues[2]))
                heading != null -> ChatBlock.Paragraph(inline("**${heading.groupValues[1].trim('*')}**"))
                else -> ChatBlock.Paragraph(inline(line))
            }
        }

/** Texto plano de la respuesta, sin marcas, para copiar o leer en voz alta. */
internal fun plainChat(text: String): String =
    parseChat(text).joinToString("\n") { block ->
        when (block) {
            is ChatBlock.Item -> "${block.marker} ${block.text}"
            is ChatBlock.Paragraph -> block.text.text
        }
    }

private fun inline(line: String): AnnotatedString =
    buildAnnotatedString {
        var last = 0
        BOLD.findAll(line).forEach { match ->
            append(line.substring(last, match.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groupValues[1]) }
            last = match.range.last + 1
        }
        append(line.substring(last))
    }

private val BULLET = Regex("""^[-*•]\s+(.+)$""")
private val NUMBERED = Regex("""^(\d{1,2})[.)]\s+(.+)$""")
private val HEADING = Regex("""^#{1,6}\s+(.+)$""")
private val BOLD = Regex("""\*\*(.+?)\*\*""")
