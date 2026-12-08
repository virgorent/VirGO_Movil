package mx.virgo.app.ui.assistant

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMarkdownTest {
    @Test
    fun boldMarksBecomeStyleAndDisappear() {
        val block = parseChat("Para **120 invitados** basta.").single() as ChatBlock.Paragraph
        assertEquals("Para 120 invitados basta.", block.text.text)
        val bold = block.text.spanStyles.single()
        assertEquals(FontWeight.Bold, bold.item.fontWeight)
        assertEquals("120 invitados", block.text.text.substring(bold.start, bold.end))
    }

    @Test
    fun bulletsNumbersAndHeadingsAreRecognized() {
        val blocks = parseChat("## Personal\n- 8 meseros\n* 2 bartenders\n1. Capitán\n\nListo")
        assertEquals("Personal", blocks[0].text.text)
        assertTrue(blocks[0] is ChatBlock.Paragraph)
        assertEquals(listOf("•", "•", "1."), blocks.filterIsInstance<ChatBlock.Item>().map { it.marker })
        assertEquals("Listo", blocks.last().text.text)
    }

    @Test
    fun plainTextKeepsEveryWordAndUnclosedMarks() {
        assertEquals("Hola *mundo", plainChat("Hola *mundo"))
        assertEquals("• uno\n• dos", plainChat("- uno\n- **dos**"))
    }
}
